package dev.kitteh.factions.util.adapter;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import dev.kitteh.factions.Factions;
import dev.kitteh.factions.data.json.JSONFPlayer;
import dev.kitteh.factions.plugin.AbstractFactionsPlugin;

import java.lang.reflect.Type;

public class OldJSONFPlayerDeserializer implements JsonDeserializer<JSONFPlayer> {
    @Override
    public JSONFPlayer deserialize(JsonElement jsonElement, Type type, JsonDeserializationContext jsonDeserializationContext) throws JsonParseException {
        JsonElement factionIdE = jsonElement.getAsJsonObject().remove("factionId");
        int factionId = Factions.ID_WILDERNESS;
        if (factionIdE != null && !factionIdE.isJsonNull()) {
            try {
                factionId = Integer.parseInt(factionIdE.getAsString());
            } catch (NumberFormatException ignored) {
            }
        }
        jsonElement.getAsJsonObject().addProperty("factionId", factionId);
        return AbstractFactionsPlugin.instance().gson().fromJson(jsonElement, JSONFPlayer.class);
    }
}
