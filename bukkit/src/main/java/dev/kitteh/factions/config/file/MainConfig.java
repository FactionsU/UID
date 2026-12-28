package dev.kitteh.factions.config.file;

import dev.kitteh.factions.Faction;
import dev.kitteh.factions.policy.RentFailurePolicy;
import dev.kitteh.factions.annotation.NoFinalFields;
import dev.kitteh.factions.config.annotation.Comment;
import dev.kitteh.factions.config.annotation.WipeOnReload;
import dev.kitteh.factions.permissible.Relation;
import dev.kitteh.factions.permissible.Role;
import dev.kitteh.factions.plugin.AbstractFactionsPlugin;
import dev.kitteh.factions.util.MiscUtil;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;

@NoFinalFields
@SuppressWarnings({"FieldCanBeLocal", "FieldMayBeFinal", "BooleanMethodIsAlwaysInverted", "MismatchedQueryAndUpdateOfCollection"})
public class MainConfig {
    public static class AVeryFriendlyFactionsConfig {
        @SuppressWarnings("unused")
        @Comment("""
                This is the config version, used for migrating on plugin updates.
                Don't change this value yourself, or you could damage all configs!""")
        private int version = 14;

        @Comment("""
                Debug
                Enables some specific extra messages to the log. Typically not useful.""")
        private boolean debug = false;

        public boolean isDebug() {
            return debug;
        }
    }

    public static class Commands {
        public static class Description {
            @Comment("If -1, no limit.")
            private int maxLength = -1;

            public int getMaxLength() {
                return maxLength;
            }
        }

        public static class Kick {
            @Comment("If true, players can be kicked while standing in enemy territory")
            private boolean allowKickInEnemyTerritory = false;

            public boolean isAllowKickInEnemyTerritory() {
                return allowKickInEnemyTerritory;
            }
        }

        public static class Fly {
            public static class Particles {
                @Comment("Speed of the particles, can be decimal value")
                private double speed = 0.02;
                @Comment("Amount spawned")
                private int amount = 20;
                @Comment("How often should we spawn these particles?\n" +
                        "0 disables this completely")
                private double spawnRate = 0.2;
                private boolean colorRelationally = true;
                @Comment("Particle color as a hex string. Only relevant if colorRelationally is false and the particle can be colored")
                private String colorARGB = Integer.toHexString(Color.GREEN.asARGB());
                private transient Color color;

                public double getSpeed() {
                    return speed;
                }

                public int getAmount() {
                    return amount;
                }

                public double getSpawnRate() {
                    return spawnRate;
                }

                public boolean isColorRelationally() {
                    return colorRelationally;
                }

                public Color getColorARGB() {
                    if (color == null) {
                        try {
                            color = Color.fromARGB(Integer.parseInt(colorARGB, 16));
                        } catch (NumberFormatException _) {
                            AbstractFactionsPlugin.instance().getLogger().warning("Invalid colorARGB value: " + colorARGB);
                            color = Color.GREEN;
                        }
                    }
                    return color;
                }
            }

            @Comment("Warmup seconds before command executes. Set to 0 for no warmup.")
            private int delay = 0;
            @Comment("True to enable the fly command, false to disable")
            private boolean enable = true;
            @Comment("""
                    If a player leaves fly (out of territory or took damage)
                    how long (in seconds) should they not take fall damage for?
                    Set to 0 to have them always take fall damage.""")
            private int fallDamageCooldown = 3;
            @Comment("""
                    From how far away a player can disable another's flight by being enemy
                    Set to 0 if wanted disable
                    Note: Will produce lag at higher numbers""")
            private int enemyRadius = 7;
            @Comment("How frequently to check enemy radius, in seconds. Set to 0 to disable checking.")
            private int radiusCheck = 1;
            @Comment("Should we disable flight if the player has suffered generic damage")
            private boolean disableOnGenericDamage = false;
            @Comment("Should flight be disabled if the player has hurt mobs?")
            private boolean disableOnHurtingMobs = true;
            @Comment("""
                    Entity types that do not disable flight when hurt, even if disableOnHurtingMobs is true
                    https://hub.spigotmc.org/javadocs/bukkit/org/bukkit/entity/EntityType.html""")
            private Set<String> keepOnHurtingMobTypes = new HashSet<>();
            @WipeOnReload
            private transient Set<EntityType> keepOnHurtingMobTypesType;
            @Comment("""
                    Persistent data keys (namespace:key), set on mobs by other plugins
                    Hurting a mob that has one of them does not disable flight, even if disableOnHurtingMobs is true""")
            private Set<String> keepOnHurtingMobsWithKeys = new HashSet<>();
            @WipeOnReload
            private transient Set<NamespacedKey> keepOnHurtingMobsWithKeysKey;
            @Comment("Should flight be disabled if the player has hurt players?")
            private boolean disableOnHurtingPlayers = true;
            @Comment("Should players lose flight status while autoclaiming into territory they cannot fly in?")
            private boolean disableFlightDuringAutoclaim = false;
            @Comment("Should flight be disabled if the player is hurt by mobs?")
            private boolean disableOnHurtByMobs = true;

            @Comment("""
                    Trails show below the players foot when flying, faction.fly.trails
                    Players can enable them with /f trail on/off
                    Players can also set which effect to show /f trail effect <particle> only if they have faction.fly.trails.<particle>""")
            private Particles particles = new Particles();

            public int getDelay() {
                return delay;
            }

            public boolean isEnable() {
                return enable;
            }

            public int getFallDamageCooldown() {
                return fallDamageCooldown;
            }

            public int getEnemyRadius() {
                return enemyRadius;
            }

            public int getRadiusCheck() {
                return radiusCheck;
            }

            public boolean isDisableOnGenericDamage() {
                return disableOnGenericDamage;
            }

            public boolean isDisableOnHurtingMobs() {
                return disableOnHurtingMobs;
            }

            public Set<EntityType> getKeepOnHurtingMobTypes() {
                if (keepOnHurtingMobTypesType == null) {
                    keepOnHurtingMobTypesType = MiscUtil.typeSetFromStringSet(keepOnHurtingMobTypes, MiscUtil.ENTITY_TYPE_FUNCTION);
                }
                return keepOnHurtingMobTypesType;
            }

            public Set<NamespacedKey> getKeepOnHurtingMobsWithKeys() {
                if (keepOnHurtingMobsWithKeysKey == null) {
                    keepOnHurtingMobsWithKeysKey = MiscUtil.typeSetFromStringSet(keepOnHurtingMobsWithKeys, NamespacedKey::fromString);
                }
                return keepOnHurtingMobsWithKeysKey;
            }

            public boolean isDisableOnHurtingPlayers() {
                return disableOnHurtingPlayers;
            }

            public boolean isDisableFlightDuringAutoclaim() {
                return disableFlightDuringAutoclaim;
            }

            public boolean isDisableOnHurtByMobs() {
                return disableOnHurtByMobs;
            }

            public Particles particles() {
                return particles;
            }
        }

        public static class Home {
            @Comment("Warmup seconds before command executes. Set to 0 for no warmup.")
            private int delay = 0;

            public int getDelay() {
                return delay;
            }
        }

        public static class Invite {
            @Comment("How long, in minutes, before an invite expires. Set to 0 or -1 for no expiration.")
            private int expiry = -1;

            public int getExpiry() {
                return expiry;
            }
        }

        public static class Link {
            @Comment("Default URL")
            private String defaultURL = "No link set";

            public String getDefaultURL() {
                return defaultURL;
            }
        }

        public static class MapCmd {
            @Comment("""
                    This will help limit how many times a player can be sent a map of factions.
                    Set this to the cooldown you want, in milliseconds, for a map to be shown to a player.
                    This can prevent some teleportation-based exploits for finding factions.
                    The old default was 2000, which blocks any movement faster than running.
                    The new default is 700, which should also allow boats and horses.""")
            private int cooldown = 700;

            public int getCooldown() {
                return cooldown;
            }
        }

        public static class Near {
            @Comment("""
                    Making this radius larger increases lag, do so at your own risk
                    If on a high radius it is advised to add a cooldown to the command
                    Also using {distance} placeholder in the lang would cause more lag on a bigger radius""")
            private int radius = 20;

            public int getRadius() {
                return radius;
            }
        }

        public static class SeeChunk {
            @Comment("Get a list of particle names here: https://factions.support/particles/")
            private String particleName = "DUST";
            @Comment("If the chosen particle is compatible with coloring we will color\n" +
                    "it based on the current chunk's faction")
            private boolean relationalColor = true;
            @Comment("How often should we update the particles to the current player's location?")
            private double particleUpdateTime = 0.75;

            public String getParticleName() {
                return particleName;
            }

            public boolean isRelationalColor() {
                return relationalColor;
            }

            public double getParticleUpdateTime() {
                return particleUpdateTime;
            }
        }

        public static class Show {
            @Comment("Factions that should be exempt from /f show, case sensitive, useful for a server-team faction")
            private List<String> exempt = new ArrayList<>() {
                {
                    this.add("put_faction_tag_here");
                }
            };

            public List<String> getExempt() {
                return exempt != null ? Collections.unmodifiableList(exempt) : Collections.emptyList();
            }
        }

        public static class Stuck {
            @Comment("Warmup seconds before command executes. Set to 0 for no warmup.")
            private int delay = 30;
            @Comment("""
                    This radius defines how far from where they ran the command the player
                    may travel while waiting to be unstuck. If they leave this radius, the
                    command will be cancelled.""")
            private int radius = 10;
            @Comment("Search radius allowed for finding safe chunks.")
            private int searchRadius = 30;

            public int getDelay() {
                return delay;
            }

            public int getRadius() {
                return radius;
            }

            public int getSearchRadius() {
                return searchRadius;
            }
        }

        public static class TNT {
            private int maxRadius = 5;

            public int getMaxRadius() {
                return maxRadius;
            }

            @Deprecated(forRemoval = true, since = "4.6.0")
            @ApiStatus.ScheduledForRemoval(inVersion = "5.0.0")
            public int getMaxStorage() {
                return 0;
            }

            @Deprecated(forRemoval = true, since = "4.1.0")
            @ApiStatus.ScheduledForRemoval(inVersion = "5.0.0")
            @SuppressWarnings("unused")
            public boolean isAboveMaxStorage(int amount) {
                return true;
            }

            @Deprecated(forRemoval = true, since = "4.6.0")
            @ApiStatus.ScheduledForRemoval(inVersion = "5.0.0")
            public boolean isEnable() {
                return false;
            }
        }

        public static class Warp {
            @Comment("Warmup seconds before command executes. Set to 0 for no warmup.")
            private int delay = 0;
            @Comment("Outdated - use the upgrade now. Kept in the short term for lazy config migration.")
            private int maxWarps = 5;

            public int getDelay() {
                return delay;
            }

            public int getMaxWarps() {
                return maxWarps;
            }
        }

        public static class ToolTips {
            @Comment("Outdated tooltips - left as reference - removing in a future version")
            private List<String> faction = new ArrayList<>() {
                {
                    this.add("&6Leader: &f{leader}");
                    this.add("&6Claimed: &f{chunks}");
                    this.add("&6Raidable: &f{raidable}");
                    this.add("&6Warps: &f{warps}");
                    this.add("&6Power: &f{power}/{maxPower}");
                    this.add("&6Members: &f{online}/{members}");
                }
            };
            @Comment("Outdated tooltips - left as reference - removing in a future version")
            private List<String> player = new ArrayList<>() {
                {
                    this.add("&6Last Seen: &f{lastSeen}");
                    this.add("&6Power: &f{player-power}");
                    this.add("&6Rank: &f{group}");
                    this.add("&6Balance: &a${balance}");
                }
            };

            public List<String> getFaction() {
                return faction != null ? Collections.unmodifiableList(faction) : Collections.emptyList();
            }

            public List<String> getPlayer() {
                return player != null ? Collections.unmodifiableList(player) : Collections.emptyList();
            }
        }

