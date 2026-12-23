package dev.kitteh.factions.plugin;

import dev.kitteh.factions.FPlayer;
import dev.kitteh.factions.FPlayers;
import dev.kitteh.factions.Faction;
import dev.kitteh.factions.command.Cmd;
import dev.kitteh.factions.command.Sender;
import dev.kitteh.factions.command.paper.CmdAdminUpgrades;
import dev.kitteh.factions.command.paper.CmdSetDues;
import dev.kitteh.factions.command.paper.CmdShield;
import dev.kitteh.factions.command.paper.CmdUpgrades;
import dev.kitteh.factions.command.paper.CmdVersion;
import dev.kitteh.factions.command.paper.CmdWarp;
import dev.kitteh.factions.listener.ListenPaperBeacon;
import dev.kitteh.factions.listener.ListenPaperChat;
import dev.kitteh.factions.listener.ListenTiming;
import dev.kitteh.factions.scoreboard.BufferedObjective;
import dev.kitteh.factions.scoreboard.FTeamWrapper;
import dev.kitteh.factions.util.ComponentDispatcher;
import dev.kitteh.factions.util.SmokeUtil;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.title.Title;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.SenderMapper;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.paper.PaperCommandManager;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class FactionsPluginPaper extends AbstractFactionsPlugin {
    @Override
    protected String pluginType() {
        return "fully-featured Paper";
    }

    @Override
    public void onPluginLoad() {
        ComponentDispatcher.setSenders(
                (commandSender, component) -> commandSender.sendMessage(component),
                (commandSender, component) -> commandSender.sendActionBar(component),
                (player, title, subtitle, fadeIn, stay, fadeOut) ->
                        player.showTitle(Title.title(title.asComponent(), subtitle.asComponent(), fadeIn, stay, fadeOut))
        );

        BufferedObjective.objectiveConsumer = objective -> objective.numberFormat(NumberFormat.blank());
        BufferedObjective.titleConsumer = Objective::displayName;
        BufferedObjective.scoreFunction = (objective, component, lineNum) -> {
            Score score = objective.getScore("line" + lineNum);
            score.customName(component);
            return score;
        };
        FTeamWrapper.prefixSetter = (team, component) -> {
            if (!component.equals(team.prefix())) {
                team.prefix(component);
            }
        };
        FTeamWrapper.suffixSetter = (team, component) -> {
            if (!component.equals(team.suffix())) {
                team.suffix(component);
            }
        };
        SmokeUtil.smokeConsumer = (location, direction) -> location.getWorld().playEffect(location, Effect.SMOKE_SHOOT, direction);
    }

    private interface PaperSender extends Sender {
        record PlayerImpl(CommandSourceStack commandSourceStack, CommandSender sender, org.bukkit.entity.Player player, FPlayer fPlayer, Faction faction) implements Sender.Player, PaperSender {
        }

        record ConsoleImpl(CommandSourceStack commandSourceStack, CommandSender sender) implements Sender.Console, PaperSender {
        }

        CommandSourceStack commandSourceStack();
    }

    @Override
    public void addCommands(BiConsumer<String, Cmd> reg, BiConsumer<String, Cmd> regAdmin, Consumer<Supplier<CommandManager<Sender>>> commandManager) {
        reg.accept("upgrades", new CmdUpgrades());
        reg.accept("warp", new CmdWarp());
        reg.accept("shield", new CmdShield());
        reg.accept("version", new CmdVersion());
        regAdmin.accept("upgrades", new CmdAdminUpgrades());
        commandManager.accept(() ->
                PaperCommandManager.<Sender>builder(SenderMapper.create(
                                css -> {
                                    if (css.getSender() instanceof Player player) {
                                        FPlayer fp = FPlayers.fPlayers().get(player);
                                        return new PaperSender.PlayerImpl(css, player, player, fp, fp.faction());
                                    } else {
                                        return new PaperSender.ConsoleImpl(css, css.getSender());
                                    }
                                },
                                sender -> ((PaperSender) sender).commandSourceStack()
                        )).executionCoordinator(ExecutionCoordinator.simpleCoordinator())
                        .buildOnEnable(FactionsPluginPaper.this));

    }

    @Override
    public Cmd setDuesCommand() {
        return new CmdSetDues();
    }

    @Override
    protected void registerServerSpecificEvents() {
        this.getServer().getPluginManager().registerEvents(new ListenPaperChat(), this);
        this.getServer().getPluginManager().registerEvents(new ListenPaperBeacon(), this);

        ListenTiming listenTiming = new ListenTiming();
        listenTiming.start();
        this.getServer().getPluginManager().registerEvents(listenTiming, this);
    }

    @Override
    public CompletableFuture<Boolean> teleport(Player player, Location location) {
        return player.teleportAsync(location, PlayerTeleportEvent.TeleportCause.PLUGIN);
    }

    @Override
    protected String getPluginName() {
        return this.getPluginMeta().getName();
    }

    @Override
    public double averageTickTimeMillis() {
        return this.getServer().getAverageTickTime();
    }
}
