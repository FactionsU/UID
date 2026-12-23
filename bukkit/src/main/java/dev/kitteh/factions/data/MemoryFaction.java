package dev.kitteh.factions.data;

import dev.kitteh.factions.policy.DuesFailurePolicy;
import dev.kitteh.factions.FLocation;
import dev.kitteh.factions.FPlayer;
import dev.kitteh.factions.FPlayers;
import dev.kitteh.factions.Faction;
import dev.kitteh.factions.Factions;
import dev.kitteh.factions.FactionsPlugin;
import dev.kitteh.factions.Universe;
import dev.kitteh.factions.annotation.NoFinalFields;
import dev.kitteh.factions.config.Confs;
import dev.kitteh.factions.config.file.PermissionsConfig;
import dev.kitteh.factions.config.transition.Transitioner;
import dev.kitteh.factions.event.FactionAutoDisbandEvent;
import dev.kitteh.factions.event.FactionNewAdminEvent;
import dev.kitteh.factions.integration.Econ;
import dev.kitteh.factions.landraidcontrol.DTRControl;
import dev.kitteh.factions.landraidcontrol.LandRaidControl;
import dev.kitteh.factions.permissible.PermSelector;
import dev.kitteh.factions.permissible.PermState;
import dev.kitteh.factions.permissible.PermissibleAction;
import dev.kitteh.factions.permissible.PermissibleActions;
import dev.kitteh.factions.permissible.Relation;
import dev.kitteh.factions.permissible.Role;
import dev.kitteh.factions.permissible.Selectable;
import dev.kitteh.factions.landraidcontrol.PowerControl;
import dev.kitteh.factions.plugin.AbstractFactionsPlugin;
import dev.kitteh.factions.plugin.Instances;
import dev.kitteh.factions.tagresolver.FactionResolver;
import dev.kitteh.factions.upgrade.Upgrade;
import dev.kitteh.factions.upgrade.UpgradeSettings;
import dev.kitteh.factions.upgrade.Upgrades;
import dev.kitteh.factions.util.BanInfo;
import dev.kitteh.factions.util.LazyLocation;
import dev.kitteh.factions.util.Mini;
import dev.kitteh.factions.util.MiscUtil;
import dev.kitteh.factions.util.WorldTracker;
import dev.kitteh.factions.util.WorldUtil;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@ApiStatus.Internal
@NoFinalFields
@NullMarked
@SuppressWarnings("FieldMayBeFinal")
public abstract class MemoryFaction implements Faction {
    @NoFinalFields
    public static class Permissions implements Faction.Permissions {
        @NoFinalFields
        public static class SelectorPerms implements Faction.Permissions.SelectorPerms {
            private volatile Map<String, Boolean> perms;

            public SelectorPerms() {
                this.perms = new HashMap<>();
            }

            public SelectorPerms(Map<String, Boolean> perms) {
                this.perms = new HashMap<>(perms);
            }

            public Map<String, Boolean> getPerms() {
                return this.perms;
            }

            @Override
            public PermState get(String action) {
                return PermState.of(this.perms.get(action.toUpperCase()));
            }

            @Override
            public void set(String action, PermState state) {
                action = action.toUpperCase();
                Map<String, Boolean> updated = new HashMap<>(this.perms);
                if (Objects.requireNonNull(state) == PermState.UNSET) {
                    updated.remove(action);
                } else {
                    updated.put(action, state == PermState.ALLOW);
                }
                this.perms = updated;
            }

            @Override
            public Collection<String> actions() {
                return this.perms.keySet().stream().sorted().toList();
            }
        }

        private record Entry(PermSelector selector, SelectorPerms perms) {
        }

        private List<PermSelector> selectorOrder = new ArrayList<>();
        private Map<PermSelector, SelectorPerms> perms = new HashMap<>();
        private transient volatile List<Entry> entries = List.of();

        private void updateEntries() {
            List<Entry> updated = new ArrayList<>();
            for (PermSelector selector : this.selectorOrder) {
                if (this.perms.get(selector) instanceof SelectorPerms selectorPerms) {
                    updated.add(new Entry(selector, selectorPerms));
                }
            }
            this.entries = List.copyOf(updated);
        }

        @Override
        public List<PermSelector> selectors() {
            return Collections.unmodifiableList(this.selectorOrder);
        }

        @Override
        public SelectorPerms get(PermSelector selector) {
            SelectorPerms perm = this.perms.get(selector);
            if (perm == null) {
                throw new IllegalArgumentException("Selector " + selector + " is not present");
            }
            return perm;
        }

        @Override
        public boolean has(PermSelector selector) {
            return this.selectorOrder.contains(selector);
        }

        @Override
        public SelectorPerms add(PermSelector selector) {
            if (!this.selectorOrder.contains(selector)) {
                this.selectorOrder.add(selector);
            }
            SelectorPerms selectorPerms = this.perms.computeIfAbsent(selector, _ -> new SelectorPerms());
            this.updateEntries();
            return selectorPerms;
        }

        @Override
        public void remove(PermSelector selector) {
            this.selectorOrder.remove(selector);
            this.perms.remove(selector);
            this.updateEntries();
        }

        @Override
        public void moveSelectorUp(PermSelector selector) {
            int index = this.selectorOrder.indexOf(selector);
            if (index <= 0) { // Not present or already top
                return;
            }
            this.selectorOrder.remove(index);
            index--;
            this.selectorOrder.add(index, selector);
            this.updateEntries();
        }

        @Override
        public void moveSelectorDown(PermSelector selector) {
            int index = this.selectorOrder.indexOf(selector);
            if (index == -1 || index == this.selectorOrder.size() - 1) { // Not present or already bottom
                return;
            }
            this.selectorOrder.remove(index);
            index++;
            this.selectorOrder.add(index, selector);
            this.updateEntries();
        }