        private Description description = new Description();
        private Kick kick = new Kick();
        private Fly fly = new Fly();
        private Home home = new Home();
        private Invite invite = new Invite();
        private Link link = new Link();
        private MapCmd map = new MapCmd();
        private Near near = new Near();
        private SeeChunk seeChunk = new SeeChunk();
        private Show show = new Show();
        private Stuck stuck = new Stuck();
        @Comment("TNT bank!")
        private TNT tnt = new TNT();
        private ToolTips toolTips = new ToolTips();
        private Warp warp = new Warp();

        public Description description() {
            return description;
        }

        public Kick kick() {
            return kick;
        }

        public Fly fly() {
            return fly;
        }

        public Home home() {
            return home;
        }

        public Invite invite() {
            return invite;
        }

        public Link link() {
            return link;
        }

        public MapCmd map() {
            return map;
        }

        public Near near() {
            return near;
        }

        public SeeChunk seeChunk() {
            return seeChunk;
        }

        public Show show() {
            return show;
        }

        public Stuck stuck() {
            return stuck;
        }

        public TNT tnt() {
            return tnt;
        }

        @SuppressWarnings("unused")
        public ToolTips toolTips() {
            return toolTips;
        }

        public Warp warp() {
            return warp;
        }
    }

    public static class Factions {
        public static class LandRaidControl {
            public static class DTR {
                private double startingDTR = 2.0;
                private double maxDTR = 10.0;
                private double minDTR = -3.0;
                private double perPlayer = 1;
                private double regainPerMinutePerPlayer = 0.05;
                private double regainPerMinuteMaxRate = 0.1;
                private double lossPerDeath = 1;
                @Comment("Time, in seconds, to freeze DTR regeneration after a faction member dies")
                private int freezeTime = 0;
                private boolean freezePreventsJoin = true;
                private boolean freezePreventsLeave = true;
                private boolean freezePreventsDisband = true;
                private double freezeKickPenalty = 0.5;
                private String freezeTimeFormat = "H:mm:ss";
                @Comment("Additional claims allowed for each player in the faction")
                private int landPerPlayer = 3;
                @Comment("Claims the faction starts with.\n" +
                        "Note: A faction of one player has this many PLUS the perPlayer amount.")
                private int landStarting = 6;
                private int decimalDigits = 2;
                private Map<String, Number> worldDeathModifiers = new HashMap<>() {
                    {
                        this.put("world_nether", 0.5D);
                        this.put("world_the_end", 0.25D);
                    }
                };
                @Comment("""
                        DTR stealing. 0 to disable, 1 to give the killing player's faction all of the target player's faction's lost DTR,
                        0.5 to give the killing faction half of what was lost, etc.
                        Negative values will give the incredibly wild option of taking DTR from the killer's faction too.""")
                private double vampirism = 0;

                @Comment("""
                        If true, the DTR loss reduction upgrade also reduces how much DTR a killer steals via vampirism.
                        If false, vampirism is based on the full DTR loss, ignoring the reduction.""")
                private boolean dtrLossReductionAffectsVampirism = false;

                public int getDecimalDigits() {
                    return decimalDigits;
                }

                public int getLandPerPlayer() {
                    return landPerPlayer;
                }

                public int getLandStarting() {
                    return landStarting;
                }

                public int getFreezeTime() {
                    return freezeTime;
                }

                public String getFreezeTimeFormat() {
                    return freezeTimeFormat;
                }

                public boolean isFreezePreventsJoin() {
                    return freezePreventsJoin;
                }

                public boolean isFreezePreventsLeave() {
                    return freezePreventsLeave;
                }

                public boolean isFreezePreventsDisband() {
                    return freezePreventsDisband;
                }

                public double getFreezeKickPenalty() {
                    return freezeKickPenalty;
                }

                public double getMinDTR() {
                    return minDTR;
                }

                public double getPerPlayer() {
                    return perPlayer;
                }

                public double getRegainPerMinutePerPlayer() {
                    return regainPerMinutePerPlayer;
                }

                public double getRegainPerMinuteMaxRate() {
                    return regainPerMinuteMaxRate;
                }

                public double getMaxDTR() {
                    return maxDTR;
                }

                public double getStartingDTR() {
                    return startingDTR;
                }

                /// Not used directly by the plugin, as it uses the helper method.
                ///
                /// @return loss per death
                /// @see #getLossPerDeath(World)
                @SuppressWarnings("unused")
                public double getLossPerDeathBase() {
                    return this.lossPerDeath;
                }

                public double getLossPerDeath(World world) {
                    if (this.worldDeathModifiers == null) {
                        this.worldDeathModifiers = new HashMap<>();
                    }
                    return this.lossPerDeath * this.worldDeathModifiers.getOrDefault(world.getName(), 1D).doubleValue();
                }

                public double getVampirism() {
                    return vampirism;
                }

                public boolean isDtrLossReductionAffectsVampirism() {
                    return dtrLossReductionAffectsVampirism;
                }
            }

            public static class Power {
                private double playerMin = -10.0D;
                private double playerMax = 10.0D;
                private double playerStarting = 0.0D;
                @Comment("Default health rate of 0.2 takes 5 minutes to recover one power")
                private double powerPerMinute = 0.2;
                @Comment("How much is lost on death")
                private double lossPerDeath = 4.0;
                @Comment("Does a player regenerate power while offline?")
                private boolean regenOffline = false;
                @Comment("A player loses this much per day offline")
                private double offlineLossPerDay = 0.0;
                @Comment("A player stops losing power from being offline once they reach this amount")
                private double offlineLossLimit = 0.0;
                @Comment("If greater than 0, used as a cap for how much power a faction can have\n" +
                        "Additional power from players beyond this acts as a \"buffer\" of sorts")
                private double factionMax = 0.0;
                private boolean respawnHomeFromNoPowerLossWorlds = true;
                private Set<String> worldsNoPowerLoss = new HashSet<>() {
                    {
                        this.add("exampleWorld");
                    }
                };
                private boolean peacefulMembersDisablePowerLoss = true;
                private boolean warZonePowerLoss = true;
                private boolean wildernessPowerLoss = true;
                @Comment("Disallow joining/leaving/kicking while power is negative")
                private boolean canLeaveWithNegativePower = true;
                @Comment("""
                        Allow a faction to be raided if they have more land than power.
                        This will make claimed territory lose all protections
                          allowing factions to open chests, break blocks, etc. if they
                          have more claimed chunks (land) than power. (See raidabilityOnEqualLandAndPower)""")
                private boolean raidability = false;
                @Comment("Determines if the requirement for raidability is land>=power (true) or\n" +
                        "land>power (false)")
                private boolean raidabilityOnEqualLandAndPower = true;
                @Comment("""
                        After a player dies, how long should the faction not be able to regen power?
                        This resets on each death but does not accumulate.
                        Set to 0 for no freeze. Time is in seconds.""")
                private int powerFreeze = 0;
                @Comment("""
                        Power stealing. 0 to disable, 1 to give the killing player all of the target player's lost power,
                        0.5 to give the killing player half of what was lost, etc.
                        Negative values will give the incredibly wild option of taking power from the killer too.""")
                private double vampirism = 0;
                @Comment("""
                        If true, the power loss reduction upgrade also reduces how much power a killer steals via vampirism.
                        If false, vampirism is based on the full power loss, ignoring the reduction.""")
                private boolean powerLossReductionAffectsVampirism = false;

                public boolean isRaidability() {
                    return raidability;
                }

                public boolean isRaidabilityOnEqualLandAndPower() {
                    return raidabilityOnEqualLandAndPower;
                }

                public int getPowerFreeze() {
                    return powerFreeze;
                }

                public boolean canLeaveWithNegativePower() {
                    return canLeaveWithNegativePower;
                }

                public boolean isWarZonePowerLoss() {
                    return warZonePowerLoss;
                }

                public boolean isWildernessPowerLoss() {
                    return wildernessPowerLoss;
                }

                public double getPlayerMin() {
                    return playerMin;
                }

                public double getPlayerMax() {
                    return playerMax;
                }

                public double getPlayerStarting() {
                    return playerStarting;
                }

                public double getPowerPerMinute() {
                    return powerPerMinute;
                }

                public double getLossPerDeath() {
                    return lossPerDeath;
                }

                public boolean isRegenOffline() {
                    return regenOffline;
                }

                public double getOfflineLossPerDay() {
                    return offlineLossPerDay;
                }

                public double getOfflineLossLimit() {
                    return offlineLossLimit;
                }

                public double getFactionMax() {
                    return factionMax;
                }

                public boolean isRespawnHomeFromNoPowerLossWorlds() {
                    return respawnHomeFromNoPowerLossWorlds;
                }

                public Set<String> getWorldsNoPowerLoss() {
                    return worldsNoPowerLoss == null ? Collections.emptySet() : Collections.unmodifiableSet(worldsNoPowerLoss);
                }

                public boolean isPeacefulMembersDisablePowerLoss() {
                    return peacefulMembersDisablePowerLoss;
                }

                public double getVampirism() {
                    return vampirism;
                }

                public boolean isPowerLossReductionAffectsVampirism() {
                    return powerLossReductionAffectsVampirism;
                }
            }

            @Comment("\nSets the mode of land/raid control")
            private String system = "power";

            @Comment("Controls the DTR system of land/raid control\n" +
                    "Set the 'system' value to 'dtr' to use this system")
            private DTR dtr = new DTR();

            @Comment("Controls the power system of land/raid control\n" +
                    "Set the 'system' value to 'power' to use this system")
            private Power power = new Power();
            @Comment("Announce in chat if a faction becomes raidable?")
            private boolean announceRaidable = false;
            @Comment("Announce in chat if a faction becomes no longer raidable?")
            private boolean announceNotRaidable = false;
            @Comment("If either announce on raidable or not raidable is true, only send to the faction and its enemies.\n" +
                    "If false, sends to all players.")
            private boolean announceToEnemyOnly = false;

            public String getSystem() {
                return system;
            }

            public DTR dtr() {
                return this.dtr;
            }

            public Power power() {
                return power;
            }

            public boolean isAnnounceRaidable() {
                return announceRaidable;
            }

            public boolean isAnnounceNotRaidable() {
                return announceNotRaidable;
            }

            public boolean isAnnounceToEnemyOnly() {
                return announceToEnemyOnly;
            }
        }

        public static class Prefix {
            private String admin = "***";
            private String coleader = "**";
            private String mod = "*";
            private String normal = "+";
            private String recruit = "-";

            public String getAdmin() {
                return admin;
            }

            public String getColeader() {
                return coleader;
            }

            public String getMod() {
                return mod;
            }

            public String getNormal() {
                return normal;
            }

            public String getRecruit() {
                return recruit;
            }
        }

        public static class Chat {
            public static class InternalChat {
                @Comment("Chatting with faction members")
                private boolean factionMemberChatEnabled = true;
                @Comment("Chatting with all members at or above a role")
                private String factionMemberChatFormat = "[<role>+] <sender:relation_color><sender:role_prefix><sender:faction:name></sender:relation_color> <<sender:name>>: <message>";
                @Comment("Chatting with all faction members")
                private String factionMemberAllChatFormat = "[faction-only] <sender:relation_color><sender:role_prefix><sender:faction:name></sender:relation_color> <<sender:name>>: <message>";

                @Comment("Chatting with faction members")
                private boolean relationChatEnabled = true;
                private String relationChatFormat = "[<relation>-only] <sender:relation_color><sender:role_prefix><sender:faction:name></sender:relation_color> <<sender:name>>: <message>";

                @Comment("Prefix to add to chat only seen because the staff member is spying on all chat")
                private String spyingPrefix = "[MCspy] ";

                @Comment("Add items here (comma-separated) for commands to listen to that will auto-return the user to public chat")
                private List<String> triggerPublicChatOnCommand = new ArrayList<>();

