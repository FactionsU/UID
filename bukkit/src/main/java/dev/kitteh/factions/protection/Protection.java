package dev.kitteh.factions.protection;

import dev.kitteh.factions.FLocation;
import dev.kitteh.factions.FPlayer;
import dev.kitteh.factions.FPlayers;
import dev.kitteh.factions.Faction;
import dev.kitteh.factions.FactionsPlugin;
import dev.kitteh.factions.config.Confs;
import dev.kitteh.factions.config.file.MainConfig;
import dev.kitteh.factions.permissible.PermissibleAction;
import dev.kitteh.factions.permissible.PermissibleActions;
import dev.kitteh.factions.permissible.Relation;
import dev.kitteh.factions.plugin.AbstractFactionsPlugin;
import dev.kitteh.factions.tagresolver.FPlayerResolver;
import dev.kitteh.factions.tagresolver.FactionResolver;
import dev.kitteh.factions.util.MiscUtil;
import dev.kitteh.factions.util.Permission;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.AbstractWindCharge;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Wither;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@ApiStatus.AvailableSince("4.0.0")
@NullMarked
public final class Protection {
    public static @Nullable PermissibleAction useActionFromBlockType(Material material) {
        return switch (material) {
            case LEVER -> PermissibleActions.LEVER;
            case CHEST, ENDER_CHEST, TRAPPED_CHEST, BARREL, DROPPER, DISPENSER, HOPPER, CAMPFIRE, BREWING_STAND,
                 CARTOGRAPHY_TABLE, GRINDSTONE, SMOKER, STONECUTTER, LECTERN, ITEM_FRAME, GLOW_ITEM_FRAME, JUKEBOX,
                 ARMOR_STAND, REPEATER, ENCHANTING_TABLE, BEACON, CHIPPED_ANVIL,
                 DAMAGED_ANVIL, FLOWER_POT, BEE_NEST, BEEHIVE, CHISELED_BOOKSHELF, SOUL_CAMPFIRE, CAKE, CAVE_VINES,
                 CAVE_VINES_PLANT, SWEET_BERRY_BUSH, COMPARATOR, COMPOSTER, DAYLIGHT_DETECTOR, DRAGON_EGG, NOTE_BLOCK,
                 REDSTONE_WIRE, CRAFTER, DECORATED_POT -> PermissibleActions.CONTAINER;

            default -> {
                String materialName = material.name();
                if (materialName.endsWith("BUTTON")) {
                    yield PermissibleActions.BUTTON;
                } else if (materialName.endsWith("DOOR") || materialName.endsWith("GATE")) {
                    yield PermissibleActions.DOOR;
                } else if (materialName.endsWith("_PLATE")) {
                    yield PermissibleActions.PLATE;
                } else if (materialName.endsWith("SIGN")) {
                    yield PermissibleActions.ITEM;
                } else if (materialName.endsWith("CAULDRON") ||
                        materialName.endsWith("SHULKER_BOX") ||
                        materialName.endsWith("ANVIL") ||
                        materialName.startsWith("POTTED") ||
                        materialName.endsWith("FURNACE") ||
                        materialName.endsWith("_SHELF") ||
                        materialName.endsWith("COPPER_CHEST") ||
                        materialName.endsWith("COPPER_GOLEM_STATUE") ||
                        materialName.endsWith("CANDLE") ||
                        materialName.endsWith("CANDLE_CAKE") ||
                        Confs.main().factions().protection().getCustomContainers().contains(material)) {
                    yield PermissibleActions.CONTAINER;
                }

                yield null;
            }
        };
    }

    public static boolean denyBuildOrDestroyBlock(Player player, Block block, PermissibleAction permissibleAction, boolean notify) {
        return denyBuildOrDestroyBlock(player, block.getLocation(), permissibleAction, notify);
    }