        @Override
        public void clear() {
            this.perms.clear();
            this.selectorOrder.clear();
            this.updateEntries();
        }
    }

    @NoFinalFields
    protected static class Zone implements Faction.Zone {
        private int id;
        private String name;
        @Nullable
        private String greeting;
        @Nullable
        private transient Component greetingComponent;
        private Permissions perms = new Permissions();
        private transient MemoryFaction faction;

        private Zone(int id, String name, MemoryFaction faction) {
            this.id = id;
            this.name = name;
            this.faction = faction;
        }

        @Override
        public int id() {
            return this.id;
        }

        @Override
        public String name() {
            return this.name;
        }

        @Override
        public void name(String name) {
            this.name = Objects.requireNonNull(name);
        }

        @Override
        public Component greeting() {
            if (this.greeting == null) {
                // Not cached, as the main zone's greeting can change.
                return this.id == 0 ? Component.empty() : this.faction.zones.main.greeting();
            }
            if (this.greetingComponent == null) {
                this.greetingComponent = Mini.parseLimited(this.greeting, Placeholder.unparsed("tag", this.faction.tag));
            }
            return this.greetingComponent;
        }

        @Override
        public @Nullable String greetingString() {
            return this.greeting;
        }

        @Override
        public void greeting(@Nullable String greeting) {
            if (this.id == 0) {
                this.greeting = Objects.requireNonNull(greeting);
            } else {
                this.greeting = greeting;
            }
            this.greetingComponent = null;
        }

        @Override
        public Faction.Permissions permissions() {
            return this.id == 0 ? this.faction.perms : this.perms;
        }

        @Override
        public boolean canPlayerManage(FPlayer fPlayer) {
            //noinspection ConstantValue
            if (fPlayer == null) {
                return false; // Fail in a safe way because people are foolish
            }
            if (fPlayer.faction() == this.faction && (fPlayer.role() == Role.ADMIN)) {
                return true;
            }
            if (this.faction.hasOverrideAccess(fPlayer, PermissibleActions.ZONE) instanceof Boolean bool) {
                return bool;
            }
            if (this.faction.hasAccess(fPlayer, PermissibleActions.ZONE, this.perms) instanceof Boolean bool) {
                return bool;
            }
            return false;
        }
    }

    @NoFinalFields
    protected static class Zones implements Faction.Zones {
        private ConcurrentHashMap<String, WorldTracker> worldTrackers = new ConcurrentHashMap<>();
        private ConcurrentHashMap<Integer, Zone> zones = new ConcurrentHashMap<>();
        private int nextId = 1;
        private transient Zone main;
        private transient MemoryFaction faction;

        private Zones(MemoryFaction faction) {
            this.cleanupDeserialization(faction);
        }

        @SuppressWarnings("ConstantValue")
        private void cleanupDeserialization(MemoryFaction faction) {
            this.faction = faction;
            if (this.main == null) {
                this.main = this.zones.get(0);
                if (this.main == null) {
                    this.main = new Zone(0, "main", this.faction);
                    main.greeting = Confs.main().factions().other().getDefaultGreeting();
                    this.zones.put(0, this.main);
                }
            }
            for (Zone zone : this.zones.values()) {
                zone.faction = faction;
                if (zone.perms == null) {
                    zone.perms = new Permissions();
                }
                zone.perms.updateEntries();
            }
            this.worldTrackers.forEach((_, wt) -> {
                IntList tracked = new IntArrayList(wt.ids());
                tracked.removeAll(this.zones.keySet());
                if (!tracked.isEmpty()) {
                    tracked.forEach(wt::removeAllClaims);
                    AbstractFactionsPlugin.instance().getLogger().info("Found and removed outdated zone data for faction " + faction.tag);
                }
            });
        }

        @Override
        public Zone main() {
            return this.main;
        }

        @Override
        public Zone create(String name) {
            if (this.get(name) != null) {
                throw new IllegalArgumentException("The name '" + name + "' already exists");
            }
            Zone zone = new Zone(this.nextId++, name, this.faction);
            this.zones.put(zone.id(), zone);
            return zone;
        }

        @Override
        public void delete(String name) {
            this.zones.values().stream().filter(zone -> zone.name().equals(name)).findFirst().ifPresent(zone -> {
                this.zones.remove(zone.id);
                this.worldTrackers.forEach((_, wt) -> wt.removeAllClaims(zone.id));
            });
        }

        @Override
        public Zone get(FLocation fLocation) {
            WorldTracker tracker = this.worldTrackers.get(fLocation.worldName());
            //noinspection ConstantValue
            return tracker == null ? this.main : this.zones.getOrDefault(tracker.idAt(fLocation), this.main);
        }

        @Override
        public Faction.@Nullable Zone get(String name) {
            return this.zones.values().stream().filter(zone -> zone.name().equals(name)).findFirst().orElse(null);
        }

        @Override
        public List<Faction.Zone> get() {
            List<Faction.Zone> zones = new ArrayList<>();
            this.zones.values().stream()
                    .sorted(Comparator.comparing(zone -> zone.id))
                    .forEach(zones::add);
            return Collections.unmodifiableList(zones);
        }

        @Override
        public void set(Faction.Zone zone, FLocation fLocation) {
            if (fLocation.faction() != this.faction) {
                throw new IllegalArgumentException("Cannot assign non-owned territory");
            }
            if (this.zones.get(zone.id()) != zone) {
                throw new IllegalArgumentException("Invalid zone for this faction");
            }
            if (zone == this.main) {
                WorldTracker tracker = this.worldTrackers.get(fLocation.worldName());
                //noinspection ConstantValue
                if (tracker != null) {
                    tracker.removeClaim(fLocation);
                    if (tracker.countClaims() == 0) {
                        this.worldTrackers.remove(fLocation.worldName());
                    }
                }
                return;
            }
            this.getAndCreate(fLocation.worldName()).addClaim(zone.id(), fLocation);
        }

