package com.synapmc;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;

/** Reads only the game's built-in data pack. Never touches the server's recipe book or manager. */
public final class VanillaRecipes {
    private VanillaRecipes() {}
    private static Object cachedPack;
    private static Map<String, JsonObject> cachedJson;

    public static List<?> recipes(String core) {
        Object registries = registries();
        if (registries == null) return List.of();
        List<Object> result = new ArrayList<>();
        for (var json : resources().entrySet()) result.add(wrap(core, json.getKey(), json.getValue(), registries));
        return result;
    }

    public static Object recipe(String core, String id) {
        if (id == null || !id.matches("[a-z0-9_.-]+:[a-z0-9/._-]+"))
            throw new IllegalArgumentException("Recipe ID must be namespaced, for example minecraft:oak_planks");
        Object registries = registries();
        if (registries == null) return null;
        JsonObject json = resources().get(id);
        return json == null ? null : wrap(core, id, json, registries);
    }

    private static Object registries() {
        Object connection = ScriptApiAccess.call(ScriptApiAccess.client(), new String[]{"getConnection", "getNetworkHandler", "method_1562"});
        return ScriptApiAccess.call(connection, new String[]{"registryAccess", "getRegistryManager", "method_29091"});
    }

    private static synchronized Map<String, JsonObject> resources() {
        Object pack = ScriptApiAccess.call(ScriptApiAccess.client(), new String[]{"getVanillaPackResources", "getDefaultResourcePack", "method_45573"});
        if (pack == null) pack = ScriptApiAccess.field(ScriptApiAccess.client(), "defaultResourcePack", "field_40380");
        if (pack == null) throw new IllegalStateException("The built-in Minecraft data pack is unavailable");
        if (cachedPack == pack && cachedJson != null) return cachedJson;
        Map<String, JsonObject> json = new TreeMap<>();
        try {
            Method list = null;
            for (Method method : pack.getClass().getMethods())
                if (List.of("listResources", "findResources", "method_14408").contains(method.getName()) && method.getParameterCount() == 4) { list = method; break; }
            if (list == null) throw new IllegalStateException("Built-in resource listing is unavailable");
            Object serverData = staticField(list.getParameterTypes()[0], "SERVER_DATA", "field_14190");
            Class<?> visitor = list.getParameterTypes()[3];
            Object callback = Proxy.newProxyInstance(visitor.getClassLoader(), new Class<?>[]{visitor}, (proxy, method, args) -> {
                if (method.getDeclaringClass() == Object.class) return switch (method.getName()) {
                    case "toString" -> "SynapMc vanilla recipes";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                };
                String resource = args[0].toString();
                String prefix = resource.startsWith("minecraft:recipes/") ? "minecraft:recipes/" : "minecraft:recipe/";
                if (!resource.startsWith(prefix) || !resource.endsWith(".json")) return null;
                Object opened = ScriptApiAccess.call(args[1], new String[]{"get"});
                try (InputStream stream = (InputStream) opened;
                     InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                    json.put("minecraft:" + resource.substring(prefix.length(), resource.length() - 5), JsonParser.parseReader(reader).getAsJsonObject());
                }
                return null;
            });
            // Minecraft 1.21 renamed data/minecraft/recipes to data/minecraft/recipe.
            list.invoke(pack, serverData, "minecraft", "recipes", callback);
            list.invoke(pack, serverData, "minecraft", "recipe", callback);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException("Cannot read built-in vanilla recipes", e); }
        if (json.isEmpty()) throw new IllegalStateException("The built-in Minecraft pack contains no recipe data");
        cachedPack = pack;
        cachedJson = java.util.Collections.unmodifiableMap(json);
        return json;
    }

    private static Object wrap(String core, String id, JsonObject json, Object registries) {
        try {
            Class<?> helper = find(core + ".client.api.helpers.inventory.RecipeHelper", core + ".client.api.helpers.RecipeHelper", core + ".client.api.helper.inventory.RecipeHelper");
            Object decoded = decode(id, json, registries);
            Object result = null;
            for (Constructor<?> constructor : helper.getConstructors())
                if (constructor.getParameterCount() == 2 && constructor.getParameterTypes()[1] == int.class) {
                    result = constructor.newInstance(null, -1);
                    break;
                }
            if (!(result instanceof VanillaRecipeAccess)) throw new IllegalStateException("Native RecipeHelper vanilla support was not applied");
            ((VanillaRecipeAccess) result).synapmc$setVanillaRecipe(new Entry(id, json, decoded, registries, helper));
            return result;
        } catch (ReflectiveOperationException e) { throw new IllegalStateException("Cannot create vanilla RecipeHelper for " + id, e); }
    }