                @Comment("If true, internal chat will be logged to the server console like normal chats.")
                private boolean logInternalChat = true;

                public boolean isFactionMemberChatEnabled() {
                    return factionMemberChatEnabled;
                }

                public String getFactionMemberChatFormat() {
                    return factionMemberChatFormat;
                }

                public String getFactionMemberAllChatFormat() {
                    return factionMemberAllChatFormat;
                }

                public boolean isRelationChatEnabled() {
                    return relationChatEnabled;
                }

                public String getRelationChatFormat() {
                    return relationChatFormat;
                }

                public String getSpyingPrefix() {
                    return spyingPrefix;
                }

                public boolean isLogInternalChat() {
                    return logInternalChat;
                }

                @WipeOnReload
                private transient List<String> triggerPublicChatLowerCased;

                public List<String> getTriggerPublicChatOnCommand() {
                    if (triggerPublicChatLowerCased == null) {
                        triggerPublicChatLowerCased = new ArrayList<>();
                        if (triggerPublicChatOnCommand != null) {
                            triggerPublicChatOnCommand.forEach(c -> triggerPublicChatLowerCased.add(c.toLowerCase(Locale.ROOT)));
                        }
                    }
                    return triggerPublicChatLowerCased;
                }

                public boolean isTriggerPublicChat(String command) {
                    return getTriggerPublicChatOnCommand().contains(command.toLowerCase(Locale.ROOT));
                }
            }

            public static class Paper {
                @Comment("If true, enables this plugin setting public chat formatting as specified in this section.\n" +
                        "If false, this plugin does not touch public chat.")
                private boolean enabled = true;

                @Comment("""
                        MiniMessage representation of chat format.
                        
                        <message> is the player-sent message content
                        <sender> is the player""")
                private String formatHasFaction = "<sender:relation_color><sender:role_prefix><sender:faction:name></sender:relation_color> <<sender:name>> <message>";
                private String formatNoFaction = "<<sender:name>> <message>";

                public boolean isEnabled() {
                    return enabled;
                }

                public String getFormatHasFaction() {
                    return formatHasFaction;
                }

                public String getFormatNoFaction() {
                    return formatNoFaction;
                }
            }

            public static class Spigot {
                @Comment("If true, disables adding of faction tag so another plugin can manage this")
                private boolean tagHandledByAnotherPlugin = false;
                private boolean tagRelationColored = true;
                private String tagReplaceString = "[FACTION]";
                private String tagInsertAfterString = "";
                private String tagInsertBeforeString = "";
                private int tagInsertIndex = 0;
                private boolean tagPadBefore = false;
                private boolean tagPadAfter = true;
                private String tagFormat = "%s§f";
                private String tagNoFaction = "§6[§ano-faction§6]§r";
                private boolean alwaysShowChatTag = true;

                public boolean isTagHandledByAnotherPlugin() {
                    return tagHandledByAnotherPlugin;
                }

                public boolean isTagRelationColored() {
                    return tagRelationColored;
                }

                public String getTagReplaceString() {
                    return tagReplaceString;
                }

                public String getTagInsertAfterString() {
                    return tagInsertAfterString;
                }

                public String getTagInsertBeforeString() {
                    return tagInsertBeforeString;
                }

                public int getTagInsertIndex() {
                    return tagInsertIndex;
                }

                public boolean isTagPadBefore() {
                    return tagPadBefore;
                }

                public boolean isTagPadAfter() {
                    return tagPadAfter;
                }

                public String getTagFormat() {
                    return tagFormat;
                }

                public String getTagNoFaction() {
                    return tagNoFaction;
                }

                public boolean isAlwaysShowChatTag() {
                    return alwaysShowChatTag;
                }
            }

            @Comment("Allow for players to chat only within their faction, with allies, etc.")
            private InternalChat internalChat = new InternalChat();
            @Comment("Modern chat handling on Paper servers")
            private Paper paper = new Paper();
            @Comment("Legacy chat handling on Spigot servers")
            private Spigot spigot = new Spigot();

            private boolean broadcastDescriptionChanges = false;
            private boolean broadcastTagChanges = false;

            public InternalChat internalChat() {
                return internalChat;
            }

            public Paper paper() {
                return paper;
            }

            public Spigot spigot() {
                return spigot;
            }

            public boolean isBroadcastDescriptionChanges() {
                return broadcastDescriptionChanges;
            }

            public boolean isBroadcastTagChanges() {
                return broadcastTagChanges;
            }
        }

        public static class Homes {
            private boolean enabled = true;
            private boolean mustBeInClaimedTerritory = true;
            private boolean teleportToOnDeath = true;
            @Comment("""
                    Seconds of invulnerability granted after respawning at the faction home following a death.
                    Makes spawn-camping a bit harder.
                    Set to 0 to disable.""")
            private int respawnInvulnerabilitySeconds = 0;
            private boolean teleportCommandEnabled = true;
            private boolean teleportCommandEssentialsIntegration = false;
            private boolean teleportCommandSmokeEffectEnabled = true;
            private float teleportCommandSmokeEffectThickness = 3f;
            private boolean teleportAllowedFromEnemyTerritory = true;
            private boolean teleportAllowedFromDifferentWorld = true;
            private double teleportAllowedEnemyDistance = 32.0;
            private boolean teleportIgnoreEnemiesIfInOwnTerritory = true;
            private boolean requiredToHaveHomeBeforeSettingWarps = false;

            public boolean isEnabled() {
                return enabled;
            }

            public boolean isMustBeInClaimedTerritory() {
                return mustBeInClaimedTerritory;
            }

            public boolean isTeleportToOnDeath() {
                return teleportToOnDeath;
            }

            public int getRespawnInvulnerabilitySeconds() {
                return respawnInvulnerabilitySeconds;
            }

            public boolean isTeleportCommandEnabled() {
                return teleportCommandEnabled;
            }

            public boolean isTeleportCommandEssentialsIntegration() {
                return teleportCommandEssentialsIntegration;
            }

            public boolean isTeleportCommandSmokeEffectEnabled() {
                return teleportCommandSmokeEffectEnabled;
            }

            public float getTeleportCommandSmokeEffectThickness() {
                return teleportCommandSmokeEffectThickness;
            }

            public boolean isTeleportAllowedFromEnemyTerritory() {
                return teleportAllowedFromEnemyTerritory;
            }

            public boolean isTeleportAllowedFromDifferentWorld() {
                return teleportAllowedFromDifferentWorld;
            }

            public double getTeleportAllowedEnemyDistance() {
                return teleportAllowedEnemyDistance;
            }

            public boolean isTeleportIgnoreEnemiesIfInOwnTerritory() {
                return teleportIgnoreEnemiesIfInOwnTerritory;
            }

            public boolean isRequiredToHaveHomeBeforeSettingWarps() {
                return requiredToHaveHomeBeforeSettingWarps;
            }
        }

        public static class MaxRelations {
            private boolean enabled = false;
            private int ally = 10;
            private int truce = 10;
            private int neutral = -1;
            private int enemy = 10;

            public boolean isEnabled() {
                return enabled;
            }

            public int getAlly() {
                return ally;
            }

            public int getTruce() {
                return truce;
            }

            public int getNeutral() {
                return neutral;
            }

            public int getEnemy() {
                return enemy;
            }
        }

        public static class PVP {
            private boolean disablePVPBetweenNeutralFactions = false;
            private boolean disablePVPForFactionlessPlayers = false;
            private boolean enablePVPAgainstFactionlessInAttackersLand = false;
            private boolean disablePeacefulPVPInWarzone = true;
            @Comment("If true, the \"damage attempted\" warning normally sent to a defender is suppressed when the attacker is vanished")
            private boolean disableNotificationWhenAttackerVanished = true;
            private int noPVPDamageToOthersForXSecondsAfterLogin = 3;
            private Set<String> worldsIgnorePvP = new HashSet<>() {
                {
                    this.add("exampleWorldName");
                }
            };

            public boolean isDisablePVPBetweenNeutralFactions() {
                return disablePVPBetweenNeutralFactions;
            }

            public boolean isDisablePVPForFactionlessPlayers() {
                return disablePVPForFactionlessPlayers;
            }

            public boolean isDisablePeacefulPVPInWarzone() {
                return disablePeacefulPVPInWarzone;
            }

            public boolean isDisableNotificationWhenAttackerVanished() {
                return disableNotificationWhenAttackerVanished;
            }

            public boolean isEnablePVPAgainstFactionlessInAttackersLand() {
                return enablePVPAgainstFactionlessInAttackersLand;
            }

            public int getNoPVPDamageToOthersForXSecondsAfterLogin() {
                return noPVPDamageToOthersForXSecondsAfterLogin;
            }

            public Set<String> getWorldsIgnorePvP() {
                return worldsIgnorePvP == null ? Collections.emptySet() : Collections.unmodifiableSet(worldsIgnorePvP);
            }
        }

        public static class SpecialCase {
            private boolean peacefulTerritoryDisablePVP = true;
            private boolean peacefulTerritoryDisableMonsters = false;
            private boolean peacefulTerritoryDisableBoom = false;
            private boolean permanentFactionsDisableLeaderPromotion = false;
            @Comment("Material names of things whose placement is ignored in faction territory")
            private Set<String> ignoreBuildMaterials = new HashSet<>() {
                {
                    this.add("exampleMaterial");
                }
            };
            @WipeOnReload
            private transient Set<Material> ignoreBuildMaterialsMat;

            public Set<Material> getIgnoreBuildMaterials() {
                if (ignoreBuildMaterialsMat == null) {
                    ignoreBuildMaterialsMat = MiscUtil.typeSetFromStringSet(ignoreBuildMaterials, MiscUtil.MATERIAL_FUNCTION);
                }
                return ignoreBuildMaterialsMat;
            }

            public boolean isPeacefulTerritoryDisablePVP() {
                return peacefulTerritoryDisablePVP;
            }

            public boolean isPeacefulTerritoryDisableMonsters() {
                return peacefulTerritoryDisableMonsters;
            }

            public boolean isPeacefulTerritoryDisableBoom() {
                return peacefulTerritoryDisableBoom;
            }

            public boolean isPermanentFactionsDisableLeaderPromotion() {
                return permanentFactionsDisableLeaderPromotion;
            }
        }

        public static class Portals {
            @Comment("If true, portals will be limited to the minimum relation below")
            private boolean limit = false;
            @Comment("""
                    What should the minimum relation be to create a portal in territory?
                    Goes in the order of: ENEMY, NEUTRAL, ALLY, MEMBER.
                    Minimum relation allows that and all listed to the right to create portals.
                    Example: put ALLY to allow ALLY and MEMBER to be able to create portals.
                    If typed incorrectly, defaults to NEUTRAL.""")
            private String minimumRelation = "MEMBER";
            @WipeOnReload
            private transient Relation minimumRelationRel = null;

            public boolean isLimit() {
                return limit;
            }

            public Relation getMinimumRelation() {
                if (minimumRelationRel == null) {
                    minimumRelationRel = Relation.fromString(minimumRelation);
                }
                return minimumRelationRel;
            }
        }