    public static boolean denyBuildOrDestroyBlock(Player player, Location location, PermissibleAction permissibleAction, boolean notify) {
        String name = player.getName();
        MainConfig conf = Confs.main();
        if (conf.factions().protection().getPlayersWhoBypassAllProtection().contains(name)) {
            return false;
        }

        FPlayer me = FPlayers.fPlayers().get(player);
        if (me.adminBypass()) {
            return false;
        }

        FLocation loc = new FLocation(location);
        Faction otherFaction = loc.faction();

        if (otherFaction.isWilderness()) {
            if (conf.plugins().worldGuard().isBuildPriority() && AbstractFactionsPlugin.instance().getWorldguard() != null && AbstractFactionsPlugin.instance().getWorldguard().playerCanBuild(player, location)) {
                return false;
            }

            if (!conf.factions().protection().isWildernessDenyBuild() || conf.factions().protection().getWorldsNoWildernessProtection().contains(location.getWorld().getName())) {
                return false; // This is not faction territory. Use whatever you like here.
            }

            if (notify) {
                me.sendRichMessage(Confs.tl().protection().denied().getActionWilderness(), Placeholder.unparsed("action", permissibleAction.shortDescription()));
            }

            return true;
        } else if (otherFaction.isSafeZone()) {
            if (conf.plugins().worldGuard().isBuildPriority() && AbstractFactionsPlugin.instance().getWorldguard() != null && AbstractFactionsPlugin.instance().getWorldguard().playerCanBuild(player, location)) {
                return false;
            }

            if (!conf.factions().protection().isSafeZoneDenyBuild() || Permission.MANAGE_SAFE_ZONE.has(player)) {
                return false;
            }

            if (notify) {
                me.sendRichMessage(Confs.tl().protection().denied().getActionSafezone(), Placeholder.unparsed("action", permissibleAction.shortDescription()));
            }

            return true;
        } else if (otherFaction.isWarZone()) {
            if (conf.plugins().worldGuard().isBuildPriority() && AbstractFactionsPlugin.instance().getWorldguard() != null && AbstractFactionsPlugin.instance().getWorldguard().playerCanBuild(player, location)) {
                return false;
            }

            if (!conf.factions().protection().isWarZoneDenyBuild() || Permission.MANAGE_WAR_ZONE.has(player)) {
                return false;
            }

            if (notify) {
                me.sendRichMessage(Confs.tl().protection().denied().getActionWarzone(), Placeholder.unparsed("action", permissibleAction.shortDescription()));
            }

            return true;
        }
        if (FactionsPlugin.instance().landRaidControl().isRaidable(otherFaction)) {
            return false;
        }

        Faction myFaction = me.faction();
        boolean pain = notify && otherFaction.hasAccess(me, PermissibleActions.PAINBUILD, loc);

        // If the faction hasn't: defined access or denied, fallback to config values
        if (!otherFaction.hasAccess(me, permissibleAction, loc)) {
            if (pain && permissibleAction != PermissibleActions.FROSTWALK) {
                player.damage(conf.factions().other().getActionDeniedPainAmount());
                me.sendRichMessage(Confs.tl().protection().denied().getActionTerritoryPain(), FactionResolver.of(otherFaction), Placeholder.unparsed("action", permissibleAction.shortDescription()));
                return false;
            } else if (notify) {
                me.sendRichMessage(Confs.tl().protection().denied().getActionTerritory(), FactionResolver.of(otherFaction), Placeholder.unparsed("action", permissibleAction.shortDescription()));
            }
            return true;
        }

        return false;
    }

