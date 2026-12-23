package dev.kitteh.factions.scoreboard;

import dev.kitteh.factions.FPlayer;
import dev.kitteh.factions.FPlayers;
import dev.kitteh.factions.Faction;
import dev.kitteh.factions.Factions;
import dev.kitteh.factions.config.Confs;
import dev.kitteh.factions.config.file.MainConfig;
import dev.kitteh.factions.plugin.AbstractFactionsPlugin;
import dev.kitteh.factions.tagresolver.FactionResolver;
import dev.kitteh.factions.util.Mini;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

@ApiStatus.Internal
public class FTeamWrapper {
    public static BiConsumer<Team, Component> prefixSetter = (team, component) -> {
        String string = Mini.toLegacy(component);
        if (!string.equals(team.getPrefix())) {
            team.setPrefix(string);
        }
    };
    public static BiConsumer<Team, Component> suffixSetter = (team, component) -> {
        String string = Mini.toLegacy(component);
        if (!string.equals(team.getSuffix())) {
            team.setSuffix(string);
        }
    };
    private static final Map<Faction, FTeamWrapper> wrappers = new HashMap<>();
    private static final List<FScoreboard> tracking = new ArrayList<>();
    private static int factionTeamPtr;
    private static final Set<Faction> updating = new HashSet<>();

    private final Map<FScoreboard, Team> teams = new HashMap<>();
    private final String teamName;
    private final Faction faction;
    private final Set<String> members = new HashSet<>();

    public static void applyUpdatesLater(final Faction faction) {
        if (faction.isWilderness()) {
            return;
        }

        if (!Confs.main().scoreboard().constant().isPrefixes() && !Confs.main().scoreboard().constant().isSuffixes()) {
            return;
        }


        if (updating.add(faction)) {
            new BukkitRunnable() {
                @Override
                public void run() {
                    updating.remove(faction);
                    applyUpdates(faction);
                }
            }.runTask(AbstractFactionsPlugin.instance());
        }
    }

    public static void applyUpdates(Faction faction) {
        if (faction.isWilderness()) {
            return;
        }

        if (!Confs.main().scoreboard().constant().isPrefixes() && !Confs.main().scoreboard().constant().isSuffixes()) {
            return;
        }

        if (updating.contains(faction)) {
            // Faction will be updated soon.
            return;
        }

        FTeamWrapper wrapper = wrappers.get(faction);
        Set<FPlayer> factionMembers = faction.members();

        if (Factions.factions().get(faction.id()) == null) {
            // Faction was disbanded
            if (wrapper != null) {
                wrapper.unregister();
                wrappers.remove(faction);
            }
            return;
        }

        if (wrapper == null) {
            wrapper = new FTeamWrapper(faction);
            wrappers.put(faction, wrapper);
        }

        for (String player : wrapper.getPlayers()) {
            Player plr = Bukkit.getPlayerExact(player);
            if (plr == null || !plr.isOnline() || !factionMembers.contains(FPlayers.fPlayers().get(plr))) {
                // Player is offline or no longer in faction
                wrapper.removePlayer(player);
            }
        }

        for (FPlayer fmember : factionMembers) {
            if (!fmember.isOnline()) {
                continue;
            }

            // Scoreboard might not have player; add him/her
            wrapper.addPlayer(fmember.name());
        }

        wrapper.updatePrefixesAndSuffixes();
    }

    public static void updatePrefixes(Faction faction) {
        if (!wrappers.containsKey(faction)) {
            applyUpdates(faction);
        } else {
            wrappers.get(faction).updatePrefixesAndSuffixes();
        }
    }

    public static void updateAllPrefixes() {
        for (FTeamWrapper wrapper : wrappers.values()) {
            wrapper.updatePrefixesAndSuffixes();
        }
    }

    public static void updatePrefixesSeenByLater(FPlayer viewer) {
        new BukkitRunnable() {
            @Override
            public void run() {
                FScoreboard fboard = FScoreboard.get(viewer);
                if (fboard == null) {
                    return;
                }
                for (FTeamWrapper wrapper : wrappers.values()) {
                    if (wrapper.teams.containsKey(fboard)) {
                        wrapper.updatePrefixAndSuffix(fboard);
                    }
                }
            }
        }.runTask(AbstractFactionsPlugin.instance());
    }

    protected static void track(FScoreboard fboard) {
        tracking.add(fboard);
        for (FTeamWrapper wrapper : wrappers.values()) {
            wrapper.add(fboard);
        }
    }

    protected static void untrack(FScoreboard fboard) {
        tracking.remove(fboard);
        for (FTeamWrapper wrapper : wrappers.values()) {
            wrapper.remove(fboard);
        }
    }


    private FTeamWrapper(Faction faction) {
        this.teamName = "faction_" + (factionTeamPtr++);
        this.faction = faction;

        for (FScoreboard fboard : tracking) {
            add(fboard);
        }
    }

    private void add(FScoreboard fboard) {
        Scoreboard board = fboard.getScoreboard();
        Team team = board.registerNewTeam(teamName);
        teams.put(fboard, team);

        for (String player : getPlayers()) {
            team.addEntry(player);
        }

        updatePrefixAndSuffix(fboard);
    }

    private void remove(FScoreboard fboard) {
        teams.remove(fboard).unregister();
    }

    private void updatePrefixesAndSuffixes() {
        if (Confs.main().scoreboard().constant().isPrefixes() || Confs.main().scoreboard().constant().isSuffixes()) {
            for (FScoreboard fboard : teams.keySet()) {
                updatePrefixAndSuffix(fboard);
            }
        }
    }

    private void updatePrefixAndSuffix(FScoreboard scoreboard) {
        MainConfig.Scoreboard.Constant conf = Confs.main().scoreboard().constant();
        var tl = Confs.tl().scoreboard().constant();
        if (conf.isPrefixes()) {
            prefixSetter.accept(teams.get(scoreboard), Mini.parse(tl.getPrefixTemplate(), scoreboard.getFPlayer(), FactionResolver.of(faction)));
        }
        if (conf.isSuffixes()) {
            suffixSetter.accept(teams.get(scoreboard), Mini.parse(tl.getSuffixTemplate(), scoreboard.getFPlayer(), FactionResolver.of(faction)));
        }
    }

    private void addPlayer(String player) {
        if (members.add(player)) {
            for (Team team : teams.values()) {
                team.addEntry(player);
            }
        }
    }

    private void removePlayer(String player) {
        if (members.remove(player)) {
            for (Team team : teams.values()) {
                team.removeEntry(player);
            }
        }
    }

    private Set<String> getPlayers() {
        return new HashSet<>(this.members);
    }

    private void unregister() {
        for (Team team : teams.values()) {
            team.unregister();
        }
        teams.clear();
    }
}