        public static class Claims {
            private boolean mustBeConnected = false;
            private boolean canBeUnconnectedIfOwnedByOtherFaction = true;
            private int requireMinFactionMembers = 1;
            private int landsMax = 0;
            private int fillUnClaimMaxClaims = 25;
            private int fillUnClaimMaxDistance = 5;
            private int fillClaimMaxClaims = 25;
            private int fillClaimMaxDistance = 5;
            @Comment("If someone is doing a radius claim and the process fails to claim land this many times in a row, it will exit")
            private int radiusClaimFailureLimit = 9;
            private Set<String> worldsNoClaiming = new HashSet<>() {
                {
                    this.add("exampleWorldName");
                }
            };
            @Comment("""
                    Buffer Zone is an chunk area required between claims of different Factions.
                    This is default to 0 and has always been that way. Meaning Factions can have
                      claims that border each other.
                    If this is set to 3, then Factions need to have 3 chunks between their claim
                      and another Faction's claim.
                    It's recommended to keep this pretty low as the radius check could be a
                      heavy operation if set to a large number.
                    If this is set to 0, we won't even bother checking which is how Factions has
                      always been.""")
            private int bufferZone = 0;
            @Comment("Should we allow Factions to over claim if they are raidable?\n" +
                    "This has always been true, allowing factions to over claim others.")
            private boolean allowOverClaim = true;
            @Comment("If true (and allowOverClaim is true, claiming over another faction's land will ignore buffer zone settings.")
            private boolean allowOverClaimIgnoringBuffer = false;
            @Comment("""
                    The maximum number of chunks allowed in a single contiguous claim for a normal faction.
                    
                    Set to 0 to disable this check.""")
            private int contiguousTotalChunks = 0;
            @Comment("""
                    The maximum width, in chunks, allowed across a single contiguous claim for a normal faction.
                    
                    Set to 0 to disable this check.""")
            private int contiguousDistance = 0;

            public boolean isAllowOverClaim() {
                return allowOverClaim;
            }

            public boolean isAllowOverClaimAndIgnoringBuffer() {
                return allowOverClaim && allowOverClaimIgnoringBuffer;
            }

            public int getBufferZone() {
                return bufferZone;
            }

            public int getContiguousTotalChunks() {
                return contiguousTotalChunks;
            }

            public int getContiguousDistance() {
                return contiguousDistance;
            }

            public boolean isMustBeConnected() {
                return mustBeConnected;
            }

            public boolean isCanBeUnconnectedIfOwnedByOtherFaction() {
                return canBeUnconnectedIfOwnedByOtherFaction;
            }

            public int getRequireMinFactionMembers() {
                return requireMinFactionMembers;
            }

            public int getLandsMax() {
                return landsMax;
            }

            public int getFillUnClaimMaxClaims() {
                return fillUnClaimMaxClaims;
            }

            public int getFillUnClaimMaxDistance() {
                return fillUnClaimMaxDistance;
            }

            public int getFillClaimMaxClaims() {
                return fillClaimMaxClaims;
            }

            public int getFillClaimMaxDistance() {
                return fillClaimMaxDistance;
            }

            public int getRadiusClaimFailureLimit() {
                return radiusClaimFailureLimit;
            }

            public Set<String> getWorldsNoClaiming() {
                return worldsNoClaiming == null ? Collections.emptySet() : Collections.unmodifiableSet(worldsNoClaiming);
            }
        }

        public static class Protection {
            public static class TerritoryTeleport {
                private boolean enable = false;

                @Comment("Time, in seconds, since last on the server to trigger this feature.")
                private long timeSinceLastSignedIn = 300;
                @Comment("""
                        Destination options. Order them, separated by commas, for priority.
                        For example, if a faction home does not exist then the next option is chosen.
                        Absolute fallback is the spawn of the first world loaded
                        Options:
                          home: Faction home
                          bed: Bed""")
                private String destination = "home, bed, spawn";
                @Comment("The world in which the spawn exists")
                private String destinationSpawnWorld = "world";

                @Comment("Options: MEMBER, ALLY, TRUCE, NEUTRAL, ENEMY\n" +
                        "Incorrectly spelled entries default to NEUTRAL")
                private Set<String> relationsToTeleportOut = new HashSet<>() {
                    {
                        this.add("ENEMY");
                        this.add("NEUTRAL");
                        this.add("TRUCE");
                    }
                };

                @Comment("Should wilderness count if NEUTRAL is listed as a relation?")
                private boolean includeWildernessInNeutral = false;

                @Comment("Should safezone count if NEUTRAL is listed as a relation?")
                private boolean includeSafezoneInNeutral = false;

                @Comment("Should warzone count if NEUTRAL is listed as a relation?")
                private boolean includeWarzoneInNeutral = false;

                @WipeOnReload
                private transient Set<Relation> relations = null;

                public boolean isEnabled() {
                    return enable;
                }

                public long getTimeSinceLastSignedIn() {
                    return timeSinceLastSignedIn;
                }

                public String getDestination() {
                    return destination;
                }

                public String getDestinationSpawnWorld() {
                    return destinationSpawnWorld;
                }

                @SuppressWarnings("unused")
                public Set<String> getRelationsToTeleportOut() {
                    return relationsToTeleportOut;
                }

                public boolean isRelationToTeleportOut(Relation relation, Faction faction) {
                    if (!faction.isNormal()) {
                        if ((relation != Relation.NEUTRAL) ||
                                (faction.isWilderness() && !includeWildernessInNeutral) ||
                                (faction.isSafeZone() && !includeSafezoneInNeutral) ||
                                (faction.isWarZone() && !includeWarzoneInNeutral)) {
                            return false;
                        }
                    }
                    if (relations == null) {
                        relations = new HashSet<>();
                        for (String rel : relationsToTeleportOut) {
                            relations.add(Relation.fromString(rel));
                        }
                    }
                    return relations.contains(relation);
                }

                @Deprecated(forRemoval = true, since = "4.0.0")
                @ApiStatus.ScheduledForRemoval(inVersion = "5.0.0")
                public boolean isRelationToTeleportOut(Relation relation) {
                    if (relations == null) {
                        relations = new HashSet<>();
                        for (String rel : relationsToTeleportOut) {
                            relations.add(Relation.fromString(rel));
                        }
                    }
                    return relations.contains(relation);
                }
            }

            @Comment("Teleport joining players (or arriving from a plugin-disabled world) out of\n" +
                    "territories (such as enemy territory) back to a designated location.")
            private TerritoryTeleport territoryTeleport = new TerritoryTeleport();

            @Comment("Commands which will be prevented if the player is a member of a permanent faction")
            private Set<String> permanentFactionMemberDenyCommands = new HashSet<>() {
                {
                    this.add("exampleCommand");
                }
            };

            @Comment("Commands which will be prevented when in claimed territory of a neutral faction")
            private Set<String> territoryNeutralDenyCommands = new HashSet<>() {
                {
                    this.add("exampleCommand");
                }
            };
            @Comment("Commands which will be prevented when in claimed territory of an enemy faction")
            private Set<String> territoryEnemyDenyCommands = new HashSet<>() {
                {
                    this.add("home");
                    this.add("sethome");
                    this.add("spawn");
                    this.add("tpahere");
                    this.add("tpaccept");
                    this.add("tpa");
                }
            };
            @Comment("Commands which will be prevented when in claimed territory of an ally faction")
            private Set<String> territoryAllyDenyCommands = new HashSet<>() {
                {
                    this.add("exampleCommand");
                }
            };
            @Comment("Commands which will be prevented when in claimed territory of a truced faction")
            private Set<String> territoryTruceDenyCommands = new HashSet<>() {
                {
                    this.add("exampleCommand");
                }
            };
            @Comment("Commands which will be prevented when in warzone")
            private Set<String> warzoneDenyCommands = new HashSet<>() {
                {
                    this.add("exampleCommand");
                }
            };
            @Comment("Commands which will be prevented when in wilderness")
            private Set<String> wildernessDenyCommands = new HashSet<>() {
                {
                    this.add("exampleCommand");
                }
            };

            @Comment("Enables the 'grace' system, preventing explosions for a period of time, across the server, as defined by the admin setting it.")
            private boolean graceSystem = true;

            private boolean territoryBlockCreepers = false;
            private boolean territoryBlockCreepersWhenOffline = false;
            private boolean territoryBlockFireballs = false;
            private boolean territoryBlockFireballsWhenOffline = false;
            private boolean territoryBlockTNT = false;
            private boolean territoryBlockTNTWhenOffline = false;
            private boolean territoryBlockOtherExplosions = false;
            private boolean territoryBlockOtherExplosionsWhenOffline = false;
            private boolean territoryDenyEndermanBlocks = true;
            private boolean territoryDenyEndermanBlocksWhenOffline = true;
            private boolean territoryBlockEntityDamageMatchingPerms = false;
            private boolean territoryBlockWindCharge = false;
            private boolean territoryBlockWindChargeWhenOffline = false;
            @Comment("Blocks wind charge use to activate doors/levers/buttons etc. if lacking permission")
            private boolean territoryBlockWindChargeInteractionMatchingPerms = false;
            @Comment("Blocks projectiles, such as arrows, shot by players from activating buttons and pressure plates if lacking permission")
            private boolean territoryBlockProjectileInteractionMatchingPerms = true;
            @Comment("If true, lecterns can be interacted with, but taking the book will still be protected by CONTAINER perm")
            private boolean territoryAllowLecternReading = false;
            private boolean territoryDenyIceFormation = false;

            private boolean safeZoneDenyBuild = true;
            private boolean safeZoneDenyUsage = true;
            private boolean safeZoneBlockTNT = true;
            private boolean safeZoneBlockOtherExplosions = true;
            private boolean safeZonePreventAllDamageToPlayers = false;
            private boolean safeZonePreventLiquidFlowIn = true;
            private boolean safeZoneDenyEndermanBlocks = true;
            private boolean safeZoneBlockWindCharge = true;
            private boolean safeZoneBlockAllEntityDamage = false;

            private boolean peacefulBlockAllEntityDamage = false;

            private boolean warZoneDenyBuild = true;
            private boolean warZoneDenyUsage = true;
            private boolean warZoneBlockCreepers = true;
            private boolean warZoneBlockFireballs = true;
            private boolean warZoneBlockTNT = true;
            private boolean warZoneBlockOtherExplosions = true;
            private boolean warZoneFriendlyFire = false;
            private boolean warZonePreventLiquidFlowIn = true;
            private boolean warZoneDenyEndermanBlocks = true;
            private boolean warZoneBlockWindCharge = true;

            private boolean wildernessDenyBuild = false;
            private boolean wildernessDenyUsage = false;
            private boolean wildernessBlockCreepers = false;
            private boolean wildernessBlockFireballs = false;
            private boolean wildernessBlockTNT = false;
            private boolean wildernessBlockOtherExplosions = false;
            private boolean wildernessDenyEndermanBlocks = false;
            private boolean wildernessBlockWindCharge = false;

            private boolean pistonProtectionThroughDenyBuild = true;

            @Comment("If true, harmful splash and lingering potions from an unknown source, such as a dispenser,\n" +
                    "do not affect players in land where PVP is disabled, such as safe zones.")
            private boolean noPVPLandBlockUnknownPotions = true;

            private Set<String> territoryDenyUsageMaterials = new HashSet<>();
            private Set<String> territoryDenyUsageMaterialsWhenOffline = new HashSet<>();
            @WipeOnReload
            private transient Set<Material> territoryDenyUsageMaterialsMat;
            @WipeOnReload
            private transient Set<Material> territoryDenyUsageMaterialsWhenOfflineMat;

            @Comment("Exceptions to consideration for container perms.\n" +
                    "For example, putting \"TRAPPED_CHEST\" into here would allow anyone to open trapped chests anywhere.")
            private Set<String> containerExceptions = new HashSet<>();
            @WipeOnReload
            private transient Set<Material> containerExceptionsMat;

            @Comment("Exceptions to consideration for breaking perms. Can always be broken.")
            private Set<String> breakExceptions = new HashSet<>();
            @WipeOnReload
            private transient Set<Material> breakExceptionsMat;

            @Comment("Exceptions for protections of interacting with entities, such as mounting horses")
            private Set<String> entityInteractExceptions = new HashSet<>();

            @Comment("Mainly for other plugins/mods that use a fake player to take actions, which shouldn't be subject to our protections.")
            private Set<String> playersWhoBypassAllProtection = new HashSet<>() {
                {
                    this.add("example-player-name");
                }
            };
            private Set<String> worldsNoWildernessProtection = new HashSet<>() {
                {
                    this.add("exampleWorld");
                }
            };

            @Comment("Add material names here that you wish to see treated as containers for interaction.")
            private Set<String> customContainers = new HashSet<>();
            @WipeOnReload
            private transient Set<Material> customContainersMat;