    public static boolean denyExplode(@Nullable Entity boomer, FLocation location) {
        Faction faction = location.faction();
        boolean online = faction.hasMembersOnline();
        MainConfig.Factions.Protection protection = Confs.main().factions().protection();
        if (faction.noExplosionsInTerritory() || (faction.isPeaceful() && Confs.main().factions().specialCase().isPeacefulTerritoryDisableBoom())) {
            // faction is peaceful and has explosions set to disabled
            return true;
        }

        if (faction.isWilderness() && protection.getWorldsNoWildernessProtection().contains(location.worldName())) {
            return false;
        }

        if (boomer instanceof Creeper) {
            return testFactionType(faction, online,
                    protection.isTerritoryBlockCreepers(),
                    protection.isTerritoryBlockCreepersWhenOffline(),
                    protection.isWildernessBlockCreepers(),
                    true,
                    protection.isWarZoneBlockCreepers());
        } else if (boomer instanceof AbstractWindCharge) {
            return testFactionType(faction, online,
                    protection.isTerritoryBlockWindCharge(),
                    protection.isTerritoryBlockWindChargeWhenOffline(),
                    protection.isWildernessBlockWindCharge(),
                    protection.isSafeZoneBlockWindCharge(),
                    protection.isWarZoneBlockWindCharge());
        } else if (boomer instanceof Fireball || boomer instanceof Wither) {
            return testFactionType(faction, online,
                    protection.isTerritoryBlockFireballs(),
                    protection.isTerritoryBlockFireballsWhenOffline(),
                    protection.isWildernessBlockFireballs(),
                    true,
                    protection.isWarZoneBlockFireballs());
        } else if (boomer instanceof TNTPrimed || boomer instanceof ExplosiveMinecart) {
            return testFactionType(faction, online,
                    protection.isTerritoryBlockTNT(),
                    protection.isTerritoryBlockTNTWhenOffline(),
                    protection.isWildernessBlockTNT(),
                    protection.isSafeZoneBlockTNT(),
                    protection.isWarZoneBlockTNT());
        } else {
            return testFactionType(faction, online,
                    protection.isTerritoryBlockOtherExplosions(),
                    protection.isTerritoryBlockOtherExplosionsWhenOffline(),
                    protection.isWildernessBlockOtherExplosions(),
                    protection.isSafeZoneBlockOtherExplosions(),
                    protection.isWarZoneBlockOtherExplosions());
        }
    }

    private static boolean testFactionType(Faction faction, boolean online, boolean ifNormal, boolean ifNormalOffline, boolean ifWilderness, boolean ifSafeZone, boolean ifWarZone) {
        if (faction.isWilderness()) {
            return ifWilderness;
        } else if (faction.isSafeZone()) {
            return ifSafeZone;
        } else if (faction.isWarZone()) {
            return ifWarZone;
        }
        return online ? ifNormal : ifNormalOffline;
    }

    @Deprecated(forRemoval = true, since = "4.5.0")
    @ApiStatus.ScheduledForRemoval(inVersion = "5.0.0")
    public static boolean denyInteract(Player player, Location location) {
        return denyInteract(player, location, true);
    }

    public static boolean denyInteract(Player player, Location location, boolean notify) {
        String name = player.getName();
        if (Confs.main().factions().protection().getPlayersWhoBypassAllProtection().contains(name)) {
            return false;
        }

        FPlayer me = FPlayers.fPlayers().get(player);
        if (me.adminBypass()) {
            return false;
        }

        FLocation loc = new FLocation(location);
        Faction otherFaction = loc.faction();

        if (FactionsPlugin.instance().landRaidControl().isRaidable(otherFaction)) {
            return false;
        }

        MainConfig.Factions.Protection protection = Confs.main().factions().protection();
        if (otherFaction.isWilderness()) {
            if (!protection.isWildernessDenyUsage() || protection.getWorldsNoWildernessProtection().contains(location.getWorld().getName())) {
                return false; // This is not faction territory. Use whatever you like here.
            }
            if (notify) {
                me.sendRichMessage(Confs.tl().protection().denied().getUseWilderness(),
                        Placeholder.parsed("thing", Confs.tl().protection().denied().getUseThis()));
            }
            return true;
        } else if (otherFaction.isSafeZone()) {
            if (!protection.isSafeZoneDenyUsage() || Permission.MANAGE_SAFE_ZONE.has(player)) {
                return false;
            }
            if (notify) {
                me.sendRichMessage(Confs.tl().protection().denied().getUseSafezone(),
                        Placeholder.parsed("thing", Confs.tl().protection().denied().getUseThis()));
            }
            return true;
        } else if (otherFaction.isWarZone()) {
            if (!protection.isWarZoneDenyUsage() || Permission.MANAGE_WAR_ZONE.has(player)) {
                return false;
            }
            if (notify) {
                me.sendRichMessage(Confs.tl().protection().denied().getUseWarzone(),
                        Placeholder.parsed("thing", Confs.tl().protection().denied().getUseThis()));
            }

            return true;
        }

        boolean access = otherFaction.hasAccess(me, PermissibleActions.ITEM, loc);

        // Cancel if we are not in our own territory
        if (!access) {
            if (notify) {
                me.sendRichMessage(Confs.tl().protection().denied().getUseTerritory(),
                        FactionResolver.of(otherFaction),
                        Placeholder.parsed("thing", Confs.tl().protection().denied().getUseThis()));
            }
            return true;
        }

        return false;
    }

