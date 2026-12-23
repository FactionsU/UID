package dev.kitteh.factions.data;

import dev.kitteh.factions.FactionsPlugin;
import dev.kitteh.factions.plugin.AbstractFactionsPlugin;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public class SaveTask implements Runnable {
    private static boolean running = false;

    private final FactionsPlugin plugin;

    public SaveTask(FactionsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        if (!plugin.autoSave() || running) {
            return;
        }
        running = true;
        try {
            AbstractFactionsPlugin.instance().saveAll(false);
        } finally {
            running = false;
        }
    }
}