            private Protection() {
                protectUsage("FIRE_CHARGE");
                protectUsage("FLINT_AND_STEEL");
                protectUsage("BUCKET");
                protectUsage("WATER_BUCKET");
                protectUsage("LAVA_BUCKET");
                protectUsage("PUFFERFISH_BUCKET");
                protectUsage("SALMON_BUCKET");
                protectUsage("COD_BUCKET");
                protectUsage("TROPICAL_FISH_BUCKET");
                protectUsage("AXOLOTL_BUCKET");
                protectUsage("TADPOLE_BUCKET");
            }

            private void protectUsage(String material) {
                territoryDenyUsageMaterials.add(material);
                territoryDenyUsageMaterialsWhenOffline.add(material);
            }

            public TerritoryTeleport territoryTeleport() {
                return territoryTeleport;
            }

            public boolean isGraceSystem() {
                return graceSystem;
            }

            public Set<String> getPermanentFactionMemberDenyCommands() {
                return permanentFactionMemberDenyCommands == null ? Collections.emptySet() : Collections.unmodifiableSet(permanentFactionMemberDenyCommands);
            }

            public Set<String> getTerritoryNeutralDenyCommands() {
                return territoryNeutralDenyCommands == null ? Collections.emptySet() : Collections.unmodifiableSet(territoryNeutralDenyCommands);
            }

            public Set<String> getTerritoryEnemyDenyCommands() {
                return territoryEnemyDenyCommands == null ? Collections.emptySet() : Collections.unmodifiableSet(territoryEnemyDenyCommands);
            }

            public Set<String> getTerritoryAllyDenyCommands() {
                return territoryAllyDenyCommands == null ? Collections.emptySet() : Collections.unmodifiableSet(territoryAllyDenyCommands);
            }

            public Set<String> getTerritoryTruceDenyCommands() {
                return territoryTruceDenyCommands == null ? Collections.emptySet() : Collections.unmodifiableSet(territoryTruceDenyCommands);
            }

            public Set<String> getWarzoneDenyCommands() {
                return warzoneDenyCommands == null ? Collections.emptySet() : Collections.unmodifiableSet(warzoneDenyCommands);
            }

            public Set<String> getWildernessDenyCommands() {
                return wildernessDenyCommands == null ? Collections.emptySet() : Collections.unmodifiableSet(wildernessDenyCommands);
            }

            public boolean isTerritoryBlockCreepers() {
                return territoryBlockCreepers;
            }

            public boolean isTerritoryBlockCreepersWhenOffline() {
                return territoryBlockCreepersWhenOffline;
            }

            public boolean isTerritoryBlockFireballs() {
                return territoryBlockFireballs;
            }

            public boolean isTerritoryBlockFireballsWhenOffline() {
                return territoryBlockFireballsWhenOffline;
            }

            public boolean isTerritoryBlockTNT() {
                return territoryBlockTNT;
            }

            public boolean isTerritoryBlockTNTWhenOffline() {
                return territoryBlockTNTWhenOffline;
            }

            public boolean isTerritoryDenyEndermanBlocks() {
                return territoryDenyEndermanBlocks;
            }

            public boolean isTerritoryDenyEndermanBlocksWhenOffline() {
                return territoryDenyEndermanBlocksWhenOffline;
            }

            public boolean isTerritoryBlockEntityDamageMatchingPerms() {
                return territoryBlockEntityDamageMatchingPerms;
            }

            public boolean isTerritoryBlockWindChargeInteractionMatchingPerms() {
                return territoryBlockWindChargeInteractionMatchingPerms;
            }

            public boolean isTerritoryBlockProjectileInteractionMatchingPerms() {
                return territoryBlockProjectileInteractionMatchingPerms;
            }

            public boolean isTerritoryAllowLecternReading() {
                return territoryAllowLecternReading;
            }

            public boolean isTerritoryDenyIceFormation() {
                return territoryDenyIceFormation;
            }

            public boolean isSafeZoneDenyBuild() {
                return safeZoneDenyBuild;
            }

            public boolean isSafeZoneDenyUsage() {
                return safeZoneDenyUsage;
            }

            public boolean isSafeZoneBlockTNT() {
                return safeZoneBlockTNT;
            }

            public boolean isSafeZonePreventAllDamageToPlayers() {
                return safeZonePreventAllDamageToPlayers;
            }

            public boolean isSafeZonePreventLiquidFlowIn() {
                return safeZonePreventLiquidFlowIn;
            }

            public boolean isSafeZoneDenyEndermanBlocks() {
                return safeZoneDenyEndermanBlocks;
            }

            public boolean isSafeZoneBlockAllEntityDamage() {
                return safeZoneBlockAllEntityDamage;
            }

            public boolean isPeacefulBlockAllEntityDamage() {
                return peacefulBlockAllEntityDamage;
            }

            public boolean isWarZoneDenyBuild() {
                return warZoneDenyBuild;
            }

            public boolean isWarZoneDenyUsage() {
                return warZoneDenyUsage;
            }

            public boolean isWarZoneBlockCreepers() {
                return warZoneBlockCreepers;
            }

            public boolean isWarZoneBlockFireballs() {
                return warZoneBlockFireballs;
            }

            public boolean isWarZoneBlockTNT() {
                return warZoneBlockTNT;
            }

            public boolean isWarZoneFriendlyFire() {
                return warZoneFriendlyFire;
            }

            public boolean isWarZonePreventLiquidFlowIn() {
                return warZonePreventLiquidFlowIn;
            }

            public boolean isWarZoneDenyEndermanBlocks() {
                return warZoneDenyEndermanBlocks;
            }

            public boolean isWildernessDenyBuild() {
                return wildernessDenyBuild;
            }

            public boolean isWildernessDenyUsage() {
                return wildernessDenyUsage;
            }

            public boolean isWildernessBlockCreepers() {
                return wildernessBlockCreepers;
            }

            public boolean isWildernessBlockFireballs() {
                return wildernessBlockFireballs;
            }

            public boolean isWildernessBlockTNT() {
                return wildernessBlockTNT;
            }

            public boolean isWildernessDenyEndermanBlocks() {
                return wildernessDenyEndermanBlocks;
            }

            public boolean isNoPVPLandBlockUnknownPotions() {
                return noPVPLandBlockUnknownPotions;
            }

            public boolean isPistonProtectionThroughDenyBuild() {
                return pistonProtectionThroughDenyBuild;
            }

            public boolean isTerritoryBlockOtherExplosions() {
                return territoryBlockOtherExplosions;
            }

            public boolean isTerritoryBlockOtherExplosionsWhenOffline() {
                return territoryBlockOtherExplosionsWhenOffline;
            }

            public boolean isSafeZoneBlockOtherExplosions() {
                return safeZoneBlockOtherExplosions;
            }

            public boolean isWarZoneBlockOtherExplosions() {
                return warZoneBlockOtherExplosions;
            }

            public boolean isWildernessBlockOtherExplosions() {
                return wildernessBlockOtherExplosions;
            }

            public boolean isTerritoryBlockWindCharge() {
                return territoryBlockWindCharge;
            }

            public boolean isTerritoryBlockWindChargeWhenOffline() {
                return territoryBlockWindChargeWhenOffline;
            }

            public boolean isSafeZoneBlockWindCharge() {
                return safeZoneBlockWindCharge;
            }

            public boolean isWarZoneBlockWindCharge() {
                return warZoneBlockWindCharge;
            }

            public boolean isWildernessBlockWindCharge() {
                return wildernessBlockWindCharge;
            }

            public Set<Material> getTerritoryDenyUsageMaterials() {
                if (territoryDenyUsageMaterialsMat == null) {
                    territoryDenyUsageMaterialsMat = MiscUtil.typeSetFromStringSet(territoryDenyUsageMaterials, MiscUtil.MATERIAL_FUNCTION);
                }
                return territoryDenyUsageMaterialsMat;
            }

            public Set<Material> getTerritoryDenyUsageMaterialsWhenOffline() {
                if (territoryDenyUsageMaterialsWhenOfflineMat == null) {
                    territoryDenyUsageMaterialsWhenOfflineMat = MiscUtil.typeSetFromStringSet(territoryDenyUsageMaterialsWhenOffline, MiscUtil.MATERIAL_FUNCTION);
                }
                return territoryDenyUsageMaterialsWhenOfflineMat;
            }

            public Set<Material> getContainerExceptions() {
                if (containerExceptionsMat == null) {
                    containerExceptionsMat = MiscUtil.typeSetFromStringSet(containerExceptions, MiscUtil.MATERIAL_FUNCTION);
                }
                return containerExceptionsMat;
            }

            public Set<Material> getBreakExceptions() {
                if (breakExceptionsMat == null) {
                    breakExceptionsMat = MiscUtil.typeSetFromStringSet(breakExceptions, MiscUtil.MATERIAL_FUNCTION);
                }
                return breakExceptionsMat;
            }

            public Set<String> getEntityInteractExceptions() {
                return Collections.unmodifiableSet(entityInteractExceptions);
            }

            public Set<String> getPlayersWhoBypassAllProtection() {
                return playersWhoBypassAllProtection == null ? Collections.emptySet() : Collections.unmodifiableSet(playersWhoBypassAllProtection);
            }

            public Set<String> getWorldsNoWildernessProtection() {
                return worldsNoWildernessProtection == null ? Collections.emptySet() : Collections.unmodifiableSet(worldsNoWildernessProtection);
            }

            public Set<Material> getCustomContainers() {
                if (customContainersMat == null) {
                    customContainersMat = MiscUtil.typeSetFromStringSet(customContainers, MiscUtil.MATERIAL_FUNCTION);
                }
                return customContainersMat;
            }
        }

        public static class Spawning {
            private Set<String> preventSpawningInSafezone = new HashSet<>() {
                {
                    this.add("BREEDING");
                    this.add("BUILD_IRONGOLEM");
                    this.add("BUILD_SNOWMAN");
                    this.add("BUILD_WITHER");
                    this.add("CURED");
                    this.add("DEFAULT");
                    this.add("DISPENSE_EGG");
                    this.add("DROWNED");
                    this.add("EGG");
                    this.add("ENDER_PEARL");
                    this.add("EXPLOSION");
                    this.add("INFECTION");
                    this.add("LIGHTNING");
                    this.add("MOUNT");
                    this.add("NATURAL");
                    this.add("NETHER_PORTAL");
                    this.add("OCELOT_BABY");
                    this.add("PATROL");
                    this.add("RAID");
                    this.add("REINFORCEMENTS");
                    this.add("SILVERFISH_BLOCK");
                    this.add("SLIME_SPLIT");
                    this.add("SPAWNER");
                    this.add("SPAWNER_EGG");
                    this.add("TRAP");
                    this.add("VILLAGE_DEFENSE");
                    this.add("VILLAGE_INVASION");
                }
            };
            @WipeOnReload
            private transient Set<CreatureSpawnEvent.SpawnReason> preventSpawningInSafezoneReason;
            private Set<String> preventSpawningInSafezoneExceptions = new HashSet<>() {
                {
                    this.add("AXOLOTL");
                    this.add("BAT");
                    this.add("CAT");
                    this.add("CHICKEN");
                    this.add("COD");
                    this.add("COW");
                    this.add("DOLPHIN");
                    this.add("DONKEY");
                    this.add("FOX");
                    this.add("HORSE");
                    this.add("IRON_GOLEM");
                    this.add("GLOW_SQUID");
                    this.add("LLAMA");
                    this.add("MULE");
                    this.add("MUSHROOM_COW");
                    this.add("OCELOT");
                    this.add("PANDA");
                    this.add("PARROT");
                    this.add("PIG");
                    this.add("POLAR_BEAR");
                    this.add("PUFFERFISH");
                    this.add("RABBIT");
                    this.add("SALMON");
                    this.add("SHEEP");
                    this.add("STRIDER");
                    this.add("SQUID");
                    this.add("TRADER_LLAMA");
                    this.add("TROPICAL_FISH");
                    this.add("TURTLE");
                    this.add("VILLAGER");
                    this.add("WANDERING_TRADER");
                    this.add("WOLF");
                }
            };
            @WipeOnReload
            private transient Set<EntityType> preventSpawningInSafezoneExceptionsType;
            private Set<String> preventSpawningInWarzone = new HashSet<>();
            @WipeOnReload
            private transient Set<CreatureSpawnEvent.SpawnReason> preventSpawningInWarzoneReason;
            private Set<String> preventSpawningInWarzoneExceptions = new HashSet<>();
            @WipeOnReload
            private transient Set<EntityType> preventSpawningInWarzoneExceptionsType;
            private Set<String> preventSpawningInWilderness = new HashSet<>();
            @WipeOnReload
            private transient Set<CreatureSpawnEvent.SpawnReason> preventSpawningInWildernessReason;
            private Set<String> preventSpawningInWildernessExceptions = new HashSet<>();
            @WipeOnReload
            private transient Set<EntityType> preventSpawningInWildernessExceptionsType;
            private Set<String> preventSpawningInTerritory = new HashSet<>();
            @WipeOnReload
            private transient Set<CreatureSpawnEvent.SpawnReason> preventSpawningInTerritoryReason;
            private Set<String> preventSpawningInTerritoryExceptions = new HashSet<>();
            @WipeOnReload
            private transient Set<EntityType> preventSpawningInTerritoryExceptionsType;
            @Comment("If true, FactionsUUID will automatically add in its new defaults such as\n" +
                    "adding new friendly mobs to the safe zone exception list")
            private boolean updateAutomatically = true;