    public static boolean denyUseBlock(Player player, Material material, Location location, boolean notify) {
        if (Confs.main().factions().protection().getPlayersWhoBypassAllProtection().contains(player.getName())) {
            return false;
        }

        FPlayer me = FPlayers.fPlayers().get(player);
        if (me.adminBypass()) {
            return false;
        }

        FLocation loc = new FLocation(location);
        Faction otherFaction = loc.faction();

        // no door/chest/whatever protection in wilderness, war zones, or safe zones
        if (!otherFaction.isNormal()) {
            if (material == Material.ITEM_FRAME ||
                    material == Material.GLOW_ITEM_FRAME ||
                    material == Material.ARMOR_STAND) {
                return Protection.denyInteract(player, location, true);
            }
            return false;
        }

        if (FactionsPlugin.instance().landRaidControl().isRaidable(otherFaction)) {
            return false;
        }

        PermissibleAction action = Protection.useActionFromBlockType(material);

        if (action == null) {
            return false;
        }

        if (action == PermissibleActions.CONTAINER) {
            if (Confs.main().factions().protection().getContainerExceptions().contains(material)) {
                return false;
            }
            if (otherFaction.isNormal() &&
                    material == Material.LECTERN &&
                    Confs.main().factions().protection().isTerritoryAllowLecternReading()) {
                return false;
            }
        }

        if (otherFaction.hasAccess(me, action, loc)) {
            return false;
        }

        if (action != PermissibleActions.PLATE && notify) {
            me.sendRichMessage(Confs.tl().protection().denied().getActionTerritory(), FactionResolver.of(otherFaction), Placeholder.unparsed("action", action.shortDescription()));
        }
        return true;
    }

    public static boolean denyUseItem(Player player, Location location, Material material, boolean checkDenyList, boolean notify) {
        String name = player.getName();
        MainConfig.Factions facConf = Confs.main().factions();
        if (facConf.protection().getPlayersWhoBypassAllProtection().contains(name)) {
            return false;
        }

        FPlayer me = FPlayers.fPlayers().get(player);
        if (me.adminBypass()) {
            return false;
        }

        FLocation loc = new FLocation(location);
        Faction otherFaction = loc.faction();

        if (FactionsPlugin.instance().landRaidControl().isRaidable(otherFaction)) {
            return false;
        }

        if (checkDenyList) {
            if (otherFaction.hasMembersOnline()) {
                if (!facConf.protection().getTerritoryDenyUsageMaterials().contains(material)) {
                    return false; // Item isn't one we're preventing for online factions.
                }
            } else {
                if (!facConf.protection().getTerritoryDenyUsageMaterialsWhenOffline().contains(material)) {
                    return false; // Item isn't one we're preventing for offline factions.
                }
            }
        }

        if (otherFaction.isWilderness()) {
            if (!facConf.protection().isWildernessDenyUsage() || facConf.protection().getWorldsNoWildernessProtection().contains(location.getWorld().getName())) {
                return false; // This is not faction territory. Use whatever you like here.
            }

            if (notify) {
                me.sendRichMessage(Confs.tl().protection().denied().getUseWilderness(),
                        Placeholder.component("thing", Component.translatable(MiscUtil.translationKey(material))));
            }

            return true;
        } else if (otherFaction.isSafeZone()) {
            if (!facConf.protection().isSafeZoneDenyUsage() || Permission.MANAGE_SAFE_ZONE.has(player)) {
                return false;
            }

            if (notify) {
                me.sendRichMessage(Confs.tl().protection().denied().getUseSafezone(),
                        Placeholder.component("thing", Component.translatable(MiscUtil.translationKey(material))));
            }

            return true;
        } else if (otherFaction.isWarZone()) {
            if (!facConf.protection().isWarZoneDenyUsage() || Permission.MANAGE_WAR_ZONE.has(player)) {
                return false;
            }

            if (notify) {
                me.sendRichMessage(Confs.tl().protection().denied().getUseWarzone(),
                        Placeholder.component("thing", Component.translatable(MiscUtil.translationKey(material))));
            }

            return true;
        }

        if (!otherFaction.hasAccess(me, PermissibleActions.ITEM, loc)) {
            if (notify) {
                me.sendRichMessage(Confs.tl().protection().denied().getUseTerritory(),
                        FactionResolver.of(otherFaction),
                        Placeholder.component("thing", Component.translatable(MiscUtil.translationKey(material))));
            }
            return true;
        }

        return false;
    }

