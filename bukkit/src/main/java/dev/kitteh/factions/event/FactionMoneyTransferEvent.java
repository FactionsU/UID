package dev.kitteh.factions.event;

import dev.kitteh.factions.Participator;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;

/// Called after money moved between a player and a faction bank, or between two faction banks
/// (deposit, withdraw, send), for logging and bank histories. Fired asynchronously when the transfer
/// ran off the main thread.
@ApiStatus.AvailableSince("4.7.3")
@NullMarked
public class FactionMoneyTransferEvent extends Event {
    private static final HandlerList handlers = new HandlerList();
    private final Participator invoker;
    private final Participator from;
    private final Participator to;
    private final double amount;

    public FactionMoneyTransferEvent(Participator invoker, Participator from, Participator to, double amount) {
        super(!Bukkit.isPrimaryThread());
        this.invoker = invoker;
        this.from = from;
        this.to = to;
        this.amount = amount;
    }

    /// Get who asked for the transfer.
    ///
    /// @return the invoker, usually a player.
    public Participator getInvoker() {
        return this.invoker;
    }

    public Participator getFrom() {
        return this.from;
    }

    public Participator getTo() {
        return this.to;
    }

    /// Get the amount moved.
    ///
    /// @return a positive amount.
    public double getAmount() {
        return this.amount;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
