package dev.kitteh.factions.listener;

import dev.kitteh.factions.FLocation;
import dev.kitteh.factions.Faction;
import dev.kitteh.factions.config.Confs;
import dev.kitteh.factions.permissible.PermissibleActions;
import dev.kitteh.factions.permissible.Relation;
import dev.kitteh.factions.plugin.AbstractFactionsPlugin;
import dev.kitteh.factions.util.WorldUtil;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.PistonMoveReaction;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;

import java.util.List;
import java.util.stream.Stream;

public class ListenPiston implements Listener {
    private final AbstractFactionsPlugin plugin;

    public ListenPiston(AbstractFactionsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockPistonExtend(BlockPistonExtendEvent event) {
        if (!WorldUtil.isEnabled(event.getBlock())) {
            return;
        }

        if (!Confs.main().factions().protection().isPistonProtectionThroughDenyBuild()) {
            return;
        }

        // if the pushed blocks list is empty, no worries
        if (event.getBlocks().isEmpty()) { // This list is generated live, so we bail out of the earlier escapes first
            return;
        }

        if (denyPistonMoveBlocks(event.getBlock(), event.getBlocks(), event.getDirection())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockPistonRetract(BlockPistonRetractEvent event) {
        // if not a sticky piston, retraction should be fine
        if (!event.isSticky()) {
            return;
        }

        if (!WorldUtil.isEnabled(event.getBlock())) {
            return;
        }

        if (!Confs.main().factions().protection().isPistonProtectionThroughDenyBuild()) {
            return;
        }

        List<Block> blocks = event.getBlocks();

        // if the retracted blocks list is empty, no worries
        if (blocks.isEmpty()) {
            return;
        }

        if (denyPistonMoveBlocks(event.getBlock(), blocks, event.getDirection())) {
            event.setCancelled(true);
        }
    }

    private boolean denyPistonMoveBlocks(Block block, List<Block> blocks, BlockFace direction) {
        Faction pistonFaction = new FLocation(block).faction();

        String world = blocks.getFirst().getWorld().getName();
        List<FLocation> locations = blocks.stream()
                .flatMap(b -> b.getPistonMoveReaction() == PistonMoveReaction.BREAK ? Stream.of(b) : Stream.of(b, b.getRelative(direction)))
                .map(Block::getLocation)
                .map(FLocation::new)
                .distinct()
                .toList();

        boolean disableOverall = Confs.main().factions().other().isDisablePistonsInTerritory();
        boolean denyWilderness = Confs.main().factions().protection().isWildernessDenyBuild() && !Confs.main().factions().protection().getWorldsNoWildernessProtection().contains(world);
        boolean denySafezone = Confs.main().factions().protection().isSafeZoneDenyBuild();
        boolean denyWarzone = Confs.main().factions().protection().isWarZoneDenyBuild();

        for (FLocation location : locations) {
            Faction otherFaction = location.faction();
            if (pistonFaction == otherFaction) {
                continue;
            }
            // Check if the piston is moving in a faction's territory. This disables pistons entirely in faction territory.
            if (disableOverall && otherFaction.isNormal()) {
                return true;
            }
            if (otherFaction.isWilderness() && denyWilderness) {
                return true;
            } else if (otherFaction.isSafeZone() && denySafezone) {
                return true;
            } else if (otherFaction.isWarZone() && denyWarzone) {
                return true;
            }
            if (!otherFaction.isNormal()) {
                continue;
            }

            Relation rel = pistonFaction.relationTo(otherFaction);
            if (!otherFaction.hasAccess(rel, PermissibleActions.BUILD, location)) {
                return true;
            }
        }
        return false;
    }
}