        protected WorldTracker getAndCreate(String world) {
            return this.worldTrackers.computeIfAbsent(world, _ -> new WorldTracker(world));
        }
    }

    protected int id;
    protected boolean peacefulExplosionsEnabled;
    protected boolean explosionsEnabled = true;
    protected boolean permanent;
    protected String tag;
    protected String description;
    protected @Nullable String link;
    protected boolean open;
    protected boolean peaceful;
    protected @Nullable Integer permanentPower;
    protected @Nullable LazyLocation home;
    protected long foundedDate;
    protected double powerBoost;
    protected ConcurrentHashMap<Integer, Relation> relationWish = new ConcurrentHashMap<>();
    protected Set<UUID> invites = new HashSet<>(); // legacy
    protected Map<UUID, Long> invitations = new HashMap<>();
    protected HashMap<UUID, List<String>> announcements = new HashMap<>();
    protected ConcurrentHashMap<String, LazyLocation> warps = new ConcurrentHashMap<>();
    protected ConcurrentHashMap<String, String> warpPasswords = new ConcurrentHashMap<>();
    protected long lastDeath;
    protected @Nullable Integer maxVaults;
    protected Role defaultRole;
    protected double dues;
    protected Map<Role, Double> duesOverrides = new HashMap<>();
    protected DuesFailurePolicy duesFailurePolicy = DuesFailurePolicy.DEFAULT;
    protected double rentDebt;
    protected List<LocalDate> missedRentDates = new ArrayList<>();
    protected int consecutiveMissedRentDays;
    protected boolean rentExempt;
    protected @Nullable LinkedHashMap<PermSelector, Map<String, Boolean>> permissions; // legacy importing, lazier this way
    protected Set<BanInfo> bans = new HashSet<>();
    protected double dtr;
    protected long lastDTRUpdateTime;
    protected long frozenDTRUntilTime;
    protected int tntBank;
    protected long shieldEnd;
    protected long shieldCooldownEnd;
    protected @Nullable LocalTime shieldDailyScheduleTime;
    protected ConcurrentHashMap<String, Integer> upgrades = new ConcurrentHashMap<>();
    protected MemoryFaction.Permissions perms = new MemoryFaction.Permissions();
    protected Zones zones = new Zones(this);

    protected transient long lastPlayerLoggedOffTime;
    protected transient Set<FPlayer> fplayers = ConcurrentHashMap.newKeySet();
    protected transient @Nullable OfflinePlayer offlinePlayer;
    private transient boolean removed = false;
    private transient boolean updatingMemberPower = false;
    private transient volatile @Nullable MemberPowerMaxBoost memberPowerMaxBoost;

    @SuppressWarnings("ConstantValue")
    public void cleanupDeserialization() {
        this.fplayers = ConcurrentHashMap.newKeySet();
        this.offlinePlayer = null;
        this.asOfflinePlayer();
        if (this.upgrades == null) {
            this.upgrades = new ConcurrentHashMap<>();
        }
        if (this.maxVaults != null && Universe.universe().isUpgradeEnabled(Upgrades.VAULTS)) {
            int target = this.maxVaults;
            UpgradeSettings settings = Universe.universe().upgradeSettings(Upgrades.VAULTS);
            int level = 0;
            for (int candidate = 1; candidate <= settings.maxLevel(); candidate++) {
                if (settings.valueAt(Upgrades.Variables.POSITIVE_INCREASE, candidate).intValue() <= target) {
                    level = candidate;
                }
            }
            this.upgrades.put(Upgrades.VAULTS.name(), level);
            this.maxVaults = null;
        }
        if (this.permissions != null) {
            this.perms = new MemoryFaction.Permissions();
            for (Map.Entry<PermSelector, Map<String, Boolean>> entry : this.permissions.entrySet()) {
                this.perms.selectorOrder.add(entry.getKey());
                this.perms.perms.put(entry.getKey(), new Permissions.SelectorPerms(entry.getValue()));
            }
            this.permissions = null;
        }
        if (this.perms == null || !this.isNormal()) {
            this.resetPerms();
        }
        this.perms.updateEntries();
        if (this.invitations == null) {
            this.invitations = new HashMap<>();
        }
        if (this.invites != null && !this.invites.isEmpty()) {
            long now = System.currentTimeMillis();
            for (UUID id : this.invites) {
                this.invitations.putIfAbsent(id, now);
            }
            this.invites.clear();
        }
        if (this.zones == null) {
            this.zones = new Zones(this);
        }
        this.zones.cleanupDeserialization(this); // Sets the transient helper main value.
        if (Transitioner.fixplosion()) {
            this.explosionsEnabled = true;
        }
        if (this.duesOverrides == null) {
            this.duesOverrides = new HashMap<>();
        }
        if (this.duesFailurePolicy == null) {
            this.duesFailurePolicy = DuesFailurePolicy.DEFAULT;
        }
        if (this.missedRentDates == null) {
            this.missedRentDates = new ArrayList<>();
        }
    }

    @Override
    public void addAnnouncement(FPlayer fPlayer, Component msg) {
        announcements.computeIfAbsent(fPlayer.uniqueId(), _ -> new ArrayList<>()).add(MiniMessage.miniMessage().serialize(msg));
    }

    @Override
    public void sendUnreadAnnouncements(FPlayer fPlayer) {
        List<String> ann = announcements.remove(fPlayer.uniqueId());
        if (ann == null) {
            return;
        }
        fPlayer.sendRichMessage(Confs.tl().factionEvents().getAnnouncementTop());
        for (String s : ann) {
            fPlayer.sendRichMessage(s);
        }
        fPlayer.sendRichMessage(Confs.tl().factionEvents().getAnnouncementBottom());
    }