    public static Object decode(String id, JsonObject json, Object registries) {
        try {
            Class<?> recipe = find("net.minecraft.world.item.crafting.Recipe", "net.minecraft.recipe.Recipe", "net.minecraft.class_1860");
            Object codec = staticField(recipe, "CODEC", "field_47319");
            if (codec != null) {
                Object jsonOps = staticField(find("com.mojang.serialization.JsonOps"), "INSTANCE");
                Object ops = ScriptApiAccess.call(registries, new String[]{"createSerializationContext", "getOps", "method_57093"}, jsonOps);
                Object parsed = ScriptApiAccess.call(codec, new String[]{"parse"}, ops == null ? jsonOps : ops, json);
                Object value = ScriptApiAccess.call(parsed, new String[]{"result"});
                if (value instanceof Optional && ((Optional<?>) value).isPresent()) return ((Optional<?>) value).get();
                throw new IllegalStateException("Cannot decode vanilla recipe " + id + ": " + parsed);
            }
            // Before recipe codecs (including 1.19 and 1.20.1), the manager has a static JSON decoder.
            Class<?> manager = find("net.minecraft.recipe.RecipeManager", "net.minecraft.class_1863");
            Object identifier = identifier(id);
            for (Method method : manager.getDeclaredMethods()) {
                if (!Modifier.isStatic(method.getModifiers()) || !List.of("fromJson", "deserialize", "method_17720").contains(method.getName())) continue;
                method.setAccessible(true);
                if (method.getParameterCount() == 2) return unwrap(method.invoke(null, identifier, json));
                if (method.getParameterCount() == 3) return unwrap(method.invoke(null, identifier, json, registries));
            }
            throw new IllegalStateException("Native recipe decoder is unavailable");
        } catch (ReflectiveOperationException e) { throw new IllegalStateException("Cannot decode vanilla recipe " + id, e); }
    }

    private static Object unwrap(Object recipe) {
        Object value = ScriptApiAccess.call(recipe, new String[]{"value", "comp_1933"});
        return value == null ? recipe : value;
    }

    private static Object identifier(String id) throws ReflectiveOperationException {
        Class<?> type = find("net.minecraft.resources.Identifier", "net.minecraft.util.Identifier", "net.minecraft.class_2960");
        for (String name : new String[]{"parse", "of", "method_60654"}) {
            try { return type.getMethod(name, String.class).invoke(null, id); }
            catch (NoSuchMethodException ignored) {}
        }
        return type.getConstructor(String.class).newInstance(id);
    }

    private static Object staticField(Class<?> type, String... names) throws ReflectiveOperationException {
        for (String name : names) {
            try { Field field = type.getDeclaredField(name); field.setAccessible(true); return field.get(null); }
            catch (NoSuchFieldException ignored) {}
        }
        return null;
    }

    private static Class<?> find(String... names) throws ClassNotFoundException {
        for (String name : names) try { return Class.forName(name); } catch (ClassNotFoundException ignored) {}
        throw new ClassNotFoundException(String.join(" or ", names));
    }

    /** Backing data is attached to a real native RecipeHelper, with no server network ID. */
    public static final class Entry {
        private final String id;
        private final JsonObject json;
        private final Object recipe, registries;
        private final Class<?> stackHelper;
        Entry(String id, JsonObject json, Object recipe, Object registries, Class<?> helper) throws ClassNotFoundException {
            this.id = id; this.json = json; this.recipe = recipe; this.registries = registries;
            stackHelper = Class.forName(helper.getPackageName() + ".ItemStackHelper");
        }
        public String getId() { return id; }
        public String getGroup() { return json.has("group") ? json.get("group").getAsString() : ""; }
        public String getType() {
            Object type = ScriptApiAccess.call(recipe, new String[]{"getType", "method_17716"});
            if (type == null) throw new IllegalStateException("Recipe type is unavailable");
            String name = type.toString();
            return name.indexOf(':') < 0 ? "minecraft:" + name : name;
        }
        @Override public String toString() { return "RecipeHelper:{\"id\": \"" + id + "\", \"vanilla\": true}"; }

