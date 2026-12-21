package dev.kitteh.factions.command.defaults;

import dev.kitteh.factions.FPlayer;
import dev.kitteh.factions.FPlayers;
import dev.kitteh.factions.Faction;
import dev.kitteh.factions.Factions;
import dev.kitteh.factions.FactionsPlugin;
import dev.kitteh.factions.command.Cloudy;
import dev.kitteh.factions.command.Cmd;
import dev.kitteh.factions.command.Sender;
import dev.kitteh.factions.config.Confs;
import dev.kitteh.factions.event.FPlayerLeaveEvent;
import dev.kitteh.factions.event.FactionDisbandEvent;
import dev.kitteh.factions.integration.Econ;
import dev.kitteh.factions.permissible.PermissibleActions;
import dev.kitteh.factions.plugin.AbstractFactionsPlugin;
import dev.kitteh.factions.tagresolver.FPlayerResolver;
import dev.kitteh.factions.tagresolver.FactionResolver;
import dev.kitteh.factions.util.Permission;
import dev.kitteh.factions.util.TriConsumer;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.incendo.cloud.Command;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.minecraft.extras.MinecraftHelp;

public class CmdDisband implements Cmd {
    @Override
    public TriConsumer<CommandManager<Sender>, Command.Builder<Sender>, MinecraftHelp<Sender>> consumer() {
        return (manager, builder, _) -> {
            var tl = Confs.tl().commands().disband();
            manager.command(
                    builder.literal(tl.getFirstAlias(), tl.getSecondaryAliases())
                            .commandDescription(Cloudy.desc(tl.getDescription()))
                            .permission(builder.commandPermission().and(Cloudy.hasPermission(Permission.DISBAND).and(Cloudy.hasSelfFactionPerms(PermissibleActions.DISBAND))))
                            .handler(this::handle)
            );
        };
    }

    private void handle(CommandContext<Sender> context) {
        FPlayer sender = ((Sender.Player) context.sender()).fPlayer();
        this.doIt(sender, false);
    }

    private void doIt(FPlayer sender, boolean confirmed) {
        var tl = Confs.tl().commands().disband();

        Faction faction = sender.faction();

        if (!faction.isNormal()) {
            sender.sendRichMessage(tl.getDeniedSpecial(), FactionResolver.of(faction));
            return;
        }

        if (!faction.hasAccess(sender, PermissibleActions.DISBAND, sender.lastStoodAt())) {
            sender.sendRichMessage(Confs.tl().protection().denied().getActionGeneric(),
                    FactionResolver.of(faction),
                    Placeholder.unparsed("action", PermissibleActions.DISBAND.shortDescription())
                    );
            return;
        }

        if (faction.isPermanent()) {
            sender.sendRichMessage(tl.getDeniedPermanent(), FactionResolver.of(faction));
            return;
        }

        if (!FactionsPlugin.instance().landRaidControl().canDisbandFaction(faction, sender)) {
            return;
        }

        if (!confirmed) {
            String conf = CmdConfirm.add(sender, s -> this.doIt(s, true));
            sender.sendRichMessage(tl.getConfirm(), FactionResolver.of(faction), Placeholder.unparsed("command", conf));
            return;
        }

        FactionDisbandEvent disbandEvent = new FactionDisbandEvent(sender, faction);
        Bukkit.getServer().getPluginManager().callEvent(disbandEvent);
        if (disbandEvent.isCancelled()) {
            return;
        }

        // Give all the faction's money to the disbander. The disband goes ahead even if this fails.
        // The faction is the invoker: disband authority covers its bank, even without ECONOMY access.
        double amount = Econ.shouldBeUsedWithBanks() ? Econ.getBalance(faction) : 0;
        if (amount > 0.0) {
            String amountString = Econ.moneyString(amount);
            if (Econ.transferMoney(faction, faction, sender, amount, false)) {
                sender.sendRichMessage(tl.getEconHoldings(), Placeholder.unparsed("amount", amountString));
                AbstractFactionsPlugin.instance().log(sender.name() + " has been given bank holdings of " + amountString + " from disbanding " + faction.tag() + ".");
            } else {
                sender.sendRichMessage(tl.getEconTransferFailed(), Placeholder.unparsed("amount", amountString));
                AbstractFactionsPlugin.instance().getLogger().warning("Failed to give " + sender.name() + " bank holdings of " + amountString + " from disbanding " + faction.tag() + " (" + faction.id() + "). The money was lost.");
            }
        }

        // Send FPlayerLeaveEvent for each player in the faction
        for (FPlayer fplayer : faction.members()) {
            Bukkit.getServer().getPluginManager().callEvent(new FPlayerLeaveEvent(fplayer, faction, FPlayerLeaveEvent.Reason.DISBAND));
        }

        // Inform all players
        for (FPlayer fplayer : FPlayers.fPlayers().online()) {
            String message = fplayer.faction() == faction ? tl.getBroadcastYours() : tl.getBroadcastNotYours();
            fplayer.sendRichMessage(message, FactionResolver.of(faction), FPlayerResolver.of("player", sender));
        }
        if (Confs.main().logging().isFactionDisband()) {
            AbstractFactionsPlugin.instance().log("The faction " + faction.tag() + " (" + faction.id() + ") was disbanded by " + sender.name() + ".");
        }

        Factions.factions().remove(faction);
    }
}