            @SuppressWarnings("unused")
            public boolean isUpdateAutomatically() {
                return updateAutomatically;
            }

            public Set<CreatureSpawnEvent.SpawnReason> getPreventInSafezone() {
                if (preventSpawningInSafezoneReason == null) {
                    preventSpawningInSafezoneReason = MiscUtil.typeSetFromStringSet(preventSpawningInSafezone, MiscUtil.SPAWN_REASON_FUNCTION);
                }
                return preventSpawningInSafezoneReason;
            }

            public Set<EntityType> getPreventInSafezoneExceptions() {
                if (preventSpawningInSafezoneExceptionsType == null) {
                    preventSpawningInSafezoneExceptionsType = MiscUtil.typeSetFromStringSet(preventSpawningInSafezoneExceptions, MiscUtil.ENTITY_TYPE_FUNCTION);
                }
                return preventSpawningInSafezoneExceptionsType;
            }

            public Set<CreatureSpawnEvent.SpawnReason> getPreventInTerritory() {
                if (preventSpawningInTerritoryReason == null) {
                    preventSpawningInTerritoryReason = MiscUtil.typeSetFromStringSet(preventSpawningInTerritory, MiscUtil.SPAWN_REASON_FUNCTION);
                }
                return preventSpawningInTerritoryReason;
            }

            public Set<EntityType> getPreventInTerritoryExceptions() {
                if (preventSpawningInTerritoryExceptionsType == null) {
                    preventSpawningInTerritoryExceptionsType = MiscUtil.typeSetFromStringSet(preventSpawningInTerritoryExceptions, MiscUtil.ENTITY_TYPE_FUNCTION);
                }
                return preventSpawningInTerritoryExceptionsType;
            }

            public Set<CreatureSpawnEvent.SpawnReason> getPreventInWarzone() {
                if (preventSpawningInWarzoneReason == null) {
                    preventSpawningInWarzoneReason = MiscUtil.typeSetFromStringSet(preventSpawningInWarzone, MiscUtil.SPAWN_REASON_FUNCTION);
                }
                return preventSpawningInWarzoneReason;
            }

            public Set<EntityType> getPreventInWarzoneExceptions() {
                if (preventSpawningInWarzoneExceptionsType == null) {
                    preventSpawningInWarzoneExceptionsType = MiscUtil.typeSetFromStringSet(preventSpawningInWarzoneExceptions, MiscUtil.ENTITY_TYPE_FUNCTION);
                }
                return preventSpawningInWarzoneExceptionsType;
            }

            public Set<CreatureSpawnEvent.SpawnReason> getPreventInWilderness() {
                if (preventSpawningInWildernessReason == null) {
                    preventSpawningInWildernessReason = MiscUtil.typeSetFromStringSet(preventSpawningInWilderness, MiscUtil.SPAWN_REASON_FUNCTION);
                }
                return preventSpawningInWildernessReason;
            }

            public Set<EntityType> getPreventInWildernessExceptions() {
                if (preventSpawningInWildernessExceptionsType == null) {
                    preventSpawningInWildernessExceptionsType = MiscUtil.typeSetFromStringSet(preventSpawningInWildernessExceptions, MiscUtil.ENTITY_TYPE_FUNCTION);
                }
                return preventSpawningInWildernessExceptionsType;
            }
        }

        public static class Other {
            private boolean allowMultipleColeaders = false;

            @Comment("Minimum faction tag length")
            private int tagLengthMin = 3;
            @Comment("Maximum faction tag length")
            private int tagLengthMax = 10;

            @Comment("Maximum member title length")
            private int titleLengthMax = 64;

            private boolean tagForceUpperCase = false;
            private String tagValidCharacters = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
            private transient List<Character> tagValidCharactersList;

            private boolean newFactionsDefaultOpen = false;
            private boolean newFactionsDefaultPeaceful = false;

            @Comment("When faction membership hits this limit, players will no longer be able to join using /f join; default is 0, no limit")
            private int factionMemberLimit = 0;

            @Comment("What faction ID to start new players in when they first join the server; default is 0, \"no faction\"")
            private int newPlayerStartingFactionID = dev.kitteh.factions.Factions.ID_WILDERNESS;

            private double saveToFileEveryXMinutes = 30.0;

            @Comment("If anything greater than 0 (can be decimal values like 0.1), players will automatically leave their faction\n" +
                    "after being inactive for this many days.")
            private double autoLeaveAfterDaysOfInactivity = 0;
            @Comment("If true, autoleave only processes on players if all faction members meet the inactivity criteria.")
            private boolean autoLeaveOnlyEntireFactionInactive = false;
            private double autoLeaveRoutineRunsEveryXMinutes = 5.0;
            private int autoLeaveRoutineMaxMillisecondsPerTick = 5;  // 1 server tick is roughly 50ms, so default max 10% of a tick
            private boolean autoLeaveDeleteFPlayerData = true; // Let them just remove player from Faction.
            private double considerFactionsReallyOfflineAfterXMinutes = 0.0;
            private int actionDeniedPainAmount = 1;

            @Comment("Should we delete player homes that they set via Essentials when they leave a Faction\n" +
                    "if they have homes set in that Faction's territory?")
            private boolean deleteEssentialsHomes = true;

            @Comment("""
                    Default Relation allows you to change the default relation for Factions.
                    Example usage would be so people can't leave then make a new Faction while Raiding
                      in order to be able to execute commands if the default relation is neutral.""")
            private String defaultRelation = "neutral";
            @WipeOnReload
            private transient Relation defaultRelationRelation;

            @Comment("""
                    Default role of a player when joining a faction. Can be customized by faction leader
                    with /f defaultrole
                    Options: coleader, moderator, member, recruit
                    Defaults to member if set incorrectly""")
            private String defaultRole = "member";
            @WipeOnReload
            private transient Role defaultRoleRole;

            @Comment("If true, disables pistons entirely within faction territory.\n" +
                    "Prevents flying piston machines in faction territory.")
            private boolean disablePistonsInTerritory = false;

            @Comment("Any faction names CONTAINING any of these items will be disallowed")
            private List<String> nameBlacklist = new ArrayList<>() {
                {
                    this.add("blockedwordhere");
                    this.add("anotherblockedthinghere");
                }
            };

            @Comment("Default greeting for zones. The <tag> tag auto-updates the faction tag.")
            private String defaultGreeting = "<tag> welcomes you!";

            public String getDefaultGreeting() {
                return defaultGreeting;
            }

            @Deprecated(forRemoval = true, since = "4.7.0")
            public int getMinimumLastSeenTime() {
                return 0;
            }

            public List<String> getNameBlacklist() {
                return nameBlacklist == null ? Collections.emptyList() : Collections.unmodifiableList(this.nameBlacklist);
            }

            @SuppressWarnings("unused")
            public List<Character> getTagValidCharacters() {
                if (tagValidCharactersList == null) {
                    List<Character> list = new ArrayList<>();
                    for (char c : this.tagValidCharacters.toCharArray()) {
                        list.add(c);
                    }
                    this.tagValidCharactersList = Collections.unmodifiableList(list);
                }
                return this.tagValidCharactersList;
            }

            public boolean isValidTagCharacter(char c) {
                return this.tagValidCharacters.indexOf(c) > -1;
            }

            public boolean isDisablePistonsInTerritory() {
                return disablePistonsInTerritory;
            }

            public boolean isDeleteEssentialsHomes() {
                return deleteEssentialsHomes;
            }

            public Relation getDefaultRelation() {
                Relation result = defaultRelationRelation;
                if (result == null) {
                    result = defaultRelation == null ? Relation.NEUTRAL : Relation.fromString(defaultRelation);
                    if (Bukkit.isPrimaryThread()) {
                        defaultRelationRelation = result;
                    }
                }
                return result;
            }

            public Role getDefaultRole() {
                if (defaultRoleRole == null) {
                    if (defaultRole == null || (defaultRoleRole = Role.fromString(defaultRole)) == null) {
                        defaultRoleRole = Role.NORMAL;
                    }
                }
                return defaultRoleRole;
            }

            public boolean isAllowMultipleColeaders() {
                return allowMultipleColeaders;
            }

            public int getTagLengthMin() {
                return tagLengthMin;
            }

            public int getTagLengthMax() {
                return tagLengthMax;
            }

            public int getTitleLengthMax() {
                return Math.max(0, titleLengthMax);
            }

            public boolean isTagForceUpperCase() {
                return tagForceUpperCase;
            }

            public boolean isNewFactionsDefaultOpen() {
                return newFactionsDefaultOpen;
            }

            public boolean isNewFactionsDefaultPeaceful() {
                return newFactionsDefaultPeaceful;
            }

            public int getFactionMemberLimit() {
                return factionMemberLimit;
            }

            public int getNewPlayerStartingFactionID() {
                return newPlayerStartingFactionID;
            }

            public double getSaveToFileEveryXMinutes() {
                return saveToFileEveryXMinutes;
            }

            public double getAutoLeaveAfterDaysOfInactivity() {
                return autoLeaveAfterDaysOfInactivity;
            }

            public boolean isAutoLeaveOnlyEntireFactionInactive() {
                return autoLeaveOnlyEntireFactionInactive;
            }

            public double getAutoLeaveRoutineRunsEveryXMinutes() {
                return autoLeaveRoutineRunsEveryXMinutes;
            }

            public int getAutoLeaveRoutineMaxMillisecondsPerTick() {
                return autoLeaveRoutineMaxMillisecondsPerTick;
            }

            public boolean isAutoLeaveDeleteFPlayerData() {
                return autoLeaveDeleteFPlayerData;
            }

            public double getConsiderFactionsReallyOfflineAfterXMinutes() {
                return considerFactionsReallyOfflineAfterXMinutes;
            }

            public int getActionDeniedPainAmount() {
                return actionDeniedPainAmount;
            }
        }

        public static class EnterTitles {
            private boolean enabled = true;
            private int fadeIn = 10;
            private int stay = 70;
            private int fadeOut = 20;
            private boolean alsoShowChat = false;

            public boolean isEnabled() {
                return enabled;
            }

            public int getFadeIn() {
                return fadeIn;
            }

            public int getStay() {
                return stay;
            }