        public List<List<Object>> getIngredients() {
            Object placement = ScriptApiAccess.call(recipe, new String[]{"placementInfo", "getIngredientPlacement", "method_61671"});
            Object ingredients;
            if (placement != null) {
                ingredients = ScriptApiAccess.call(placement, new String[]{"ingredients", "getIngredients", "method_64675"});
                Object slots = ScriptApiAccess.call(placement, new String[]{"slotsToIngredientIndex", "getPlacementSlots", "method_65800"});
                if (ingredients instanceof List && slots instanceof Iterable) {
                    List<Object> expanded = new ArrayList<>();
                    for (Object slot : (Iterable<?>) slots) {
                        int index = ((Number) slot).intValue();
                        if (index >= 0) expanded.add(((List<?>) ingredients).get(index));
                    }
                    ingredients = expanded;
                }
            } else ingredients = ScriptApiAccess.call(recipe, new String[]{"getIngredients", "method_8117"});
            List<List<Object>> result = new ArrayList<>();
            if (!(ingredients instanceof Iterable)) return result;
            for (Object ingredient : (Iterable<?>) ingredients) {
                List<Object> options = new ArrayList<>();
                Object items = ScriptApiAccess.call(ingredient, new String[]{"getMatchingStacks", "items", "getMatchingItems", "method_8105"});
                if (items instanceof Stream) {
                    try (Stream<?> stream = (Stream<?>) items) { stream.forEach(item -> options.add(wrapStack(newStack(item)))); }
                } else if (items != null && items.getClass().isArray()) {
                    for (int i = 0; i < Array.getLength(items); i++) options.add(wrapStack(Array.get(items, i)));
                }
                result.add(options);
            }
            return result;
        }

        public Object getOutput() {
            Object stack = ScriptApiAccess.call(recipe, new String[]{"getResult", "getResultItem", "method_8110"}, registries);
            if (stack == null) stack = ScriptApiAccess.call(recipe, new String[]{"getResult", "getResultItem", "method_8110"});
            if (stack == null) {
                Object displays = ScriptApiAccess.call(recipe, new String[]{"display", "getDisplays", "method_64664"});
                if (displays instanceof List && !((List<?>) displays).isEmpty()) {
                    Object display = ((List<?>) displays).get(0);
                    Object result = ScriptApiAccess.call(display, new String[]{"result", "comp_3258"});
                    Object world = ScriptApiAccess.field(ScriptApiAccess.client(), "level", "world", "field_1687");
                    try {
                        Class<?> context = find("net.minecraft.world.item.crafting.display.SlotDisplayContext", "net.minecraft.recipe.display.SlotDisplayContexts", "net.minecraft.class_10363");
                        Object parameters = null;
                        for (Method method : context.getMethods())
                            if (List.of("fromLevel", "createParameters", "method_65008").contains(method.getName()) && method.getParameterCount() == 1) parameters = method.invoke(null, world);
                        stack = ScriptApiAccess.call(result, new String[]{"resolveForFirstStack", "getFirst", "method_64742"}, parameters);
                    } catch (ReflectiveOperationException e) { throw new IllegalStateException("Cannot resolve recipe output", e); }
                }
            }
            if (stack == null) {
                try { stack = staticField(find("net.minecraft.world.item.ItemStack", "net.minecraft.item.ItemStack", "net.minecraft.class_1799"), "EMPTY", "field_8037"); }
                catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
            }
            return wrapStack(stack);
        }

        private Object newStack(Object item) {
            try {
                Class<?> stack = find("net.minecraft.world.item.ItemStack", "net.minecraft.item.ItemStack", "net.minecraft.class_1799");
                for (Constructor<?> constructor : stack.getConstructors())
                    if (constructor.getParameterCount() == 1 && constructor.getParameterTypes()[0].isInstance(item)) return constructor.newInstance(item);
                throw new IllegalStateException("ItemStack constructor is unavailable");
            } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        }
        private Object wrapStack(Object stack) {
            try {
                for (Constructor<?> constructor : stackHelper.getConstructors())
                    if (constructor.getParameterCount() == 1 && constructor.getParameterTypes()[0].isInstance(stack)) return constructor.newInstance(stack);
                throw new IllegalStateException("ItemStackHelper constructor is unavailable");
            } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        }
    }

    public static void checkCraft(Object helper) {
        if (helper instanceof VanillaRecipeAccess && ((VanillaRecipeAccess) helper).synapmc$getVanillaRecipe() != null)
            throw new UnsupportedOperationException("Vanilla recipe helpers are read-only; use server-provided recipes to craft");
    }
}
