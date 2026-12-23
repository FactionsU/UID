package dev.kitteh.factions.command;

import dev.kitteh.factions.FPlayer;
import dev.kitteh.factions.Faction;
import dev.kitteh.factions.Participator;
import dev.kitteh.factions.config.Confs;
import dev.kitteh.factions.integration.Econ;
import dev.kitteh.factions.permissible.PermissibleActions;
import dev.kitteh.factions.permissible.Role;
import dev.kitteh.factions.util.ComponentDispatcher;
import dev.kitteh.factions.util.Mini;
import dev.kitteh.factions.util.Permission;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@ApiStatus.AvailableSince("4.0.0")
@NullMarked
public interface Sender {
    interface Player extends Sender {
        record Impl(CommandSender sender, org.bukkit.entity.Player player, FPlayer fPlayer, Faction faction) implements Player {
        }

        org.bukkit.entity.Player player();

        FPlayer fPlayer();

        Faction faction();

        @Override
        default void sendRichMessage(String miniMessage, TagResolver... resolvers) {
            fPlayer().sendRichMessage(miniMessage, resolvers);
        }

        @Override
        default boolean payForCommand(double cost, String toDoThis, String forDoingThis) {
            if (!Econ.shouldBeUsed() || cost == 0.0) {
                return true;
            }
            FPlayer fPlayer = this.fPlayer();
            if (fPlayer.adminBypass()) {
                return true;
            }

            if (Confs.main().economy().isBankEnabled() && Confs.main().economy().isBankFactionPaysCosts() && fPlayer.hasFaction() && fPlayer.faction().hasAccess(fPlayer, PermissibleActions.ECONOMY, fPlayer.lastStoodAt())) {
                return Econ.modifyMoney(fPlayer.faction(), -cost, toDoThis, forDoingThis);
            } else {
                return Econ.modifyMoney(fPlayer, -cost, toDoThis, forDoingThis);
            }
        }

        @Override
        default boolean canAffordCommand(double cost, String toDoThis) {
            if (!Econ.shouldBeUsed() || cost == 0.0) {
                return true;
            }
            FPlayer fPlayer = this.fPlayer();
            if (fPlayer.adminBypass()) {
                return true;
            }
            if (Confs.main().economy().isBankEnabled() && Confs.main().economy().isBankFactionPaysCosts() && fPlayer.hasFaction() && fPlayer.faction().hasAccess(fPlayer, PermissibleActions.ECONOMY, fPlayer.lastStoodAt())) {
                return Econ.hasAtLeast(fPlayer.faction(), cost, toDoThis);
            } else {
                return Econ.hasAtLeast(fPlayer, cost, toDoThis);
            }
        }

        @Override
        default @Nullable Runnable prepareCommandCharge(double cost, String toDoThis, String forDoingThis) {
            if (!Econ.shouldBeUsed() || cost == 0.0 || this.fPlayer().adminBypass()) {
                return () -> {
                };
            }
            FPlayer fPlayer = this.fPlayer();
            Participator payer = Confs.main().economy().isBankEnabled() && Confs.main().economy().isBankFactionPaysCosts() && fPlayer.hasFaction() && fPlayer.faction().hasAccess(fPlayer, PermissibleActions.ECONOMY, fPlayer.lastStoodAt()) ? fPlayer.faction() : fPlayer;
            if (!Econ.hasAtLeast(payer, cost, toDoThis)) {
                return null;
            }
            return () -> Econ.modifyMoney(payer, -cost, toDoThis, forDoingThis);
        }
    }

    interface Console extends Sender {
        record Impl(CommandSender sender) implements Console {
        }
    }

    CommandSender sender();

    default @Nullable FPlayer fPlayerOrNull() {
        return this instanceof Player p ? p.fPlayer() : null;
    }

    default boolean hasPermission(Permission perm) {
        return perm.has(sender());
    }

    default boolean isPlayer() {
        return this instanceof Player;
    }

    default boolean hasFaction() {
        return this instanceof Player player && player.faction().isNormal();
    }

    default boolean isBypass() {
        return this instanceof Console || this instanceof Player player && player.fPlayer().adminBypass();
    }

    default boolean isAtLeastRole(Role role) {
        return this instanceof Player player && player.faction().isNormal() && player.fPlayer().role().isAtLeast(role);
    }

    default void sendMessage(ComponentLike component) {
        ComponentDispatcher.send(sender(), component);
    }

    default void sendRichMessage(String miniMessage, TagResolver... resolvers) {
        this.sendMessage(Mini.parse(miniMessage, resolvers));
    }

    default boolean canAffordCommand(double cost, String toDoThis) {
        return true;
    }

    default boolean payForCommand(double cost, String toDoThis, String forDoingThis) {
        return true;
    }

    /// Decides who pays for a command that is only charged once it has succeeded.
    ///
    /// @return an action that charges the payer, or null if they can't afford it
    @ApiStatus.Internal
    default @Nullable Runnable prepareCommandCharge(double cost, String toDoThis, String forDoingThis) {
        return () -> {
        };
    }

}