    public static boolean denyDamage(Entity damager, Entity damagee, boolean notify) {
        FLocation defLoc = new FLocation(damagee.getLocation());
        Faction defLocFaction = defLoc.faction();

        // for damage caused by projectiles, getDamager() returns the projectile... what we need to know is the source
        if (damager instanceof Projectile projectile) {

            if (!(projectile.getShooter() instanceof Entity)) {
                return damagee instanceof Player && defLocFaction.isSafeZone() && Confs.main().factions().protection().isSafeZonePreventAllDamageToPlayers();
            }

            damager = (Entity) projectile.getShooter();
        }

        if (damager instanceof TNTPrimed || damager instanceof Creeper || damager instanceof ExplosiveMinecart) {
            EntityType type = damagee.getType();
            if (type == EntityType.ITEM_FRAME || type == EntityType.GLOW_ITEM_FRAME ||
                    type == EntityType.ARMOR_STAND || type == EntityType.PAINTING) {
                if (Protection.denyExplode(damager, new FLocation(damagee.getLocation()))) {
                    return true;
                }
            }
        }

        if (damager instanceof Player player) {
            Material material = switch (damagee.getType()) {
                case ITEM_FRAME, GLOW_ITEM_FRAME -> Material.ITEM_FRAME;
                case ARMOR_STAND -> Material.ARMOR_STAND;
                default -> null;
            };
            if (material != null && Protection.denyUseBlock(player, material, damagee.getLocation(), true)) {
                return true;
            }
        }

        if (!(damagee instanceof Player damagedPlayer)) {
            if (Confs.main().factions().protection().isSafeZoneBlockAllEntityDamage() && defLocFaction.isSafeZone()) {
                if (damager instanceof Player && notify) {
                    FPlayers.fPlayers().get((Player) damager).sendRichMessage(Confs.tl().protection().denied().getActionSafezone(),
                            Placeholder.unparsed("action", Confs.tl().protection().permissions().getAttack()));
                }
                return true;
            }
            if (Confs.main().factions().protection().isPeacefulBlockAllEntityDamage() && defLocFaction.isPeaceful()) {
                if (damager instanceof Player && notify) {
                    FPlayer fPlayer = FPlayers.fPlayers().get((Player) damager);
                    fPlayer.sendRichMessage(Confs.tl().protection().denied().getActionTerritory(),
                            FactionResolver.of(defLocFaction),
                            Placeholder.unparsed("action", Confs.tl().protection().permissions().getAttack()));
                }
                return true;
            }
            if (Confs.main().factions().protection().isTerritoryBlockEntityDamageMatchingPerms() && damager instanceof Player && defLocFaction.isNormal()) {
                FPlayer fPlayer = FPlayers.fPlayers().get((Player) damager);
                if (!defLocFaction.hasAccess(fPlayer, PermissibleActions.DESTROY, defLoc)) {
                    if (notify) {
                        fPlayer.sendRichMessage(Confs.tl().protection().denied().getActionTerritory(),
                                FactionResolver.of(defLocFaction),
                                Placeholder.unparsed("action", Confs.tl().protection().permissions().getAttack()));
                    }
                    return true;
                }
            }
            return false;
        }

        FPlayer defender = FPlayers.fPlayers().get(damagedPlayer);

        Location defenderLoc = damagedPlayer.getLocation();

        if (damager == damagee) {  // ender pearl usage and other self-inflicted damage
            return false;
        }

        if (Confs.main().plugins().worldGuard().isPVPPriority() && AbstractFactionsPlugin.instance().getWorldguard() != null && AbstractFactionsPlugin.instance().getWorldguard().isCustomPVPFlag(damagedPlayer)) {
            return false;
        }

        // Players can not take attack damage in a SafeZone, or possibly peaceful territory
        if (defLocFaction.noPvPInTerritory()) {
            if (damager instanceof Player plr) {
                if (notify && plr.canSee(damagedPlayer)) {
                    FPlayer attacker = FPlayers.fPlayers().get(plr);
                    if (defLocFaction.isSafeZone()) {
                        attacker.sendRichMessage(Confs.tl().protection().denied().getPvpSafezone());
                    } else if (defLocFaction.isPeaceful()) {
                        attacker.sendRichMessage(Confs.tl().protection().denied().getPvpPeacefulTerritory());
                    } else { // Unexpected, maybe new feature!
                        attacker.sendRichMessage(Confs.tl().protection().denied().getPvpCantHurt(), FPlayerResolver.of("target", defender));
                    }
                }
                return true;
            }
            return defLocFaction.noMonstersInTerritory();
        }

        if (!(damager instanceof Player damagerPlayer)) {
            return false;
        }

        FPlayer attacker = FPlayers.fPlayers().get(damagerPlayer);
        notify = notify && damagerPlayer.canSee(damagedPlayer);

        if (attacker.asPlayer() == null) {
            return false;
        }

        MainConfig.Factions facConf = Confs.main().factions();
        if (notify && facConf.pvp().isDisableNotificationWhenAttackerVanished() && attacker.isVanished()) {
            notify = false;
        }
        if (facConf.protection().getPlayersWhoBypassAllProtection().contains(attacker.name())) {
            return false;
        }

        if (attacker.loginPVPDisabled()) {
            if (notify) {
                attacker.sendRichMessage(Confs.tl().protection().denied().getPvpLogin(), Placeholder.unparsed("seconds", String.valueOf(facConf.pvp().getNoPVPDamageToOthersForXSecondsAfterLogin())));
            }
            return true;
        }

        Faction locFaction = new FLocation(damagerPlayer).faction();

        // so we know from above that the defender isn't in a safezone... what about the attacker, sneaky dog that he might be?
        if (locFaction.noPvPInTerritory()) {
            if (notify) {
                if (locFaction.isSafeZone()) {
                    attacker.sendRichMessage(Confs.tl().protection().denied().getPvpSafezone());
                } else if (locFaction.isPeaceful()) {
                    attacker.sendRichMessage(Confs.tl().protection().denied().getPvpPeacefulTerritory());
                } else { // Unexpected, maybe new feature!
                    attacker.sendRichMessage(Confs.tl().protection().denied().getPvpCantHurt(), FPlayerResolver.of("target", defender));
                }
            }
            return true;
        }

        if (locFaction.isWarZone() && defLocFaction.isWarZone() && facConf.protection().isWarZoneFriendlyFire()) {
            return false;
        }

        return denyPvp(attacker, defender, defenderLoc, notify);
    }

