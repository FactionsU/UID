package dev.kitteh.factions.data.json;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import dev.kitteh.factions.data.MemoryUniverse;
import dev.kitteh.factions.plugin.AbstractFactionsPlugin;
import org.jspecify.annotations.NullMarked;

import java.nio.file.Files;
import java.nio.file.Path;

@NullMarked
public final class JSONUniverse extends MemoryUniverse {
    private final Path path = AbstractFactionsPlugin.instance().getDataFolder().toPath().resolve("data/universe.json");

    private final Gson gson = AbstractFactionsPlugin.instance().getGsonBuilder(false).setPrettyPrinting().create();

    @Override
    public void forceSave(boolean sync) {
        String data = this.gson.toJson(this.data);
        JsonSaver.write(path, () -> data, sync);
    }

    @Override
    public void loadData() {
        if (!Files.exists(path)) {
            AbstractFactionsPlugin.instance().getLogger().info("No universe to load from disk. Creating new file.");
            forceSave(true);
        }

        try {
            MemoryUniverse.Data loaded = this.gson.fromJson(Files.readString(path), MemoryUniverse.Data.class);
            if (loaded == null) {
                throw new JsonParseException("File is empty");
            }
            this.data = loaded;
        } catch (Exception e) {
            JsonSaver.copyDamaged(path, e);
        }
    }
}
