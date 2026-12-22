package dev.kitteh.factions.listener;

import dev.kitteh.factions.FLocation;
import dev.kitteh.factions.FPlayers;
import dev.kitteh.factions.Faction;
import dev.kitteh.factions.Universe;
import dev.kitteh.factions.permissible.Relation;
import dev.kitteh.factions.plugin.AbstractFactionsPlugin;
import dev.kitteh.factions.upgrade.UpgradeSettings;
import dev.kitteh.factions.upgrade.Upgrades;
import dev.kitteh.factions.util.WorldUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.ChestedHorse;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.SpawnerSpawnEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ListenUpgrade implements Listener {
    private final Set<Block> spawnersToUpdate = new HashSet<>();

    @EventHandler(ignoreCancelled = true)
    public void hunger(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player) || !WorldUtil.isEnabled(player)) {
            return;
        }

        if (event.getFoodLevel() >= player.getFoodLevel()) {
            return;
        }

        Faction faction = FPlayers.fPlayers().get(player).faction();
        if (faction.upgradeLevel(Upgrades.NO_HUNGER) > 0 && new FLocation(player).faction() == faction) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void grow(BlockGrowEvent event) {
        if (!WorldUtil.isEnabled(event.getBlock())) {
            return;
        }

        int level = new FLocation(event.getBlock()).faction().upgradeLevel(Upgrades.GROWTH);
        if (level == 0) {
            return;
        }

        UpgradeSettings settings = Universe.universe().upgradeSettings(Upgrades.GROWTH);

        double chance = settings.valueAt(Upgrades.Variables.CHANCE, level).doubleValue();
        int boost = settings.valueAt(Upgrades.Variables.GROWTH_BOOST, level).intValue();

        if (Math.random() < chance && event.getNewState().getBlockData() instanceof Ageable ageable) {
            ageable.setAge(Math.min(ageable.getAge() + boost, ageable.getMaximumAge()));
            event.getNewState().setBlockData(ageable);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void spawnerRate(SpawnerSpawnEvent event) {
        Block block = event.getSpawner().getBlock();
        if (!WorldUtil.isEnabled(block)) {
            return;
        }

        int lvl = new FLocation(block).faction().upgradeLevel(Upgrades.SPAWNER_RATE);
        if (lvl == 0) {
            return;
        }

        double reduction = Universe.universe().upgradeSettings(Upgrades.SPAWNER_RATE).valueAt(Upgrades.Variables.PERCENT, lvl).doubleValue();
        double multiplier = 1 - Math.clamp(reduction, 0, 1);

        if (!this.spawnersToUpdate.add(block)) {
            return;
        }

        // Wait a tick!
        Bukkit.getScheduler().runTask(AbstractFactionsPlugin.instance(), () -> {
            this.spawnersToUpdate.remove(block);
            if (block.getState() instanceof CreatureSpawner current) {
                current.setDelay(Math.max(1, (int) (current.getDelay() * multiplier)));
                current.update();
            }
        });
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void mobExp(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player || !WorldUtil.isEnabled(entity) || entity.getKiller() == null) {
            return;
        }

        Faction territoryFaction = new FLocation(entity.getEyeLocation()).faction();

        int lvl = territoryFaction.upgradeLevel(Upgrades.MOB_EXP);
        if (lvl == 0 || FPlayers.fPlayers().get(entity.getKiller()).faction() != territoryFaction) {
            return;
        }

        double boost = Universe.universe().upgradeSettings(Upgrades.MOB_EXP).valueAt(Upgrades.Variables.PERCENT, lvl).doubleValue();
        boost = Math.max(0, boost);
        event.setDroppedExp((int) Math.round(event.getDroppedExp() * (1 + boost)));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void mobDrops(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player || !WorldUtil.isEnabled(entity) || entity.getKiller() == null) {
            return;
        }

        Faction territoryFaction = new FLocation(entity.getLocation()).faction();

        int lvl = territoryFaction.upgradeLevel(Upgrades.MOB_DROP);
        if (lvl == 0 || FPlayers.fPlayers().get(entity.getKiller()).faction() != territoryFaction) {
            return;
        }

        UpgradeSettings settings = Universe.universe().upgradeSettings(Upgrades.MOB_DROP);
        double chance = settings.valueAt(Upgrades.Variables.CHANCE, lvl).doubleValue();
        if (Math.random() >= chance) {
            return;
        }
        int multiplier = settings.valueAt(Upgrades.Variables.POSITIVE_INCREASE, lvl).intValue();
        if (multiplier <= 1) {
            return;
        }
        // Don't count carried items
        List<ItemStack> carried = carriedItems(entity);
        List<ItemStack> extra = new ArrayList<>();
        for (ItemStack drop : event.getDrops()) {
            if (drop == null || drop.getType().isAir()) { // Defend against bad plugin choices
                continue;
            }
            int loot = drop.getAmount();
            for (ItemStack carriedItem : carried) {
                if (loot == 0) {
                    break;
                }
                if (carriedItem.getAmount() > 0 && carriedItem.isSimilar(drop)) {
                    int matched = Math.min(loot, carriedItem.getAmount());
                    carriedItem.setAmount(carriedItem.getAmount() - matched);
                    loot -= matched;
                }
            }
            // Bonus goes in new stacks. Never change a drop in place: it can be the same item object as another drop
            // or as the mob's own equipment, so changing it would change those too.
            long bonus = (long) loot * (multiplier - 1);
            int max = drop.getMaxStackSize();
            while (bonus > 0) {
                ItemStack more = drop.clone();
                more.setAmount((int) Math.min(bonus, max));
                extra.add(more);
                bonus -= more.getAmount();
            }
        }
        event.getDrops().addAll(extra);
    }

    private static List<ItemStack> carriedItems(LivingEntity entity) {
        List<ItemStack> carried = new ArrayList<>();
        EntityEquipment equipment = entity.getEquipment();
        if (equipment != null) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (entity instanceof AbstractHorse && (slot == EquipmentSlot.SADDLE || slot == EquipmentSlot.BODY)) {
                    continue; // Already part of the horse's inventory
                }
                ItemStack item;
                try {
                    item = equipment.getItem(slot);
                } catch (IllegalArgumentException e) {
                    continue; // Not for this entity!
                }
                if (item != null && !item.getType().isAir()) {
                    carried.add(item.clone());
                }
            }
        }
        if (entity instanceof InventoryHolder holder) {
            for (ItemStack item : holder.getInventory().getContents()) {
                if (item != null && !item.getType().isAir()) {
                    carried.add(item.clone());
                }
            }
        }
        if (entity instanceof ChestedHorse chested && chested.isCarryingChest()) {
            carried.add(new ItemStack(Material.CHEST)); // Not tracked in normal inventory
        }
        return carried;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void cropYield(BlockDropItemEvent event) {
        if (!(event.getBlockState().getBlockData() instanceof Ageable ageable) || ageable.getAge() < ageable.getMaximumAge()) {
            return;
        }

        if (!WorldUtil.isEnabled(event.getBlock())) {
            return;
        }

        Faction territoryFaction = new FLocation(event.getBlock().getLocation()).faction();

        int lvl = territoryFaction.upgradeLevel(Upgrades.CROP_YIELD);
        if (lvl == 0 || FPlayers.fPlayers().get(event.getPlayer()).faction() != territoryFaction) {
            return;
        }

        UpgradeSettings settings = Universe.universe().upgradeSettings(Upgrades.CROP_YIELD);
        double chance = settings.valueAt(Upgrades.Variables.CHANCE, lvl).doubleValue();
        if (Math.random() >= chance) {
            return;
        }
        int multiplier = settings.valueAt(Upgrades.Variables.POSITIVE_INCREASE, lvl).intValue();
        if (multiplier <= 1) {
            return;
        }
        for (Item item : event.getItems()) {
            ItemStack stack = item.getItemStack();
            int max = stack.getMaxStackSize();
            long total = (long) stack.getAmount() * multiplier;
            if (total <= max) {
                stack.setAmount((int) total);
                item.setItemStack(stack);
                continue;
            }
            stack.setAmount(max);
            item.setItemStack(stack);
            // Adding to the event's item list isn't allowed
            long remaining = total - max;
            while (remaining > 0) {
                ItemStack more = stack.clone();
                more.setAmount((int) Math.min(remaining, max));
                remaining -= more.getAmount();
                item.getWorld().dropItem(item.getLocation(), more, spawned -> spawned.setVelocity(item.getVelocity()));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void armorDurability(PlayerItemDamageEvent event) {
        Player player = event.getPlayer();
        if (!WorldUtil.isEnabled(player) || !this.isArmorOrShieldEquipped(player, event.getItem())) {
            return;
        }

        Faction territoryFaction = new FLocation(player).faction();
        int lvl = territoryFaction.upgradeLevel(Upgrades.ARMOR_DURABILITY);
        if (lvl == 0) {
            return;
        }
        Faction playerFaction = FPlayers.fPlayers().get(player).faction();
        if (playerFaction != territoryFaction && playerFaction.relationTo(territoryFaction) != Relation.ALLY) {
            return;
        }

        double reduction = Universe.universe().upgradeSettings(Upgrades.ARMOR_DURABILITY).valueAt(Upgrades.Variables.PERCENT, lvl).doubleValue();
        reduction = Math.clamp(reduction, 0, 1);

        // Roll per durability amount. Not perfect, but better than infinite durability.
        int damage = 0;
        for (int i = 0; i < event.getDamage(); i++) {
            if (Math.random() >= reduction) {
                damage++;
            }
        }
        event.setDamage(damage);
    }

    private boolean isArmorOrShieldEquipped(Player player, ItemStack item) {
        EntityEquipment equipment = player.getEquipment();
        if (equipment == null) { // Just in case I guess
            return false;
        }

        if (item.equals(equipment.getHelmet())
                || item.equals(equipment.getChestplate())
                || item.equals(equipment.getLeggings())
                || item.equals(equipment.getBoots())) {
            return true;
        }

        return item.getType() == Material.SHIELD
                && (item.equals(equipment.getItemInOffHand()) || item.equals(equipment.getItemInMainHand()));
    }
}
