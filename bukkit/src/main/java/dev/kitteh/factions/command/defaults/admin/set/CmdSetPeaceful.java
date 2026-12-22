package dev.kitteh.factions.command.defaults.admin.set;

import dev.kitteh.factions.FPlayer;
import dev.kitteh.factions.FPlayers;
import dev.kitteh.factions.Faction;
import dev.kitteh.factions.command.Cloudy;
import dev.kitteh.factions.command.Cmd;
import dev.kitteh.factions.command.FactionParser;
import dev.kitteh.factions.command.Sender;
import dev.kitteh.factions.config.Confs;
import dev.kitteh.factions.scoreboard.FTeamWrapper;
import dev.kitteh.factions.tagresolver.FactionResolver;
import dev.kitteh.factions.util.Permission;
import dev.kitteh.factions.util.TriConsumer;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.incendo.cloud.Command;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.minecraft.extras.MinecraftHelp;

public class CmdSetPeaceful implements Cmd {
    @Override
    public TriConsumer<CommandManager<Sender>, Command.Builder<Sender>, MinecraftHelp<Sender>> consumer() {
        return (manager, builder, _) -> {
            var tl = Confs.tl().commands().admin().set().peaceful();
            manager.command(
                    builder.literal(tl.getFirstAlias(), tl.getSecondaryAliases())
                            .commandDescription(Cloudy.desc(tl.getDescription()))
                            .permission(builder.commandPermission().and(Cloudy.hasPermission(Permission.SET_PEACEFUL)))
                            .required("faction", FactionParser.of(FactionParser.Include.SELF))
                            .handler(this::handle)
            );
        };
    }

    private void handle(CommandContext<Sender> context) {
        var tl = Confs.tl().commands().admin().set().peaceful();
        Faction faction = context.get("faction");
        FPlayer fPlayer = context.sender().fPlayerOrNull();

        String change;
        if (faction.isPeaceful()) {
            change = tl.getRevoke();
            faction.peaceful(false);
        } else {
            change = tl.getGrant();
            faction.peaceful(true);
        }
        FTeamWrapper.updateAllPrefixes();

        TagResolver blame = Placeholder.unparsed("player", fPlayer == null ? "A server admin" : fPlayer.name());
        for (FPlayer fplayer : FPlayers.fPlayers().online()) {
            if (fplayer.faction() == faction) {
                fplayer.sendRichMessage(tl.getYours(), blame, Placeholder.parsed("change", change));
            } else {
                fplayer.sendRichMessage(tl.getOther(), blame, Placeholder.parsed("change", change), FactionResolver.of(faction));
            }
        }
    }
}
