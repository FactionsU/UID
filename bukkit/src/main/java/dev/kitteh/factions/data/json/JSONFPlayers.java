package dev.kitteh.factions.data.json;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import dev.kitteh.factions.FPlayer;
import dev.kitteh.factions.config.Confs;
import dev.kitteh.factions.data.MemoryFPlayer;
import dev.kitteh.factions.data.MemoryFPlayers;
import dev.kitteh.factions.plugin.AbstractFactionsPlugin;
import dev.kitteh.factions.util.adapter.OldJSONFPlayerDeserializer;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@NullMarked
public final class JSONFPlayers extends MemoryFPlayers {
    private final Path playersPath = AbstractFactionsPlugin.instance().getDataFolder().toPath().resolve("data/players.json");

    public JSONFPlayers() {
        if (AbstractFactionsPlugin.instance().getServerUUID() == null) {
            AbstractFactionsPlugin.instance().grumpException(new RuntimeException());
        }
    }

    @Override
    public void forceSave(boolean sync) {
        final List<JSONFPlayer> entitiesThatShouldBeSaved = new ArrayList<>();
        boolean saveAll = Confs.main().data().json().isSaveAllPlayers();
        for (FPlayer entity : this.fPlayers.values()) {
            if (saveAll || ((MemoryFPlayer) entity).shouldBeSaved()) {
                entitiesThatShouldBeSaved.add((JSONFPlayer) entity);
            }
        }

        String json = AbstractFactionsPlugin.instance().gson().toJson(entitiesThatShouldBeSaved);
        JsonSaver.write(playersPath, () -> json, sync);
    }

    @Override
    public int load() {
        List<JSONFPlayer> fplayers = null;
        try {
            fplayers = this.loadCore();
        } catch (Exception e) {
            JsonSaver.copyDamaged(playersPath, e);
        }
        if (fplayers == null) {
            return 0;
        }
        this.fPlayers.clear();
        fplayers.forEach(fp -> this.fPlayers.put(fp.uniqueId(), fp));
        return fPlayers.size();
    }

    private @Nullable List<JSONFPlayer> loadCore() throws IOException {
        if (!Files.exists(playersPath)) {
            return null;
        }

        String content = Files.readString(playersPath);
        if (content.trim().startsWith("{")) { // Is this the old map format?
            Gson gson = AbstractFactionsPlugin.instance().getGsonBuilder(false)
                    .registerTypeAdapter(JSONFPlayer.class, new OldJSONFPlayerDeserializer())
                    .create();

            Map<String, JSONFPlayer> map = gson.fromJson(content, new TypeToken<Map<String, JSONFPlayer>>() {
            }.getType());
            return new ArrayList<>(map.values());
        } else { // Or is this the new list format?
            List<JSONFPlayer> list = AbstractFactionsPlugin.instance().gson().fromJson(content, new TypeToken<List<JSONFPlayer>>() {
            }.getType());
            if (list == null) {
                throw new JsonParseException("File is empty");
            }
            return list;
        }
    }

    @Override
    public FPlayer constructNewFPlayer(UUID id) {
        FPlayer fp = new JSONFPlayer(Objects.requireNonNull(id));
        if (fp.asPlayer() instanceof Player player) {
            player.updateCommands();
        }
        return fp;
    }

    @Override
    public void removePlayer(FPlayer fPlayer) {
        this.fPlayers.remove(fPlayer.uniqueId());
    }
}
