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

    /** Reads the captured inventory screen's native title without flattening its styles. */
    public static Object containerTitle(Object inventory) {
        return call(field(inventory, "inventory"), new String[]{"getTitle", "method_25440"});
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
        } catch (ReflectiveOperationException e) { throw new IllegalStateException("Cannot wrap text", e); }
        throw new IllegalStateException("TextHelper factory is unavailable");
    }

    /** Check the command name against the same client-visible list as CommandManager. */
    public static boolean isValidCommand(Object manager, String command) {
        if (manager == null || command == null) return false;
        String input = command.strip();
        if (input.startsWith("/")) input = input.substring(1);
        if (input.isEmpty()) return false;
        int end = 0;
        while (end < input.length() && !Character.isWhitespace(input.charAt(end))) end++;
        if (end == 0) return false;
        String name = input.substring(0, end);
        Object commands = call(manager, new String[]{"getValidCommands"});
        return commands instanceof java.util.Collection<?> && ((java.util.Collection<?>) commands).contains(name);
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