    @Override
    public ConcurrentHashMap<String, LazyLocation> warps() {
        return this.warps;
    }

    @Override
    public LazyLocation warp(String name) {
        return this.warps.get(name);
    }

    @Override
    public void createWarp(String name, LazyLocation loc) {
        this.warps.put(name, loc);
    }

    @Override
    public boolean isWarp(String name) {
        return this.warps.containsKey(name);
    }

    @Override
    public boolean removeWarp(String name) {
        warpPasswords.remove(name.toLowerCase(Locale.ROOT)); // remove password no matter what.
        return warps.remove(name) != null;
    }

    @Override
    public boolean isWarpPassword(String warp, String password) {
        return hasWarpPassword(warp) && warpPasswords.get(warp.toLowerCase(Locale.ROOT)).equals(password);
    }

    @Override
    public boolean hasWarpPassword(String warp) {
        return warpPasswords.containsKey(warp.toLowerCase(Locale.ROOT));
    }

    @Override
    public void setWarpPassword(String warp, String password) {
        warpPasswords.put(warp.toLowerCase(Locale.ROOT), password);
    }

    @Override
    public void removeWarpPassword(String warp) {
        warpPasswords.remove(warp.toLowerCase(Locale.ROOT));
    }

    @Override
    public void clearWarps() {
        warps.clear();
        warpPasswords.clear();
    }

    @Override
    public int maxVaults() {
        int lvl = this.upgradeLevel(Upgrades.VAULTS);
        if (lvl > 0) {
            return Universe.universe().upgradeSettings(Upgrades.VAULTS).valueAt(Upgrades.Variables.POSITIVE_INCREASE, lvl).intValue();
        }
        return 0;
    }

    @Override
    public Set<UUID> invites() {
        purgeExpiredInvitations();
        return Set.copyOf(this.invitations.keySet());
    }

    @Override
    public void clearInvites() {
        this.invitations.clear();
    }

