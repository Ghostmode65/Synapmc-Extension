package com.synapmc;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Reflection shared by the old intermediary and modern unobfuscated APIs. */
public final class ScriptApiAccess {
    private ScriptApiAccess() {}

    public static Object field(Object owner, String... names) {
        if (owner == null) return null;
        for (String name : names) for (Class<?> type = owner.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(owner);
            } catch (NoSuchFieldException ignored) { }
            catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        }
        return null;
    }

    public static Object call(Object owner, String[] names, Object... args) {
        if (owner == null) return null;
        for (String name : names) for (Method method : owner.getClass().getMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount() != args.length) continue;
            try {
                method.setAccessible(true);
                return method.invoke(owner, args);
            } catch (IllegalArgumentException ignored) { }
            catch (InvocationTargetException e) { throw new IllegalStateException(name + " failed", e.getCause()); }
            catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        }
        return null;
    }

    public static Object client() {
        for (String name : new String[]{"net.minecraft.client.Minecraft", "net.minecraft.client.MinecraftClient", "net.minecraft.class_310"}) {
            try {
                Class<?> type = Class.forName(name);
                for (String method : new String[]{"getInstance", "method_1551"}) {
                    try { return type.getMethod(method).invoke(null); }
                    catch (NoSuchMethodException ignored) { }
                }
            } catch (ReflectiveOperationException ignored) { }
        }
        return null;
    }

    public static Object screen() {
        Object client = client();
        Object gui = field(client, "gui");
        Object screen = call(gui, new String[]{"screen"});
        return screen != null ? screen : field(client, "currentScreen", "screen", "field_1755");
    }

    public static Object actionbar() {
        Object hud = field(client(), "gui", "inGameHud", "field_1705");
        Object nested = field(hud, "hud");
        if (nested != null) hud = nested;
        return field(hud, "overlayMessage", "overlayMessageString", "overlayMessageText", "field_2018");
    }

    public static Object wrapText(Object text, Class<?> helper) {
        if (text == null) return null;
        try {
            for (Method method : helper.getMethods())
                if (method.getName().equals("wrap") && method.getParameterCount() == 1 && method.getParameterTypes()[0].isInstance(text))
                    return method.invoke(null, text);
            for (var constructor : helper.getConstructors())
                if (constructor.getParameterCount() == 1 && constructor.getParameterTypes()[0].isInstance(text))
                    return constructor.newInstance(text);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException("Cannot wrap action bar text", e); }
        throw new IllegalStateException("TextHelper factory is unavailable");
    }

    public static boolean isValidCommand(String command) {
        if (command == null || command.isBlank()) return false;
        if (command.startsWith("/")) command = command.substring(1);
        Object network = call(client(), new String[]{"getConnection", "getNetworkHandler", "method_1562"});
        Object dispatcher = call(network, new String[]{"getCommands", "getCommandDispatcher", "method_2886"});
        Object source = call(network, new String[]{"getSuggestionsProvider", "getCommandSource", "method_2875"});
        return validCommand(dispatcher, source, command);
    }

    public static boolean validCommand(Object dispatcher, Object source, String command) {
        if (dispatcher == null || source == null || command == null || command.isBlank()) return false;
        try {
            Object parse = call(dispatcher, new String[]{"parse"}, command, source);
            Object reader = call(parse, new String[]{"getReader"});
            Object context = call(parse, new String[]{"getContext"});
            Object errors = call(parse, new String[]{"getExceptions"});
            while (call(context, new String[]{"getChild"}) != null) context = call(context, new String[]{"getChild"});
            return Boolean.FALSE.equals(call(reader, new String[]{"canRead"}))
                && errors instanceof java.util.Map && ((java.util.Map<?, ?>) errors).isEmpty()
                && call(context, new String[]{"getCommand"}) != null;
        } catch (IllegalStateException e) { return false; }
    }

    public static Object center(Object block, double yOffset) {
        Object position = call(block, new String[]{"toPos3D"});
        Object center = call(position, new String[]{"add"}, 0.5, yOffset, 0.5);
        if (center == null) throw new IllegalStateException("Block position cannot be converted to Pos3D");
        return center;
    }

    /** Reads every supplied value without cycling the live widget or firing callbacks. */
    @SuppressWarnings("unchecked")
    public static Object largestText(Object helper) {
        Object widget = call(helper, new String[]{"getRaw"});
        Object values = field(widget, "values", "valueListSupplier", "field_27966");
        if (values == null) {
            for (Class<?> type = widget.getClass(); type != null && values == null; type = type.getSuperclass()) {
                for (Field field : type.getDeclaredFields()) {
                    if (field.getType().getName().contains("ValueList") || field.getType().getName().contains("class_5676$class_5680")) {
                        try { field.setAccessible(true); values = field.get(widget); }
                        catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
                    }
                }
            }
        }
        Set<Object> choices = new LinkedHashSet<>();
        if (values instanceof List) choices.addAll((List<?>) values);
        else if (values != null) {
            for (Method method : values.getClass().getMethods()) {
                if (method.getParameterCount() == 0 && List.class.isAssignableFrom(method.getReturnType())) {
                    try { method.setAccessible(true); choices.addAll((List<?>) method.invoke(values)); }
                    catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
                }
            }
            // Alternate suppliers capture both lists; inspect them so either mode fits.
            for (Field field : values.getClass().getDeclaredFields()) {
                if (List.class.isAssignableFrom(field.getType())) {
                    try { field.setAccessible(true); choices.addAll((List<?>) field.get(values)); }
                    catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
                }
            }
        }
        if (choices.isEmpty()) choices.add(call(helper, new String[]{"getValue"}));
        Object formatter = call(widget, new String[]{"getValueToText", "getValueStringifier"});
        Object largest = null;
        int width = -1;
        for (Object choice : choices) {
            Object text = call(widget, new String[]{"invokeComposeText", "invokeCreateLabelForValue"}, choice);
            if (text == null && formatter instanceof java.util.function.Function)
                text = ((java.util.function.Function<Object, ?>) formatter).apply(choice);
            if (text == null) throw new IllegalStateException("Cycling button text formatter is unavailable");
            Object font = field(client(), "font", "textRenderer", "field_1772");
            Object measured = call(font, new String[]{"width", "getWidth", "method_27525"}, text);
            if (!(measured instanceof Number)) throw new IllegalStateException("Text width is unavailable");
            if (((Number) measured).intValue() > width) {
                width = ((Number) measured).intValue();
                largest = text;
            }
        }
        return largest;
    }
}