    @ApiStatus.AvailableSince("4.7.3")
    public static boolean denyOfflineDamage(FPlayer attacker, Entity damagee) {
        FLocation defLoc = new FLocation(damagee.getLocation());
        Faction defLocFaction = defLoc.faction();
        MainConfig.Factions.Protection protection = Confs.main().factions().protection();

        if (!(damagee instanceof Player damagedPlayer)) {
            if (protection.isSafeZoneBlockAllEntityDamage() && defLocFaction.isSafeZone()) {
                return true;
            }
            if (protection.isPeacefulBlockAllEntityDamage() && defLocFaction.isPeaceful()) {
                return true;
            }
            return protection.isTerritoryBlockEntityDamageMatchingPerms() && defLocFaction.isNormal() &&
                    !defLocFaction.hasAccess(attacker, PermissibleActions.DESTROY, defLoc);
        }

        if (Confs.main().plugins().worldGuard().isPVPPriority() && AbstractFactionsPlugin.instance().getWorldguard() != null && AbstractFactionsPlugin.instance().getWorldguard().isCustomPVPFlag(damagedPlayer)) {
            return false;
        }

        if (defLocFaction.noPvPInTerritory()) {
            return true;
        }

        if (protection.getPlayersWhoBypassAllProtection().contains(attacker.name())) {
            return false;
        }

        if (defLocFaction.isWarZone() && protection.isWarZoneFriendlyFire()) {
            return false;
        }

        return denyPvp(attacker, FPlayers.fPlayers().get(damagedPlayer), damagedPlayer.getLocation(), false);
    }

