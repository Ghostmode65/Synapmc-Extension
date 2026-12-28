package com.synapmc;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Searches the visible inventory slots using item metadata. */
public final class InventorySearch {
    private final Object inventory;
    public InventorySearch(Object inventory) { this.inventory = inventory; }

    public List<Integer> lore(String text) { return find(inventory, Map.of("lore", text)); }
    public List<Integer> lore(List<String> text) { return find(inventory, Map.of("lore", text)); }
    public List<Integer> lore(String text, int line) { return findLore(text, line); }
    public List<Integer> lore(List<String> text, int line) { return findLore(text, line); }

    private List<Integer> findLore(Object text, int line) {
        if (line < 0) throw new IllegalArgumentException("Lore line must be zero or greater");
        return find(inventory, Map.of("lore", text), line);
    }

    public static List<Integer> find(Object inventory, Map<String, ?> filters) {
        return find(inventory, filters, null);
    }

    private static List<Integer> find(Object inventory, Map<String, ?> filters, Integer loreLine) {
        List<Integer> slots = new ArrayList<>();
        Number total = (Number) ScriptApiAccess.call(inventory, new String[]{"getTotalSlots"});
        for (int i = 0; i < total.intValue(); i++) {
            Object item = ScriptApiAccess.call(inventory, new String[]{"getSlot"}, i);
            if (item == null || Boolean.TRUE.equals(ScriptApiAccess.call(item, new String[]{"isEmpty"}))) continue;
            Object name = ScriptApiAccess.call(item, new String[]{"getName"});
            Object id = ScriptApiAccess.call(item, new String[]{"getItemId", "getItemID"});
            if (!matches(filters.get("name"), List.of(string(name))) ||
                !matches(filters.containsKey("ID") ? filters.get("ID") : filters.get("id"), List.of(string(id))) ||
                (filters.get("lore") != null && !matchesLore(filters.get("lore"), lore(item), loreLine))) continue;
            slots.add(i);
        }
        return slots;
    }

    private static boolean matchesLore(Object filter, List<String> lines, Integer line) {
        if (line == null) return matches(filter, lines);
        return line < lines.size() && matches(filter, List.of(lines.get(line)));
    }

    private static boolean matches(Object filter, List<String> values) {
        if (filter == null) return true;
        Iterable<?> choices = filter instanceof Iterable<?> ? (Iterable<?>) filter : List.of(filter);
        for (Object choice : choices) for (String value : values)
            if (value.contains(string(choice))) return true;
        return false;
    }

    private static String string(Object value) {
        Object plain = ScriptApiAccess.call(value, new String[]{"getString"});
        return plain == null ? String.valueOf(value) : plain.toString();
    }

    private static List<String> lore(Object item) {
        Object modern = ScriptApiAccess.call(item, new String[]{"getLore"});
        List<String> lines = new ArrayList<>();
        if (modern instanceof Iterable<?>) {
            for (Object line : (Iterable<?>) modern) lines.add(string(line));
            return lines;
        }
        Object nbt = ScriptApiAccess.call(item, new String[]{"getNBT"});
        if (!Boolean.TRUE.equals(ScriptApiAccess.call(nbt, new String[]{"isCompound"}))) return lines;
        Object compound = ScriptApiAccess.call(nbt, new String[]{"asCompoundHelper"});
        Object display = ScriptApiAccess.call(compound, new String[]{"get"}, "display");
        if (!Boolean.TRUE.equals(ScriptApiAccess.call(display, new String[]{"isCompound"}))) return lines;
        display = ScriptApiAccess.call(display, new String[]{"asCompoundHelper"});
        Object list = ScriptApiAccess.call(display, new String[]{"get"}, "Lore");
        if (!Boolean.TRUE.equals(ScriptApiAccess.call(list, new String[]{"isList"}))) return lines;
        list = ScriptApiAccess.call(list, new String[]{"asListHelper"});
        Object size = ScriptApiAccess.call(list, new String[]{"length"});
        if (!(size instanceof Number)) return lines;
        for (int i = 0; i < ((Number) size).intValue(); i++) {
            Object entry = ScriptApiAccess.call(list, new String[]{"get"}, i);
            Object value = ScriptApiAccess.call(entry, new String[]{"asString"});
            if (value == null) continue;
            try { lines.add(jsonText(JsonParser.parseString(value.toString()))); }
            catch (RuntimeException ignored) { lines.add(value.toString()); }
        }
        return lines;
    }

    private static String jsonText(JsonElement json) {
        if (json == null || json.isJsonNull()) return "";
        if (json.isJsonPrimitive()) return json.getAsString();
        StringBuilder text = new StringBuilder();
        if (json.isJsonArray()) for (JsonElement child : json.getAsJsonArray()) text.append(jsonText(child));
        else {
            var object = json.getAsJsonObject();
            if (object.has("text")) text.append(jsonText(object.get("text")));
            if (object.has("extra")) text.append(jsonText(object.get("extra")));
        }
        return text.toString();
    }
}