            public int getFadeOut() {
                return fadeOut;
            }

            public boolean isAlsoShowChat() {
                return alsoShowChat;
            }
        }

        private Chat chat = new Chat();
        private Homes homes = new Homes();
        @Comment("""
                Limits factions to having a max number of each relation.
                Setting to 0 means none allowed. -1 for disabled.
                This will have no effect on default or existing relations, only when relations are changed.
                It is advised that you set the default relation to -1 so they can always go back to that.
                Otherwise Factions could be stuck with not being able to unenemy other Factions.""")
        private MaxRelations maxRelations = new MaxRelations();
        private PVP pvp = new PVP();
        private SpecialCase specialCase = new SpecialCase();
        private Claims claims = new Claims();
        @Comment("Do you want to limit portal creation?")
        private Portals portals = new Portals();
        private Protection protection = new Protection();
        @Comment("Displayed prefixes for different roles within a faction")
        private Prefix prefixes = new Prefix();
        private LandRaidControl landRaidControl = new LandRaidControl();
        @Comment("Remaining settings not categorized")
        private Other other = new Other();
        @Comment("Should we send titles when players enter Factions? Durations are in ticks (20 ticks every second)")
        private EnterTitles enterTitles = new EnterTitles();
        @Comment("""
                Spawn control.
                Exception names are entity type names as seen at the below URL.
                Note that any name with an underscore MUST have quotes around it.
                https://hub.spigotmc.org/javadocs/bukkit/org/bukkit/entity/EntityType.html
                Spawn types are those at the below URL:
                https://hub.spigotmc.org/javadocs/bukkit/org/bukkit/event/entity/CreatureSpawnEvent.SpawnReason.html""")
        private Spawning spawning = new Spawning();

        public EnterTitles enterTitles() {
            return enterTitles;
        }

        public Chat chat() {
            return chat;
        }

        public Homes homes() {
            return homes;
        }

        public MaxRelations maxRelations() {
            return maxRelations;
        }

        public PVP pvp() {
            return pvp;
        }

        public SpecialCase specialCase() {
            return specialCase;
        }

        public Claims claims() {
            return claims;
        }

        public Portals portals() {
            return portals;
        }

        public Protection protection() {
            return protection;
        }

        public Other other() {
            return other;
        }

        public Prefix prefixes() {
            return prefixes;
        }

        public LandRaidControl landRaidControl() {
            return landRaidControl;
        }

        public Spawning spawning() {
            return spawning;
        }
    }

    public static class Logging {
        private boolean factionCreate = true;
        private boolean factionDisband = true;
        private boolean factionJoin = true;
        private boolean factionKick = true;
        private boolean factionLeave = true;
        private boolean landClaims = true;
        private boolean landUnclaims = true;
        private boolean moneyTransactions = true;
        @Comment("Log blocked player commands, specifically")
        private boolean playerCommands = true;

        public boolean isFactionCreate() {
            return factionCreate;
        }

        public boolean isFactionDisband() {
            return factionDisband;
        }

        public boolean isFactionJoin() {
            return factionJoin;
        }

        public boolean isFactionKick() {
            return factionKick;
        }

        public boolean isFactionLeave() {
            return factionLeave;
        }

        public boolean isLandClaims() {
            return landClaims;
        }

        public boolean isLandUnclaims() {
            return landUnclaims;
        }

        public boolean isMoneyTransactions() {
            return moneyTransactions;
        }

        public boolean isPlayerCommands() {
            return playerCommands;
        }
    }

    public static class Exploits {
        private boolean enderPearlClipping = true;
        private boolean interactionSpam = false;
        private boolean tntWaterlog = false;
        @Comment("If true, prevents water flow into claimed territory")
        private boolean liquidFlow = false;

        public boolean isEnderPearlClipping() {
            return enderPearlClipping;
        }

        public boolean isInteractionSpam() {
            return interactionSpam;
        }

        public boolean isTntWaterlog() {
            return tntWaterlog;
        }

        public boolean isLiquidFlow() {
            return liquidFlow;
        }
    }

    public static class Economy {
        @Comment("""
                
                ******************
                
                The value "enabled" must be true for any economy features
                Make sure that you confirm the "defaultWorld" setting is a valid world name
                
                ******************
                """)
        private boolean enabled = false;
        @Comment("Universe accounts are receivers/sources of money in faction transactions. Not commonly used.")
        private String universeAccount = "";
        @Comment("See the universe account comment. If your economy plugin uses a UUID, and you need a specific one for a universe account, add this too")
        private String universeAccountUUID = "";
        @Comment("""
                This setting matters in particular if you have per-world economy.
                This setting is the world to use for:
                 faction banks,
                 the universe account (if used),
                 transferring money to a player who is presently offline,
                 or any other situation where the player's world is unknown.
                
                Note that you should set up your per-world plugin to treat all your Factions worlds as one group/world.""")
        private String defaultWorld = "world";
        private double costClaimWilderness = 0.0;
        private double costClaimFromFactionBonus = 0.0;
        private double overclaimRewardMultiplier = 0.0;
        private double claimAdditionalMultiplier = 0.5;
        private double claimRefundMultiplier = 0.7;
        private double claimUnconnectedFee = 0.0;
        private double costCreate = 0.0;
        private double costSethome = 0.0;
        private double costDelhome = 0.0;
        private double costJoin = 0.0;
        private double costLeave = 0.0;
        private double costKick = 0.0;
        private double costInvite = 0.0;
        private double costHome = 0.0;
        private double costTag = 0.0;
        private double costDesc = 0.0;
        private double costTitle = 0.0;
        private double costList = 0.0;
        private double costMap = 0.0;
        private double costPower = 0.0;
        private double costShow = 0.0;
        private double costStuck = 0.0;
        private double costDTR = 0.0;
        private double costOpen = 0.0;
        private double costAlly = 0.0;
        private double costTruce = 0.0;
        private double costEnemy = 0.0;
        private double costNeutral = 0.0;
        private double costNoBoom = 0.0;
        private double costWarp = 0.0;
        private double costSetWarp = 0.0;
        private double costDelWarp = 0.0;

        @Comment("Faction banks, to pay for land claiming and other costs instead of individuals paying for them\n" +
                "This IS NOT the setting for enabling economy features overall. That setting is just named \"enabled\"")
        private boolean bankEnabled = true;
        @Comment("The faction pays for faction command costs, such as sethome")
        private boolean bankFactionPaysCosts = true;
        @Comment("The faction pays for land claiming costs.")
        private boolean bankFactionPaysLandCosts = true;
        @Comment("If true, the bank balance will transfer to a player leaving a permanent faction that is about to have 0 players in it\n" +
                "Set to false to keep the balance in an empty permanent faction")
        private boolean bankPermanentFactionSendBalanceToLastLeaver = true;

        @Comment("""
                Faction dues: each day at midnight, members are charged a daily payment that goes into their faction's bank.
                Faction admins configure the amounts with "/f set dues".
                This feature requires both economy ("enabled") and faction banks ("bankEnabled") to be turned on.""")
        private boolean duesEnabled = true;
        @Comment("""
                How many days into the past a member's missed dues payments are kept and logged, shown by "/f dues".
                Older missed-payment records are discarded. Set to 0 to disable this logging entirely,
                which also makes the RECORD dues failure policy have no lasting effect.""")
        private int duesMissedPaymentLogDays = 30;

        @Comment("""
                Faction rent: each day, right after dues are collected, a faction owes rent paid from its bank based on how much land it has claimed.
                Requires both economy ("enabled") and faction banks ("bankEnabled").""")
        private boolean rentEnabled = false;
        @Comment("""
                The equation used to calculate a faction's daily rent, in the same style as upgrade equations.
                Use 'claims' for the faction's claimed chunk count if you want it based on claims. Example: "10 * claims".""")
        private String rentEquation = "10 * claims";
        @Comment("""
                What to do when a faction bank cannot afford its rent:
                 UNCLAIM_UNTIL_AFFORD - unclaim chunks (starting with the one players have spent the least time in) until the rent is affordable
                 UNCLAIM_ALL - unclaim all of the faction's land
                 DISBAND - disband the faction
                 DEBT - carry the unpaid rent forward as debt, collected in addition next time""")
        private String rentFailurePolicy = RentFailurePolicy.DEBT.name();
        @WipeOnReload
        private transient RentFailurePolicy rentFailurePolicyPolicy;
        @Comment("""
                How many days into the past a faction's missed rent payments are kept and logged.
                Older missed-payment records are discarded. Set to 0 to disable this logging entirely.""")
        private int rentMissedPaymentLogDays = 30;
        @Comment("""
                Under the DEBT rent failure policy, how many days of missed rent in a row are allowed before the faction is disbanded.
                Set to 0 to disable automatic disbanding for unpaid rent.""")
        private int rentDisbandAfterConsecutiveMissedDays = 0;

        @Comment("Rent gathering accounts are receivers of collected faction rent. Not commonly used.")
        private String rentGatheringAccount = "";
        @Comment("See the rent gathering account comment. If your economy plugin uses a UUID, add this too")
        private String rentGatheringAccountUUID = "";

        @Comment("Locale, language_country, two characters each, must contain both or be rejected")
        private String locale = "en_US";

        @Comment("""
                The "/f top money" command caches balances instead of querying the economy for every player each time it is run.
                How often (in seconds) to refresh cached balances of faction banks and online players.""")
        private int topBalanceCacheOnlineRefreshSeconds = 60;
        @Comment("""
                How often (in minutes) every offline player's cached balance is refreshed for "/f top money".
                Offline players are refreshed gradually across this interval to avoid a burst of economy lookups.""")
        private int topBalanceCacheOfflineRefreshMinutes = 30;

        public boolean isEnabled() {
            return enabled;
        }

        public String getLocale() {
            return locale;
        }

        public int getTopBalanceCacheOnlineRefreshSeconds() {
            return topBalanceCacheOnlineRefreshSeconds < 1 ? 30 : topBalanceCacheOnlineRefreshSeconds;
        }

        public int getTopBalanceCacheOfflineRefreshMinutes() {
            return topBalanceCacheOfflineRefreshMinutes < 1 ? 30 : topBalanceCacheOfflineRefreshMinutes;
        }

        public String getDefaultWorld() {
            return defaultWorld;
        }

        public double getCostDTR() {
            return costDTR;
        }

        public String getUniverseAccount() {
            return universeAccount;
        }

        public String getUniverseAccountUUID() {
            return universeAccountUUID;
        }

        public double getCostClaimWilderness() {
            return costClaimWilderness;
        }

        public double getCostClaimFromFactionBonus() {
            return costClaimFromFactionBonus;
        }

        public double getOverclaimRewardMultiplier() {
            return overclaimRewardMultiplier;
        }

        public double getClaimAdditionalMultiplier() {
            return claimAdditionalMultiplier;
        }

        public double getClaimRefundMultiplier() {
            return claimRefundMultiplier;
        }

        public double getClaimUnconnectedFee() {
            return claimUnconnectedFee;
        }

        public double getCostCreate() {
            return costCreate;
        }

        public double getCostSethome() {
            return costSethome;
        }

        public double getCostDelhome() {
            return costDelhome;
        }

        public double getCostJoin() {
            return costJoin;
        }

        public double getCostLeave() {
            return costLeave;
        }

        public double getCostKick() {
            return costKick;
        }

        public double getCostInvite() {
            return costInvite;
        }

        public double getCostHome() {
            return costHome;
        }

        public double getCostTag() {
            return costTag;
        }

        public double getCostDesc() {
            return costDesc;
        }

        public double getCostTitle() {
            return costTitle;
        }

        public double getCostList() {
            return costList;
        }

        public double getCostMap() {
            return costMap;
        }

        public double getCostPower() {
            return costPower;
        }

        public double getCostShow() {
            return costShow;
        }

        public double getCostStuck() {
            return costStuck;
        }

        public double getCostOpen() {
            return costOpen;
        }

