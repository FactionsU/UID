package dev.kitteh.factions.listener;

import dev.kitteh.factions.FLocation;
import dev.kitteh.factions.FPlayer;
import dev.kitteh.factions.FPlayers;
import dev.kitteh.factions.Faction;
import dev.kitteh.factions.FactionsPlugin;
import dev.kitteh.factions.Universe;
import dev.kitteh.factions.config.Confs;
import dev.kitteh.factions.permissible.Relation;
import dev.kitteh.factions.plugin.AbstractFactionsPlugin;
import dev.kitteh.factions.protection.Protection;
import dev.kitteh.factions.upgrade.UpgradeSettings;
import dev.kitteh.factions.upgrade.Upgrades;
import dev.kitteh.factions.util.WorldUtil;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LingeringPotion;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.LingeringPotionSplashEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;
import org.bukkit.projectiles.ProjectileSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ListenDamage implements Listener {
    private final AbstractFactionsPlugin plugin;
    private final NamespacedKey throwerKey;

    public ListenDamage(AbstractFactionsPlugin plugin) {
        this.plugin = plugin;
        this.throwerKey = new NamespacedKey(plugin, "lingering_potion_thrower");
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onEntityDeath(EntityDeathEvent event) {
        if (!WorldUtil.isEnabled(event.getEntity())) {
            return;
        }

        if (event.getEntity() instanceof Player player) {
            FactionsPlugin.instance().landRaidControl().onDeath(player);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!WorldUtil.isEnabled(event.getEntity())) {
            return;
        }

        if (event.getEntity() instanceof Player plr && FPlayers.fPlayers().get(plr).respawnInvulnerable()) {
            switch (event.getCause()) {
                case KILL, SUICIDE, VOID -> {
                    // Probably should let that happen...
                }
                default -> {
                    event.setCancelled(true);
                    return;
                }
            }
        }

        if (event.getEntity() instanceof Player plr && event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            Faction faction = FPlayers.fPlayers().get(plr).faction();
            int lvl = faction.upgradeLevel(Upgrades.FALL_DAMAGE_REDUCTION);
            if (new FLocation(plr).faction() == faction && lvl > 0) {
                UpgradeSettings settings = Universe.universe().upgradeSettings(Upgrades.FALL_DAMAGE_REDUCTION);
                double reduction = settings.valueAt(Upgrades.Variables.PERCENT, lvl).doubleValue();
                reduction = Math.min(1, reduction);
                reduction = Math.max(0, reduction);
                event.setDamage(event.getDamage() * (1 - reduction));
            }
        }

        if (event instanceof EntityDamageByEntityEvent sub) {
            if (Protection.denyDamage(sub.getDamager(), sub.getEntity(), true)) {
                event.setCancelled(true);
            }
        } else if (Confs.main().factions().protection().isSafeZonePreventAllDamageToPlayers() && isPlayerInSafeZone(event.getEntity())) {
            // Players can not take any damage in a Safe Zone
            event.setCancelled(true);
        } else if (event.getCause() == EntityDamageEvent.DamageCause.FALL && event.getEntity() instanceof Player player) {
            FPlayer fPlayer = FPlayers.fPlayers().get(player);
            if (!fPlayer.takeFallDamage()) {
                event.setCancelled(true); // Falling after /f fly
            }
        }
    }

    private boolean isPlayerInSafeZone(Entity damagee) {
        return damagee instanceof Player plr && new FLocation(plr.getLocation()).faction().isSafeZone();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRespawnInvulnerableAttack(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player) || !WorldUtil.isEnabled(event.getEntity())) {
            return;
        }

        Entity damager = event.getDamager();
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) {
            damager = shooter;
        }
        if (damager instanceof Player player) {
            FPlayer fPlayer = FPlayers.fPlayers().get(player);
            if (fPlayer.respawnInvulnerable()) {
                fPlayer.sendRichMessage(Confs.tl().commands().home().getInvulnerableNoMore());
                fPlayer.respawnInvulnerability(0);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTerritoryDamageBoost(EntityDamageByEntityEvent event) {
        if (!WorldUtil.isEnabled(event.getEntity())) {
            return;
        }

        Entity damager = event.getDamager();
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) {
            damager = shooter;
        }
        if (!(damager instanceof Player player)) {
            return;
        }

        Faction territoryFaction = new FLocation(player).faction();
        Faction playerFaction = FPlayers.fPlayers().get(player).faction();

        int lvl = territoryFaction.upgradeLevel(Upgrades.TERRITORY_DAMAGE_BOOST);
        if (lvl <= 0 || !(territoryFaction == playerFaction || playerFaction.relationTo(territoryFaction) == Relation.ALLY)) {
            return;
        }

        double boost = Universe.universe().upgradeSettings(Upgrades.TERRITORY_DAMAGE_BOOST).valueAt(Upgrades.Variables.PERCENT, lvl).doubleValue();
        boost = Math.max(0, boost);
        event.setDamage(event.getDamage() * (1 + boost));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTerritoryDamageResistance(EntityDamageByEntityEvent event) {
        if (!WorldUtil.isEnabled(event.getEntity())) {
            return;
        }

        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        Entity damager = event.getDamager();
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) {
            damager = shooter;
        }
        if (!(damager instanceof Player)) {
            return;
        }

        Faction territoryFaction = new FLocation(player).faction();
        Faction playerFaction = FPlayers.fPlayers().get(player).faction();

        int lvl = territoryFaction.upgradeLevel(Upgrades.TERRITORY_DAMAGE_RESISTANCE);
        if (lvl <= 0 || !(territoryFaction == playerFaction || playerFaction.relationTo(territoryFaction) == Relation.ALLY)) {
            return;
        }

        double reduction = Universe.universe().upgradeSettings(Upgrades.TERRITORY_DAMAGE_RESISTANCE).valueAt(Upgrades.Variables.PERCENT, lvl).doubleValue();
        reduction = Math.clamp(reduction, 0, 1);
        event.setDamage(event.getDamage() * (1 - reduction));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamageMonitor(EntityDamageEvent event) {
        if (!WorldUtil.isEnabled(event.getEntity())) {
            return;
        }

        Entity damagee = event.getEntity();
        boolean playerHurt = damagee instanceof Player;

        if (event instanceof EntityDamageByEntityEvent) {
            Entity damager = ((EntityDamageByEntityEvent) event).getDamager();

            if (damager instanceof Projectile projectile) {
                if (projectile.getShooter() instanceof Entity) {
                    damager = (Entity) projectile.getShooter();
                }
            }

            if (playerHurt) {
                cancelWarmup((Player) damagee);
                if ((damager instanceof Player) || Confs.main().commands().fly().isDisableOnHurtByMobs()) {
                    cancelFFly((Player) damagee);
                }
            }
            if (damager instanceof Player) {
                cancelWarmup((Player) damager);
                if ((playerHurt && Confs.main().commands().fly().isDisableOnHurtingPlayers()) ||
                        (!playerHurt && disablesFlightWhenHurt(damagee))) {
                    cancelFFly((Player) damager);
                }
            }
        }

        // entity took generic damage?
        if (playerHurt) {
            Player player = (Player) damagee;
            cancelWarmup(player);
            if (Confs.main().commands().fly().isDisableOnGenericDamage()) {
                cancelFFly(player);
            }
        }
    }

    private boolean disablesFlightWhenHurt(Entity mob) {
        var fly = Confs.main().commands().fly();
        return fly.isDisableOnHurtingMobs() &&
                !fly.getKeepOnHurtingMobTypes().contains(mob.getType()) &&
                fly.getKeepOnHurtingMobsWithKeys().stream().noneMatch(mob.getPersistentDataContainer()::has);
    }

    private void cancelFFly(Player player) {
        if (player == null) {
            return;
        }

        var flyTl = Confs.tl().commands().fly();
        FPlayer fPlayer = FPlayers.fPlayers().get(player);
        if (fPlayer.flying()) {
            fPlayer.flying(false, false);
            fPlayer.sendRichMessage(flyTl.getDamage());
            if (fPlayer.autoFlying()) {
                fPlayer.autoFlying(false);
                fPlayer.sendRichMessage(flyTl.getAuto(), Placeholder.unparsed("state", "disabled"));
            }
        }
    }

    public void cancelWarmup(Player player) {
        if (player == null) {
            return;
        }
        FPlayer me = FPlayers.fPlayers().get(player);
        if (me.warmingUp()) {
            me.cancelWarmup();
            me.sendRichMessage(Confs.tl().commands().generic().getWarmupCancelled());
        }
    }


    // mainly for flaming arrows; don't want allies or people in safe zones to be ignited even after damage event is cancelled
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityCombustByEntity(EntityCombustByEntityEvent event) {
        if (!WorldUtil.isEnabled(event.getEntity())) {
            return;
        }

        if (Protection.denyDamage(event.getCombuster(), event.getEntity(), false)) {
            event.setCancelled(true);
        }
    }

    private static final Set<PotionEffectType> badPotionEffects = new LinkedHashSet<>(Arrays.asList(
            PotionEffectType.BLINDNESS,
            PotionEffectType.NAUSEA,
            PotionEffectType.INSTANT_DAMAGE,
            PotionEffectType.HUNGER,
            PotionEffectType.POISON,
            PotionEffectType.SLOWNESS,
            PotionEffectType.MINING_FATIGUE,
            PotionEffectType.WEAKNESS,
            PotionEffectType.WITHER,
            PotionEffectType.INFESTED,
            PotionEffectType.OOZING,
            PotionEffectType.WEAVING,
            PotionEffectType.WIND_CHARGED
    ));

    private static boolean isHarmful(Collection<PotionEffect> effects) {
        return effects.stream().anyMatch(effect -> badPotionEffects.contains(effect.getType()));
    }

    private boolean denyUnknownPotion(LivingEntity target) {
        return target instanceof Player && Confs.main().factions().protection().isNoPVPLandBlockUnknownPotions() &&
                new FLocation(target.getLocation()).faction().noPvPInTerritory();
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onLingeringPotionLaunch(ProjectileLaunchEvent event) {
        if (event.getEntity() instanceof LingeringPotion potion && potion.getShooter() instanceof Player player && WorldUtil.isEnabled(potion)) {
            potion.getPersistentDataContainer().set(this.throwerKey, PersistentDataType.STRING, player.getUniqueId().toString());
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onLingeringPotionSplash(LingeringPotionSplashEvent event) {
        String thrower = event.getEntity().getPersistentDataContainer().get(this.throwerKey, PersistentDataType.STRING);
        if (thrower != null) {
            event.getAreaEffectCloud().getPersistentDataContainer().set(this.throwerKey, PersistentDataType.STRING, thrower);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onAreaEffectCloudApply(AreaEffectCloudApplyEvent event) {
        AreaEffectCloud cloud = event.getEntity();
        if (!WorldUtil.isEnabled(cloud)) {
            return;
        }

        List<PotionEffect> effects = new ArrayList<>(cloud.getCustomEffects());
        if (cloud.getBasePotionType() instanceof PotionType type) {
            effects.addAll(type.getPotionEffects());
        }
        if (!isHarmful(effects)) {
            return;
        }

        Entity source = cloud.getSource() instanceof Entity entity ? entity : null;
        FPlayer thrower = source instanceof Player player ? FPlayers.fPlayers().get(player) : null;
        if (source == null) {
            String throwerId = cloud.getPersistentDataContainer().get(this.throwerKey, PersistentDataType.STRING);
            if (throwerId == null) {
                event.getAffectedEntities().removeIf(this::denyUnknownPotion);
                return;
            }
            thrower = FPlayers.fPlayers().get(UUID.fromString(throwerId));
            source = thrower.asPlayer();
        }

        if (thrower != null && thrower.faction().isPeaceful()) {
            if (effects.stream().allMatch(e -> e.getType().equals(PotionEffectType.WEAKNESS))) {
                event.getAffectedEntities().removeIf(target -> target.getType() != EntityType.ZOMBIE_VILLAGER);
            } else {
                event.setCancelled(true);
            }
            return;
        }

        for (LivingEntity target : List.copyOf(event.getAffectedEntities())) {
            if (source == null ? Protection.denyOfflineDamage(thrower, target) : Protection.denyDamage(source, target, false)) {
                event.getAffectedEntities().remove(target);
            }
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPotionSplashEvent(PotionSplashEvent event) {
        if (!WorldUtil.isEnabled(event.getEntity())) {
            return;
        }

        if (!isHarmful(event.getPotion().getEffects())) {
            return;
        }

        ProjectileSource thrower = event.getPotion().getShooter();
        if (!(thrower instanceof Entity)) {
            for (LivingEntity target : event.getAffectedEntities()) {
                if (denyUnknownPotion(target)) {
                    event.setIntensity(target, 0);
                }
            }
            return;
        }

        if (thrower instanceof Player player) {
            FPlayer fPlayer = FPlayers.fPlayers().get(player);
            if (fPlayer.faction().isPeaceful()) {
                if (event.getPotion().getEffects().stream().allMatch(e -> e.getType().equals(PotionEffectType.WEAKNESS))) {
                    for (LivingEntity target : event.getAffectedEntities()) {
                        if (target.getType() != EntityType.ZOMBIE_VILLAGER) {
                            event.setIntensity(target, 0);
                        }
                    }
                    return;
                }
                event.setCancelled(true);
                return;
            }
        }

        // scan through affected entities to make sure they're all valid targets
        for (LivingEntity target : event.getAffectedEntities()) {
            if (Protection.denyDamage((Entity) thrower, target, true)) {
                event.setIntensity(target, 0.0);  // affected entity list doesn't accept modification (so no iter.remove()), but this works
            }
        }
    }


}