    private static boolean denyPvp(FPlayer attacker, FPlayer defender, Location defenderLoc, boolean notify) {
        MainConfig.Factions facConf = Confs.main().factions();
        Faction defLocFaction = new FLocation(defenderLoc).faction();

        if (facConf.pvp().getWorldsIgnorePvP().contains(defenderLoc.getWorld().getName())) {
            return false;
        }

        Faction defendFaction = defender.faction();
        Faction attackFaction = attacker.faction();

        if (attackFaction.isWilderness() && facConf.pvp().isDisablePVPForFactionlessPlayers()) {
            if (notify) {
                attacker.sendRichMessage(Confs.tl().protection().denied().getPvpRequireFaction());
            }
            return true;
        } else if (defendFaction.isWilderness()) {
            if (defLocFaction == attackFaction && facConf.pvp().isEnablePVPAgainstFactionlessInAttackersLand()) {
                // Allow PVP vs. Factionless in attacker's faction territory
                return false;
            } else if (facConf.pvp().isDisablePVPForFactionlessPlayers()) {
                if (notify) {
                    attacker.sendRichMessage(Confs.tl().protection().denied().getPvpFactionless());
                }
                return true;
            }
        }

        if (!defLocFaction.isWarZone() || facConf.pvp().isDisablePeacefulPVPInWarzone()) {
            if (defendFaction.isPeaceful() || attackFaction.isPeaceful()) {
                if (notify) {
                    attacker.sendRichMessage(Confs.tl().protection().denied().getPvpPeaceful());
                }
                return true;
            }
        }

        Relation relation = defendFaction.relationTo(attackFaction);

        // You can not hurt neutral factions
        if (facConf.pvp().isDisablePVPBetweenNeutralFactions() && relation.isNeutral()) {
            if (notify) {
                attacker.sendRichMessage(Confs.tl().protection().denied().getPvpNeutral());
            }
            return true;
        }

        // Players without faction may be hurt anywhere
        if (!defender.hasFaction()) {
            return false;
        }

        // You can never hurt faction members or allies
        if (relation.isMember() || relation.isAlly() || relation.isTruce()) {
            if (notify) {
                attacker.sendRichMessage(Confs.tl().protection().denied().getPvpCantHurt(), FPlayerResolver.of("target", defender));
            }
            return true;
        }

        boolean ownTerritory = defender.isInOwnTerritory();

        // You can not hurt neutrals in their own territory.
        if (ownTerritory && relation.isNeutral()) {
            if (notify) {
                attacker.sendRichMessage(Confs.tl().protection().denied().getPvpNeutralFail(), FPlayerResolver.of("target", defender));
                defender.sendRichMessage(Confs.tl().protection().denied().getPvpTried(), FPlayerResolver.of("attacker", attacker));
            }
            return true;
        }

        return false;
    }
}