    @Override
    public int id() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
        this.offlinePlayer = null;
    }

    @Override
    public void invite(FPlayer fplayer) {
        this.invitations.put(fplayer.uniqueId(), System.currentTimeMillis());
    }

    @Override
    public void deInvite(FPlayer fplayer) {
        this.invitations.remove(fplayer.uniqueId());
    }

    @Override
    public boolean hasInvite(FPlayer fplayer) {
        purgeExpiredInvitations();
        return this.invitations.containsKey(fplayer.uniqueId());
    }

    @Override
    public @Nullable Instant inviteExpiry(FPlayer fplayer) {
        Long invitedAt = this.invitations.get(fplayer.uniqueId());
        if (invitedAt == null) {
            return null;
        }
        int expiryMinutes = Confs.main().commands().invite().getExpiry();
        if (expiryMinutes <= 0) {
            return null;
        }
        return Instant.ofEpochMilli(invitedAt).plus(Duration.ofMinutes(expiryMinutes));
    }

    private void purgeExpiredInvitations() {
        int expiryMinutes = Confs.main().commands().invite().getExpiry();
        if (expiryMinutes <= 0) {
            return;
        }
        long cutoff = System.currentTimeMillis() - Duration.ofMinutes(expiryMinutes).toMillis();
        this.invitations.values().removeIf(invitedAt -> invitedAt < cutoff);
    }

    @Override
    public void ban(FPlayer target, FPlayer banner) {
        BanInfo info = new BanInfo(banner.uniqueId(), target.uniqueId(), System.currentTimeMillis());
        this.bans.add(info);
        ((MemoryFPlayer) target).bannedBy(this, true);
    }

    @Override
    public void unban(FPlayer target) {
        bans.removeIf(banInfo -> banInfo.banned().equals(target.uniqueId()));
        ((MemoryFPlayer) target).bannedBy(this, false);
    }

    @Override
    public boolean isBanned(FPlayer player) {
        for (BanInfo info : bans) {
            if (info.banned().equals(player.uniqueId())) {
                return true;
            }
        }

        return false;
    }

    @Override
    public Set<BanInfo> bans() {
        return Set.copyOf(this.bans);
    }

    @Override
    public void clearBans() {
        this.bans.stream().map(BanInfo::banned).map(FPlayers.fPlayers()::get).forEach(fp -> ((MemoryFPlayer) fp).bannedBy(this, false));
        this.bans.clear();
    }

    @Override
    public boolean open() {
        return open;
    }

    @Override
    public void open(boolean isOpen) {
        open = isOpen;
    }

    @Override
    public boolean isPeaceful() {
        return this.peaceful;
    }

    @Override
    public void peaceful(boolean isPeaceful) {
        this.peaceful = isPeaceful;
    }

    @Override
    public void peacefulExplosionsEnabled(boolean val) {
        peacefulExplosionsEnabled = val;
    }

    @Override
    public boolean peacefulExplosionsEnabled() {
        return this.peacefulExplosionsEnabled;
    }

    @Override
    public void explosionsEnabled(boolean val) {
        this.explosionsEnabled = val;
    }

    @Override
    public boolean explosionsEnabled() {
        return this.explosionsEnabled;
    }

    @Override
    public boolean isPermanent() {
        return permanent || !this.isNormal();
    }

    @Override
    public void permanent(boolean isPermanent) {
        permanent = isPermanent;
    }

    @Override
    public String tag() {
        return this.tag;
    }

    @Override
    public void tag(String str) {
        if (Confs.main().factions().other().isTagForceUpperCase()) {
            str = str.toUpperCase();
        }

        // Wipe processed greetings for tag placeholder
        this.zones.zones.values().forEach(zone -> zone.greetingComponent = null);
        this.tag = str;
    }

    @Override
    public String description() {
        return this.description;
    }

    @Override
    public void description(String value) {
        this.description = value;
    }

    @Override
    public String link() {
        if (this.link == null) {
            this.link = Confs.main().commands().link().getDefaultURL();
        }
        return this.link;
    }

    @Override
    public void link(String value) {
        this.link = value;
    }

    @Override
    public void home(Location home) {
        this.home = new LazyLocation(home);
    }

    @Override
    public void removeHome() {
        this.home = null;
    }

    @Override
    public @Nullable Location home() {
        confirmValidHome();
        return (this.home != null) ? this.home.asLocation() : null;
    }

    public void confirmValidHome() {
        if ((!Confs.main().factions().homes().isMustBeInClaimedTerritory()) || (this.home == null) || (new FLocation(this.home).faction() == this)) {
            return;
        }

        this.sendRichMessage(Confs.tl().factionEvents().getHomeUnset());
        this.home = null;
    }

    @Override
    public Instant founded() {
        if (this.foundedDate == 0) {
            founded(Instant.now());
        }
        return Instant.ofEpochMilli(this.foundedDate);
    }

    @Override
    public void founded(Instant when) {
        this.foundedDate = when.toEpochMilli();
    }

    @Override
    public OfflinePlayer asOfflinePlayer() {
        if (this.offlinePlayer == null) {
            this.offlinePlayer = AbstractFactionsPlugin.instance().factionOfflinePlayer("faction-" + this.id);
        }
        return this.offlinePlayer;
    }

    @Override
    public void lastDeath(Instant time) {
        this.lastDeath = time.toEpochMilli();
    }

    @Override
    public Instant lastDeath() {
        return Instant.ofEpochMilli(this.lastDeath);
    }

    @Override
    public int kills() {
        return members().stream().mapToInt(FPlayer::kills).sum();
    }

    @Override
    public int deaths() {
        int deaths = 0;
        for (FPlayer fp : members()) {
            deaths += fp.deaths();
        }

        return deaths;
    }

    @Override
    public boolean hasAccess(Selectable selectable, PermissibleAction permissibleAction, @Nullable FLocation location) {
        //noinspection ConstantValue
        if (selectable == null || permissibleAction == null) {
            return false; // Fail in a safe way because people are foolish
        }

        if (permissibleAction.prerequisite() instanceof Upgrade prereq && (!Universe.universe().isUpgradeEnabled(prereq) || this.upgradeLevel(prereq) == 0)) {
            return false;
        }

        if (selectable == Role.ADMIN || (selectable instanceof FPlayer fp && fp.faction() == this && fp.role() == Role.ADMIN)) {
            return true;
        }

        if (this.hasOverrideAccess(selectable, permissibleAction) instanceof Boolean bool) {
            return bool;
        }

        if (location != null) {
            Zone zone = this.zones.get(location);
            if (zone.id != 0 && this.hasAccess(selectable, permissibleAction, zone.perms) instanceof Boolean bool) {
                return bool;
            }
        }

        if (this.hasAccess(selectable, permissibleAction, this.perms) instanceof Boolean bool) {
            return bool;
        }

        return false;
    }

    private @Nullable Boolean hasOverrideAccess(Selectable selectable, PermissibleAction permissibleAction) {
        PermissionsConfig permConf = Confs.perms();
        Map<PermSelector, Map<String, Boolean>> overrides = permConf.getOverridePermissions();
        List<PermSelector> priority = permConf.getOverridePermissionsOrder().stream().filter(s -> s.test(selectable, this)).toList();
        for (PermSelector selector : priority) {
            if (overrides.get(selector) instanceof Map<String, Boolean> perms && perms.get(permissibleAction.name()) instanceof Boolean bool) {
                return bool;
            }
        }
        return null;
    }

    private @Nullable Boolean hasAccess(Selectable selectable, PermissibleAction permissibleAction, Permissions permissions) {
        for (Permissions.Entry entry : permissions.entries) {
            if (entry.selector().test(selectable, this) && entry.perms().perms.get(permissibleAction.name()) instanceof Boolean bool) {
                return bool;
            }
        }
        return null;
    }

    @Override
    public Permissions permissions() {
        return this.perms;
    }

    public void resetPerms() {
        this.perms.selectorOrder.clear();
        this.perms.perms.clear();

        if (!this.isNormal()) {
            this.perms.updateEntries();
            return;
        }

        PermissionsConfig permConf = Confs.perms();
        for (PermSelector selector : permConf.getDefaultPermissionsOrder()) {
            this.perms.selectorOrder.add(selector);
            this.perms.perms.put(selector, new Permissions.SelectorPerms(new HashMap<>(permConf.getDefaultPermissions().get(selector))));
        }
        this.perms.updateEntries();
    }

    @Override
    public Role defaultRole() {
        return this.defaultRole;
    }

    @Override
    public void defaultRole(Role role) {
        this.defaultRole = role;
    }

    @Override
    public double dues() {
        return this.dues;
    }

    @Override
    public void dues(double amount) {
        this.dues = Math.max(0, amount);
    }

    @Override
    public Map<Role, Double> duesOverrides() {
        return Map.copyOf(this.duesOverrides);
    }

    @Override
    public void dues(Role role, @Nullable Double amount) {
        if (amount == null) {
            this.duesOverrides.remove(role);
        } else {
            this.duesOverrides.put(role, Math.max(0, amount));
        }
    }

    @Override
    public double dues(Role role) {
        Double override = this.duesOverrides.get(role);
        if (override != null) {
            return override;
        }
        return role == Role.ADMIN ? 0 : this.dues;
    }

    @Override
    public DuesFailurePolicy duesFailurePolicy() {
        return this.duesFailurePolicy;
    }

    @Override
    public void duesFailurePolicy(DuesFailurePolicy policy) {
        this.duesFailurePolicy = policy;
    }

    @Override
    public double rentDebt() {
        return this.rentDebt;
    }

    @Override
    public void rentDebt(double amount) {
        this.rentDebt = Math.max(0, amount);
    }

    @Override
    public List<LocalDate> missedRentDates() {
        return List.copyOf(this.missedRentDates);
    }

    @Override
    public void addMissedRentDate(LocalDate date) {
        this.missedRentDates.add(date);
    }

    @Override
    public void pruneMissedRentDatesBefore(LocalDate cutoff) {
        this.missedRentDates.removeIf(date -> date.isBefore(cutoff));
    }

    @Override
    public int consecutiveMissedRentDays() {
        return this.consecutiveMissedRentDays;
    }

    @Override
    public void consecutiveMissedRentDays(int days) {
        this.consecutiveMissedRentDays = Math.max(0, days);
    }

    @Override
    public boolean rentExempt() {
        return this.rentExempt;
    }

    @Override
    public void rentExempt(boolean exempt) {
        this.rentExempt = exempt;
    }

    @SuppressWarnings("this-escape")
    public MemoryFaction(int id, String tag) {
        this.id = id;
        this.open = Confs.main().factions().other().isNewFactionsDefaultOpen();
        this.tag = this.isNormal() && Confs.main().factions().other().isTagForceUpperCase() ? tag.toUpperCase() : tag;
        this.description = Confs.tl().factionEvents().getDefaultDescription();
        this.lastPlayerLoggedOffTime = 0;
        this.peaceful = Confs.main().factions().other().isNewFactionsDefaultPeaceful();
        this.peacefulExplosionsEnabled = false;
        this.permanent = false;
        this.powerBoost = 0.0;
        this.foundedDate = System.currentTimeMillis();
        this.defaultRole = Confs.main().factions().other().getDefaultRole();
        this.dtr = Confs.main().factions().landRaidControl().dtr().getStartingDTR();
        this.resetPerms();
    }

    @Override
    public Relation relationWish(Faction otherFaction) {
        Relation relation = this.relationWish.get(otherFaction.id());
        if (relation != null) {
            return relation;
        }
        return Confs.main().factions().other().getDefaultRelation();
    }

    @Override
    public void relationWish(Faction otherFaction, Relation relation) {
        if (this.relationWish.containsKey(otherFaction.id()) && relation.equals(Relation.NEUTRAL)) {
            this.relationWish.remove(otherFaction.id());
        } else {
            this.relationWish.put(otherFaction.id(), relation);
        }
    }

    @Override
    public double dtr() {
        LandRaidControl lrc = FactionsPlugin.instance().landRaidControl();
        if (lrc instanceof DTRControl dtrControl) {
            dtrControl.updateDTR(this);
        }
        return this.dtr;
    }

    @Override
    public double dtrWithoutUpdate() {
        return this.dtr;
    }

    @Override
    public void dtr(double dtr) {
        double start = this.dtr;
        this.dtr = dtr;
        this.lastDTRUpdateTime = System.currentTimeMillis();
        if (start != this.dtr && FactionsPlugin.instance().landRaidControl() instanceof DTRControl dtrControl) {
            dtrControl.onDTRChange(this, start, this.dtr);
        }
    }

    @Override
    public long dtrLastUpdated() {
        return this.lastDTRUpdateTime;
    }

    @Override
    public long dtrFrozenUntil() {
        return this.frozenDTRUntilTime;
    }

    @Override
    public void dtrFrozenUntil(long time) {
        this.frozenDTRUntilTime = time;
    }

    @Override
    public boolean dtrFrozen() {
        return System.currentTimeMillis() < this.frozenDTRUntilTime;
    }

    @Override
    public double powerExact() {
        if (this.permanentPower == null && !this.updatingMemberPower && Bukkit.isPrimaryThread()) {
            // Update members as one batch, then check for a raidability change once instead of once per member.
            int start = (int) Math.round(this.storedPowerExact());
            this.updatingMemberPower = true;
            try {
                this.fplayers.forEach(FPlayer::updatePower);
            } finally {
                this.updatingMemberPower = false;
            }
            this.onPowerChange(start, (int) Math.round(this.storedPowerExact()));
        }
        return this.storedPowerExact();
    }

    /// Gets if member power changes should be checked for a raidability change as they happen.
    /// False during a faction-wide update in [#powerExact()], which checks once at the end.
    ///
    /// @return true if each change should be checked
    boolean checksMemberPowerChanges() {
        return !this.updatingMemberPower && this.isNormal() && FactionsPlugin.instance().landRaidControl() instanceof PowerControl;
    }

    void onPowerChange(int start, int end) {
        if (start != end && FactionsPlugin.instance().landRaidControl() instanceof PowerControl powerControl) {
            powerControl.onPowerChange(this, start, end);
        }
    }

    /// Gets power without first updating each member's power.
    ///
    /// @return power as of each member's last update
    double storedPowerExact() {
        if (this.permanentPower != null) {
            return this.permanentPower;
        }

        double ret = 0;
        for (FPlayer fplayer : fplayers) {
            // Capped at the member's max, which may have dropped since their power was last updated.
            ret += Math.min(((MemoryFPlayer) fplayer).power, fplayer.powerMax());
        }
        return this.capPower(ret) + this.powerBoost + this.upgradeBoost(Upgrades.POWER_BOOST);
    }

    @Override
    public double powerMaxExact() {
        if (this.permanentPower != null) {
            return this.permanentPower;
        }

        double ret = 0;
        for (FPlayer fplayer : fplayers) {
            ret += fplayer.powerMax();
        }
        return this.capPower(ret) + this.powerBoost + this.upgradeBoost(Upgrades.POWER_BOOST);
    }

    private double capPower(double power) {
        double confMax = Confs.main().factions().landRaidControl().power().getFactionMax();
        if (confMax > 0) {
            return Math.min(power, confMax + this.upgradeBoost(Upgrades.POWER_MAX));
        }
        return power;
    }

    /// Gets how much the max power boost upgrade adds to each member's own max power.
    /// Cached because this is needed for every member each time power is calculated.
    ///
    /// @return boost per member
    double memberPowerMaxBoost() {
        int lvl = this.upgradeLevel(Upgrades.POWER_MAX_BOOST);
        if (lvl < 1) {
            return 0;
        }
        UpgradeSettings settings = Universe.universe().upgradeSettings(Upgrades.POWER_MAX_BOOST);
        MemberPowerMaxBoost cached = this.memberPowerMaxBoost;
        if (cached == null || cached.settings != settings || cached.level != lvl) {
            cached = new MemberPowerMaxBoost(settings, lvl, settings.valueAt(Upgrades.Variables.POSITIVE_INCREASE, lvl).doubleValue());
            this.memberPowerMaxBoost = cached;
        }
        return cached.value;
    }

    private record MemberPowerMaxBoost(UpgradeSettings settings, int level, double value) {
    }

    private double upgradeBoost(Upgrade upgrade) {
        int lvl = this.upgradeLevel(upgrade);
        if (lvl > 0) {
            return Universe.universe().upgradeSettings(upgrade).valueAt(Upgrades.Variables.POSITIVE_INCREASE, lvl).doubleValue();
        }
        return 0;
    }

    @Override
    public @Nullable Integer permanentPower() {
        return this.permanentPower;
    }

    @Override
    public void permanentPower(@Nullable Integer permanentPower) {
        this.permanentPower = permanentPower;
    }

    @Override
    public double powerBoost() {
        return this.powerBoost;
    }

    @Override
    public void powerBoost(double powerBoost) {
        this.powerBoost = powerBoost;
    }

    @Override
    public boolean isPowerFrozen() {
        int freezeSeconds = Confs.main().factions().landRaidControl().power().getPowerFreeze();
        return freezeSeconds != 0 && System.currentTimeMillis() - lastDeath < freezeSeconds * 1000L;
    }

    @Override
    public int tntBank() {
        int level = this.upgradeLevel(Upgrades.TNT_BANK);
        if (level > 0) {
            return this.tntBank;
        }
        return 0;
    }

    @Override
    public int tntBankMax() {
        int level = this.upgradeLevel(Upgrades.TNT_BANK);
        if (level > 0) {
            return Universe.universe().upgradeSettings(Upgrades.TNT_BANK).valueAt(Upgrades.Variables.COUNT, level).intValue();
        }
        return 0;
    }

    @Override
    public void tntBank(int amount) {
        this.tntBank = amount;
    }

    @Override
    public Duration shieldCooldownRemaining() {
        long currentTime = System.currentTimeMillis();
        if (this.shieldCooldownEnd < currentTime) {
            this.shieldCooldownEnd = 0L;
        }
        return this.shieldCooldownEnd == 0L ? Duration.ZERO : Duration.ofMillis(this.shieldCooldownEnd - currentTime);
    }

    @Override
    public Duration shieldRemaining() {
        long currentTime = System.currentTimeMillis();
        if (this.shieldEnd < currentTime) {
            this.shieldEnd = 0L;
        }
        return this.shieldEnd == 0L ? Duration.ZERO : Duration.ofMillis(this.shieldEnd - currentTime);
    }

    @Override
    public void shield(Instant start, Duration duration, Duration cooldown) {
        this.shieldEnd = start.toEpochMilli() + duration.toMillis();
        this.shieldCooldownEnd = this.shieldEnd + cooldown.toMillis();
    }

    @Override
    public @Nullable LocalTime shieldDailyScheduledTime() {
        return this.shieldDailyScheduleTime;
    }

    @Override
    public void shieldDailyScheduledTime(@Nullable LocalTime time) {
        this.shieldDailyScheduleTime = time == null ? null : MiscUtil.floorToHalfHour(time);
    }

    @Override
    public int upgradeLevel(Upgrade upgrade) {
        if (!this.isNormal() || !Universe.universe().isUpgradeEnabled(upgrade)) {
            return 0;
        }
        UpgradeSettings settings = Universe.universe().upgradeSettings(upgrade);
        return Math.min(settings.maxLevel(), this.upgrades.getOrDefault(upgrade.name(), settings.startingLevel()));
    }

    @Override
    public void upgradeLevel(Upgrade upgrade, int level) {
        int newLevel = Math.min(upgrade.maxLevel(), level);
        int oldLevel = this.upgradeLevel(upgrade);
        this.upgrades.put(upgrade.name(), newLevel);
        this.sendRichMessage("<green>Upgraded <upgrade> to level " + newLevel + "!", Placeholder.component("upgrade", upgrade.nameComponent()));
        upgrade.onChange(this, oldLevel, newLevel);
    }

    public void addMember(FPlayer fPlayer) {
        if (this.isNormal()) {
            fplayers.add(fPlayer);
        }
    }

    public void removeMember(FPlayer fPlayer) {
        this.announcements.remove(fPlayer.uniqueId());
        this.fplayers.remove(fPlayer);
    }

    @Override
    public int size() {
        return fplayers.size();
    }

    @Override
    public Set<FPlayer> members() {
        return Set.copyOf(fplayers);
    }

    @Override
    public Set<FPlayer> membersOnline(boolean online) {
        Set<FPlayer> ret = new HashSet<>();
        if (!this.isNormal()) {
            return ret;
        }

        for (FPlayer fplayer : fplayers) {
            if (fplayer.isOnline() == online) {
                ret.add(fplayer);
            }
        }

        return ret;
    }

    @Override
    public Set<FPlayer> membersOnline(boolean online, @Nullable FPlayer viewer) {
        if (viewer == null) {
            return membersOnline(online);
        }
        Set<FPlayer> ret = new HashSet<>();
        if (!this.isNormal()) {
            return ret;
        }

        Player viewerPlayer = viewer.asPlayer();

        for (FPlayer viewed : fplayers) {
            // Add if their online status is what we want
            boolean on = viewed.asPlayer() instanceof Player viewedPlayer && WorldUtil.isEnabled(viewedPlayer) && (viewerPlayer == null || viewerPlayer.canSee(viewedPlayer));
            if (on == online) {
                ret.add(viewed);
            }
        }

        return ret;
    }

    @Override
    public @Nullable FPlayer admin() {
        if (!this.isNormal()) {
            return null;
        }

        for (FPlayer fplayer : fplayers) {
            if (fplayer.role() == Role.ADMIN) {
                return fplayer;
            }
        }
        return null;
    }

    @Override
    public ArrayList<FPlayer> members(Role role) {
        ArrayList<FPlayer> ret = new ArrayList<>();
        if (!this.isNormal()) {
            return ret;
        }

        for (FPlayer fplayer : fplayers) {
            if (fplayer.role() == role) {
                ret.add(fplayer);
            }
        }

        return ret;
    }

    @Override
    public ArrayList<Player> membersOnlineAsPlayers() {
        ArrayList<Player> ret = new ArrayList<>();
        if (this.fplayers.isEmpty()) {
            return ret;
        }

        for (Player player : AbstractFactionsPlugin.instance().getServer().getOnlinePlayers()) {
            FPlayer fplayer = FPlayers.fPlayers().get(player);
            if (fplayer.faction() == this) {
                ret.add(player);
            }
        }

        return ret;
    }

    // slightly faster check than getOnlinePlayers() if you just want to see if
    // there are any players online
    @Override
    public boolean hasMembersOnline() {
        // only real factions can have players online, not safe zone / war zone
        if (this.fplayers.isEmpty()) {
            return false;
        }

        for (Player player : AbstractFactionsPlugin.instance().getServer().getOnlinePlayers()) {
            FPlayer fplayer = FPlayers.fPlayers().get(player);
            if (fplayer.faction() == this) {
                return true;
            }
        }

        // even if all players are technically logged off, maybe someone was on
        // recently enough to not consider them officially offline yet
        return Confs.main().factions().other().getConsiderFactionsReallyOfflineAfterXMinutes() > 0 && System.currentTimeMillis() < lastPlayerLoggedOffTime + (Confs.main().factions().other().getConsiderFactionsReallyOfflineAfterXMinutes() * 60000);
    }

    @Override
    public void trackMemberLoggedOff() {
        if (this.isNormal()) {
            lastPlayerLoggedOffTime = System.currentTimeMillis();
        }
    }

    // used when current leader is about to be removed from the faction;
    // promotes new leader, or disbands faction if no other members left
    @Override
    public void promoteNewLeader() {
        if (!this.isNormal()) {
            return;
        }
        if (this.isPermanent() && Confs.main().factions().specialCase().isPermanentFactionsDisableLeaderPromotion()) {
            return;
        }

        FPlayer oldLeader = this.admin();

        // get list of coleaders, or mods, or list of normal members if there are no moderators
        ArrayList<FPlayer> replacements = this.members(Role.COLEADER);
        if (replacements.isEmpty()) {
            replacements = this.members(Role.MODERATOR);
        }

        if (replacements.isEmpty()) {
            replacements = this.members(Role.NORMAL);
        }

        if (replacements.isEmpty()) {
            replacements = this.members(Role.RECRUIT);
        }

        if (replacements.isEmpty()) { // faction admin  is the only  member; one-man  faction
            if (this.isPermanent()) {
                if (oldLeader != null) {
                    oldLeader.role(Role.NORMAL);
                }
                return;
            }

            // no members left and faction isn't permanent, so disband it
            if (Confs.main().logging().isFactionDisband()) {
                AbstractFactionsPlugin.instance().log("The faction " + this.tag() + " (" + this.id() + ") has been disbanded since it has no members left.");
            }

            for (FPlayer fplayer : FPlayers.fPlayers().online()) {
                fplayer.sendRichMessage(Confs.tl().commands().leave().getDisbanded(),
                        FactionResolver.of(this));
            }

            AbstractFactionsPlugin.instance().getServer().getPluginManager().callEvent(new FactionAutoDisbandEvent(this));

            Factions.factions().remove(this);
        } else { // promote new faction admin
            Bukkit.getServer().getPluginManager().callEvent(new FactionNewAdminEvent(replacements.getFirst(), this));

            if (oldLeader != null) {
                oldLeader.role(Role.COLEADER);
            }
            replacements.getFirst().role(Role.ADMIN);
            this.sendRichMessage(Confs.tl().factionEvents().getNewLeader(),
                    Placeholder.unparsed("old_leader", oldLeader == null ? "" : oldLeader.name()),
                    Placeholder.unparsed("new_leader", replacements.getFirst().name()));
            AbstractFactionsPlugin.instance().log("Faction " + this.tag() + " (" + this.id() + ") admin was removed. Replacement admin: " + replacements.getFirst().name());
        }
    }

    @SuppressWarnings("removal")
    @Override
    public void msgLegacy(String message, Object... args) {
        message = String.format(ChatColor.translateAlternateColorCodes('&', message), args);

        for (FPlayer fplayer : this.members()) {
            if (fplayer.asPlayer() instanceof Player player) {
                player.sendMessage(message);
            }
        }
    }

    public void remove() {
        if (this.removed) {
            return;
        }

        if (Econ.shouldBeUsedWithBanks()) {
            Econ.setBalance(this, 0);
        }

        // Clean the board
        Instances.BOARD.clean(this);

        for (FPlayer fPlayer : fplayers) {
            fPlayer.resetFactionData(true);
        }

        this.removed = true;
        Factions.factions().remove(this);
    }

    @Override
    public Faction.Zones zones() {
        return this.zones;
    }
}
