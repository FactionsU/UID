package dev.kitteh.factions.command.defaults.admin.force;

import dev.kitteh.factions.FPlayer;
import dev.kitteh.factions.Faction;
import dev.kitteh.factions.command.Cloudy;
import dev.kitteh.factions.command.Cmd;
import dev.kitteh.factions.command.FPlayerParser;
import dev.kitteh.factions.command.Sender;
import dev.kitteh.factions.config.Confs;
import dev.kitteh.factions.event.FPlayerLeaveEvent;
import dev.kitteh.factions.permissible.Role;
import dev.kitteh.factions.plugin.AbstractFactionsPlugin;
import dev.kitteh.factions.tagresolver.FPlayerResolver;
import dev.kitteh.factions.tagresolver.FactionResolver;
import dev.kitteh.factions.util.Permission;
import dev.kitteh.factions.util.TriConsumer;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.incendo.cloud.Command;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.minecraft.extras.MinecraftHelp;

public class CmdForceKick implements Cmd {
    @Override
    public TriConsumer<CommandManager<Sender>, Command.Builder<Sender>, MinecraftHelp<Sender>> consumer() {
        return (manager, builder, _) -> {
            var tl = Confs.tl().commands().kick();
            manager.command(
                    builder.literal("kick")
                            .commandDescription(Cloudy.desc(tl.getDescription()))
                            .permission(builder.commandPermission().and(Cloudy.hasPermission(Permission.KICK_ANY)))
                            .required("target", FPlayerParser.of(FPlayerParser.Include.ALL))
                            .handler(this::handle)
            );
        };
    }

    private void handle(CommandContext<Sender> context) {
        var tl = Confs.tl().commands().kick();
        FPlayer sender = context.sender().fPlayerOrNull();

        FPlayer toKick = context.get("target");

        Faction toKickFaction = toKick.faction();

        if (toKickFaction.isWilderness()) {
            context.sender().sendRichMessage(tl.getNone());
            return;
        }

        // trigger the leave event (cancellable) [reason:kicked]
        FPlayerLeaveEvent event = new FPlayerLeaveEvent(toKick, toKick.faction(), FPlayerLeaveEvent.Reason.ADMIN_KICKED);
        Bukkit.getServer().getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        TagResolver blame = sender == null ? Placeholder.unparsed("player", "A server admin") : FPlayerResolver.of("player", sender);
        toKickFaction.sendRichMessage(tl.getFactionMsg(), blame, Placeholder.unparsed("target", toKick.name()));
        toKick.sendRichMessage(tl.getKicked(), blame, FactionResolver.of(toKickFaction));

        if (Confs.main().logging().isFactionKick()) {
            AbstractFactionsPlugin.instance().log((sender == null ? "A server admin" : sender.name()) + " kicked " + toKick.name() + " from the faction: " + toKickFaction.tag());
        }

        if (toKick.role() == Role.ADMIN) {
            toKickFaction.promoteNewLeader();
        }

        toKickFaction.deInvite(toKick);
        toKick.resetFactionData(true);
    }
}
