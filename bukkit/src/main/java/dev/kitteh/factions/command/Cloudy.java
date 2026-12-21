package dev.kitteh.factions.command;

import dev.kitteh.factions.permissible.PermissibleAction;
import dev.kitteh.factions.permissible.Role;
import dev.kitteh.factions.upgrade.Upgrade;
import dev.kitteh.factions.util.Permission;
import org.incendo.cloud.description.Description;
import org.incendo.cloud.permission.PredicatePermission;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;

/// Helper methods for cloud.
@ApiStatus.AvailableSince("4.0.0")
@NullMarked
public final class Cloudy {
    private static final @Nullable Class<?> PAPER_NULL_SENDER;

    static {
        Class<?> clazz;
        try {
            clazz = Class.forName("io.papermc.paper.brigadier.NullCommandSender");
        } catch (ClassNotFoundException e) {
            clazz = null;
        }
        PAPER_NULL_SENDER = clazz;
    }

    /// Paper marks a command node as needing elevated permissions (and clients then ask
    /// players to confirm clicked commands) if its requirement fails for Paper's null
    /// sender. That sender only probes requirements and never runs a command, so player,
    /// faction and role checks let it through. Real senders are checked as usual.
    private static PredicatePermission<Sender> of(Predicate<Sender> predicate) {
        return PredicatePermission.of(s -> isPaperNullSender(s) || predicate.test(s));
    }

    private static boolean isPaperNullSender(Sender sender) {
        return PAPER_NULL_SENDER != null && PAPER_NULL_SENDER.isInstance(sender.sender());
    }

    public static PredicatePermission<Sender> predicate(Predicate<Sender> predicate) {
        return of(predicate);
    }

    public static PredicatePermission<Sender> hasPermission(String permission) {
        return of(s -> s.sender().hasPermission(permission));
    }

    public static PredicatePermission<Sender> hasPermission(Permission permission) {
        return of(s -> s.hasPermission(permission));
    }

    public static PredicatePermission<Sender> isPlayer() {
        return of(Sender::isPlayer);
    }

    public static PredicatePermission<Sender> hasFaction() {
        return of(Sender::hasFaction);
    }

    public static PredicatePermission<Sender> isBypass() {
        return of(Sender::isBypass);
    }

    public static PredicatePermission<Sender> isAtLeastRole(Role role) {
        return of(s -> s.isAtLeastRole(role));
    }

    public static PredicatePermission<Sender> hasSelfFactionPerms(PermissibleAction action) {
        return of(s -> s instanceof Sender.Player player && player.faction().isNormal() && player.faction().hasAccess(player.fPlayer(), action, player.fPlayer().lastStoodAt()));
    }

    @ApiStatus.AvailableSince("4.6.0")
    public static PredicatePermission<Sender> hasUpgrade(Upgrade upgrade) {
        return of(s -> s instanceof Sender.Player player && player.faction().upgradeLevel(upgrade) > 0);
    }

    @ApiStatus.AvailableSince("4.5.0")
    public static Description desc(String text) {
        return Description.of(text);
    }
}