        public double getCostAlly() {
            return costAlly;
        }

        public double getCostTruce() {
            return costTruce;
        }

        public double getCostEnemy() {
            return costEnemy;
        }

        public double getCostNeutral() {
            return costNeutral;
        }

        public double getCostNoBoom() {
            return costNoBoom;
        }

        public double getCostWarp() {
            return costWarp;
        }

        public double getCostSetWarp() {
            return costSetWarp;
        }

        public double getCostDelWarp() {
            return costDelWarp;
        }

        public boolean isBankEnabled() {
            return bankEnabled;
        }

        public boolean isBankFactionPaysCosts() {
            return bankFactionPaysCosts;
        }

        public boolean isBankFactionPaysLandCosts() {
            return bankFactionPaysLandCosts;
        }

        public boolean isDuesEnabled() {
            return duesEnabled;
        }

        public int getDuesMissedPaymentLogDays() {
            return duesMissedPaymentLogDays;
        }

        public boolean isRentEnabled() {
            return rentEnabled;
        }

        public String getRentEquation() {
            return rentEquation;
        }

        public RentFailurePolicy getRentFailurePolicy() {
            if (this.rentFailurePolicyPolicy == null) {
                try {
                    this.rentFailurePolicyPolicy = RentFailurePolicy.valueOf(this.rentFailurePolicy.toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException _) {
                    AbstractFactionsPlugin.instance().log(Level.WARNING, "Invalid rent failure policy '"+this.rentFailurePolicy+"' - using default of DEBT");
                    this.rentFailurePolicyPolicy = RentFailurePolicy.DEBT;
                }
            }
            return rentFailurePolicyPolicy;
        }

        public int getRentMissedPaymentLogDays() {
            return rentMissedPaymentLogDays;
        }

        public int getRentDisbandAfterConsecutiveMissedDays() {
            return rentDisbandAfterConsecutiveMissedDays;
        }

        public String getRentGatheringAccount() {
            return rentGatheringAccount;
        }

        public String getRentGatheringAccountUUID() {
            return rentGatheringAccountUUID;
        }

        public boolean isBankPermanentFactionSendBalanceToLastLeaver() {
            return bankPermanentFactionSendBalanceToLastLeaver;
        }
    }

    public static class MapSettings {
        private int height = 7;
        private int width = 49;
        private int scoreboardHeight = 7;
        private int scoreboardWidth = 7;
        private boolean showFactionKey = true;
        private boolean showNeutralFactionsOnMap = true;
        private boolean showEnemyFactions = true;
        private boolean showTruceFactions = true;
        private String selfColor = "#89d6d2";
        @WipeOnReload
        private transient TextColor selfColorColor; // Quality name, self.

        public TextColor getSelfColor() {
            return selfColorColor = TranslationsConfig.getColor(this.selfColor, this.selfColorColor, "#89d6d2");
        }

        public int getHeight() {
            return height;
        }

        public int getWidth() {
            return width;
        }

        public int getScoreboardHeight() {
            return scoreboardHeight;
        }

        public int getScoreboardWidth() {
            return scoreboardWidth;
        }

        public boolean isShowFactionKey() {
            return showFactionKey;
        }

        public boolean isShowNeutralFactionsOnMap() {
            return showNeutralFactionsOnMap;
        }

        public boolean isShowEnemyFactions() {
            return showEnemyFactions;
        }

        public boolean isShowTruceFactions() {
            return showTruceFactions;
        }
    }

    public static class Data {
        public static class Json {
            @Comment("If true, data files will be stored without extra whitespace and linebreaks.\n" +
                    "This becomes less readable, but can cut storage use in half.")
            private boolean efficientStorage = false;
            @Comment("If true, even players with the default power will be saved")
            private boolean saveAllPlayers = false;

            public boolean isSaveAllPlayers() {
                return saveAllPlayers;
            }

            public boolean useEfficientStorage() {
                return efficientStorage;
            }
        }

        @SuppressWarnings("unused")
        @Comment("Presently, the only option is JSON.")
        private String storage = "JSON";
        private Json json = new Json();

        public Json json() {
            return json;
        }
    }

    public static class RestrictWorlds {
        @Comment("If true, Factions will only function on certain worlds")
        private boolean restrictWorlds = false;
        @Comment("If restrictWorlds is true, this setting determines if the world list below is a whitelist or blacklist.\n" +
                "True for whitelist, false for blacklist.")
        private boolean whitelist = true;
        private Set<String> worldList = new HashSet<>() {
            {
                this.add("exampleWorld");
            }
        };

        public boolean isRestrictWorlds() {
            return restrictWorlds;
        }

        public boolean isWhitelist() {
            return whitelist;
        }

        public Set<String> getWorldList() {
            return worldList == null ? Collections.emptySet() : Collections.unmodifiableSet(worldList);
        }
    }

    public static class Scoreboard {
        public static class Constant {
            private boolean enabled = false;

            @Comment("If true, show configured prefixes on nametags and in tab list if this scoreboard is enabled")
            private boolean prefixes = true;

            @Comment("If true, show configured suffixes on nametags and in tab list if this scoreboard is enabled")
            private boolean suffixes = false;

            private boolean factionlessEnabled = false;

            public boolean isEnabled() {
                return enabled;
            }

            public boolean isPrefixes() {
                return prefixes;
            }

            public boolean isSuffixes() {
                return suffixes;
            }

            public boolean isFactionlessEnabled() {
                return factionlessEnabled;
            }
        }

        public static class Info {
            @Comment("Send faction change message as well when scoreboard is up?")
            private boolean alsoSendChat = true;
            @Comment("How long do we want scoreboards to stay")
            private int expiration = 7;
            private boolean enabled = false;

            public boolean isAlsoSendChat() {
                return alsoSendChat;
            }

            public int getExpiration() {
                return expiration;
            }

            public boolean isEnabled() {
                return enabled;
            }
        }

        @Comment("Constant scoreboard stays around all the time, displaying status info.\n" +
                "Also, if prefixes are enabled while it is enabled, will show prefixes on nametags and tab")
        private Constant constant = new Constant();
        @Comment("Info scoreboard is displayed when a player walks into a new Faction's territory.\n" +
                "Scoreboard disappears after <expiration> seconds.")
        private Info info = new Info();

        public Constant constant() {
            return constant;
        }

        public Info info() {
            return info;
        }
    }

    public static class Plugins {
        public static class General {
            @Comment("""
                    If true, prevents regeneration of dtr/power while marked as AFK.
                    By default, EssX support is added, but other plugins can add support for this.
                    Reach out if you have a plugin you want support added for!""")
            private boolean preventRegenWhileAfk = false;

            public boolean isPreventRegenWhileAfk() {
                return preventRegenWhileAfk;
            }
        }

        public static class Graves {
            @Comment("If true, will allow any Graves plugin graves to be opened by anyone, regardless of permissions")
            private boolean allowAnyoneToOpenGraves = false;
            private boolean preventGravesInSafezone = false;
            private boolean preventGravesInWarzone = false;

            public boolean isAllowAnyoneToOpenGraves() {
                return allowAnyoneToOpenGraves;
            }

            public boolean isPreventGravesInSafezone() {
                return preventGravesInSafezone;
            }

            public boolean isPreventGravesInWarzone() {
                return preventGravesInWarzone;
            }
        }

        public static class Magic {
            @Comment("If true, magic mobs will follow whatever pvp allowed/disallowed setting is present for the territory they're attacking into.")
            private boolean usePVPSettingForMagicMobs = false;

            public boolean isUsePVPSettingForMagicMobs() {
                return usePVPSettingForMagicMobs;
            }
        }

        public static class PlayerVaults {
            @Comment("The %s is for the faction id")
            private String vaultPrefix = "faction-%s";

            public String getVaultPrefix() {
                return vaultPrefix;
            }
        }

        public static class WorldGuard {
            @Comment("If true, disallows claiming a chunk if any WG region is at least partially inside the chunk")
            private boolean checking = false;
            @Comment("If true, disallows claiming a chunk if any WG region with the flag 'fuuid-claim' denied for the claiming player is at least partially inside the chunk")
            private boolean checkingFlag = false;
            @Comment("If true, allows building in a WG region where the player has the BUILD flag")
            private boolean buildPriority = false;
            @Comment("If true, allows pvp in a WG region where the flag `fuuid-pvp` is allowed")
            private boolean pvpPriority = false;

            public boolean isChecking() {
                return checking;
            }

            @SuppressWarnings("unused")
            public boolean isCheckingFlag() {
                return checkingFlag;
            }

            public boolean isCheckingEither() {
                return checking || checkingFlag;
            }

            public boolean isBuildPriority() {
                return buildPriority;
            }

            public boolean isPVPPriority() {
                return pvpPriority;
            }
        }

        @Comment("General plugin support")
        private General general = new General();

        @Comment("Ranull's Graves plugin")
        private Graves graves = new Graves();

        private Magic magic = new Magic();

        @Comment("""
                PlayerVaults faction vault settings.
                Enable faction-owned vaults!
                https://www.spigotmc.org/resources/playervaultsx.51204/""")
        private PlayerVaults playerVaults = new PlayerVaults();

        @Comment("WorldGuard settings.")
        private WorldGuard worldGuard = new WorldGuard();

        public General general() {
            return general;
        }

        public Graves graves() {
            return graves;
        }

        public Magic magic() {
            return magic;
        }

        public PlayerVaults playerVaults() {
            return playerVaults;
        }

        public WorldGuard worldGuard() {
            return worldGuard;
        }
    }

    public static class WorldBorder {
        @Comment("""
                WorldBorder support
                This is for Minecraft's built-in command. To get your current border: /minecraft:worldborder get
                A buffer of 0 means faction claims can go right up to the border of the world.
                The buffer is in chunks, so 1 as a buffer means an entire chunk of buffer between
                the border of the world and what can be claimed to factions""")
        private int buffer = 0;

        public int getBuffer() {
            return buffer;
        }
    }

    @Comment("""
            Support and documentation https://factions.support
            Updates https://www.spigotmc.org/resources/factionsuuid.1035/
            
            Made with love <3""")
    private AVeryFriendlyFactionsConfig aVeryFriendlyFactionsConfig = new AVeryFriendlyFactionsConfig();

    private Commands commands = new Commands();
    private Factions factions = new Factions();
    @Comment("What should be logged?")
    private Logging logging = new Logging();
    @Comment("Controls certain exploit preventions")
    private Exploits exploits = new Exploits();
    @Comment("Economy support requires Vault and a compatible economy plugin\n" +
            "If you wish to use economy features, be sure to set 'enabled' in this section to true!")
    private Economy economy = new Economy();
    @Comment("Control for the default settings of /f map")
    private MapSettings map = new MapSettings();
    @Comment("Data storage settings")
    private Data data = new Data();
    private RestrictWorlds restrictWorlds = new RestrictWorlds();
    private Scoreboard scoreboard = new Scoreboard();
    @Comment("Lists plugin integrations. Some other plugins (PVX, Magic, WG, WB) are currently\n" +
            " elsewhere but will migrate here in the future")
    private Plugins plugins = new Plugins();

    private WorldBorder worldBorder = new WorldBorder();

    public AVeryFriendlyFactionsConfig getaVeryFriendlyFactionsConfig() {
        return aVeryFriendlyFactionsConfig;
    }

    public Commands commands() {
        return commands;
    }

    public Factions factions() {
        return factions;
    }

    public Logging logging() {
        return logging;
    }

    public Exploits exploits() {
        return exploits;
    }

    public Economy economy() {
        return economy;
    }

    public MapSettings map() {
        return map;
    }

    public RestrictWorlds restrictWorlds() {
        return restrictWorlds;
    }

    public Scoreboard scoreboard() {
        return scoreboard;
    }

    public Plugins plugins() {
        return plugins;
    }

    public WorldBorder worldBorder() {
        return worldBorder;
    }

    public Data data() {
        return data;
    }
}