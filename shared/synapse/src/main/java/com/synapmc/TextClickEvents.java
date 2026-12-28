package com.synapmc;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Reads click metadata from native text JSON without executing the click action. */
public final class TextClickEvents {
    private static final Gson GSON = new Gson();
    private TextClickEvents() {}

    public static List<Map<String, Object>> fromJson(String json) {
        if (json == null || json.isBlank()) return null;
        List<Map<String, Object>> events = new ArrayList<>();
        collect(JsonParser.parseString(json), events);
        return events.isEmpty() ? null : events;
    }

    private static void collect(JsonElement text, List<Map<String, Object>> events) {
        if (text == null || text.isJsonNull() || text.isJsonPrimitive()) return;
        if (text.isJsonArray()) {
            for (JsonElement child : text.getAsJsonArray()) collect(child, events);
            return;
        }
        JsonObject component = text.getAsJsonObject();
        for (String key : new String[] {"click_event", "clickEvent"}) {
            JsonElement value = component.get(key);
            if (value == null || !value.isJsonObject()) continue;
            JsonObject click = value.getAsJsonObject();
            JsonElement action = click.get("action");
            if (action == null || !action.isJsonPrimitive() || !action.getAsJsonPrimitive().isString()) continue;
            Map<String, Object> result = GSON.fromJson(click, new TypeToken<LinkedHashMap<String, Object>>() {}.getType());
            // Older Minecraft uses value for all actions; newer versions use typed fields.
            String payload = switch (action.getAsString()) {
                case "run_command", "suggest_command" -> "command";
                case "open_url" -> "url";
                case "open_file" -> "path";
                case "change_page" -> "page";
                default -> "value";
            };
            if (!payload.equals("value") && result.containsKey(payload)) {
                Object typed = result.remove(payload);
                result.put("value", typed);
            }
            if (payload.equals("page") && result.get("value") != null) {
                Object page = result.get("value");
                if (page instanceof Number number) result.put("value", number.intValue());
                else try { result.put("value", Integer.parseInt(page.toString())); }
                catch (NumberFormatException ignored) { /* Preserve nonnumeric page values. */ }
            }
            events.add(result);
            break;
        }
        // Only visit text components: hover text and custom event payloads can contain
        // unrelated click events that are not part of this message's clickable text.
        for (String key : new String[] {"with", "separator", "extra"}) collect(component.get(key), events);
    }
}
