package com.synapmc;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;

/** One keyboard-only selection per screen, captured before vanilla or script input handlers. */
public final class KeybindButtons {
    private static final Map<Object, WeakReference<Object>> pending = new WeakHashMap<>();
    private record Stroke(int key, int scan) {}
    private static final Map<Long, java.util.Set<Stroke>> swallowed = new HashMap<>();
    private static final java.util.Set<Long> blockedCharacters = new java.util.HashSet<>();

    public static final class State {
        private final WeakReference<Object> screen;
        private final BiConsumer<String, Object> callback;
        private volatile String key;
        private String label = "Press a key";
        private volatile boolean waiting;
        public State(Object screen, BiConsumer<String, Object> callback) {
            this.screen = new WeakReference<>(screen);
            this.callback = callback;
        }
        public String key() { return key; }
        public boolean waiting() { return waiting; }
    }
    private KeybindButtons() {}

    public static Object attach(Object screen, Object button, BiConsumer<String, Object> callback) {
        if (!(button instanceof KeybindButtonAccess)) throw new IllegalStateException("Keybind widget mixin is unavailable");
        ((KeybindButtonAccess) button).synapmc$keybindState(new State(screen, callback));
        return button;
    }
    private static State state(Object helper) { return ((KeybindButtonAccess) helper).synapmc$keybindState(); }

    public static void setKey(Object helper, String key) {
        State state = state(helper);
        if (state == null) throw new IllegalStateException("Not a keybind button");
        java.util.Objects.requireNonNull(key, "key");
        Object nativeKey = null;
        for (String name : new String[]{"com.mojang.blaze3d.platform.InputConstants", "net.minecraft.class_3675", "net.minecraft.client.util.InputUtil"}) {
            try {
                Class<?> type = Class.forName(name);
                for (Method method : type.getMethods()) {
                    if (Modifier.isStatic(method.getModifiers()) && java.util.Set.of("getKey", "fromTranslationKey", "method_15981").contains(method.getName())
                            && method.getParameterCount() == 1 && method.getParameterTypes()[0] == String.class) {
                        nativeKey = method.invoke(null, key);
                        break;
                    }
                }
                if (nativeKey != null) break;
            } catch (ClassNotFoundException ignored) { }
            catch (ReflectiveOperationException error) { throw new IllegalArgumentException("Invalid key: " + key, error); }
        }
        if (nativeKey == null) throw new IllegalArgumentException("Invalid key: " + key);
        Object text = ScriptApiAccess.call(nativeKey, new String[]{"getDisplayName", "getLocalizedText", "method_27445"});
        Object label = ScriptApiAccess.call(text, new String[]{"getString"});
        if (!(label instanceof String)) throw new IllegalStateException("Native key name is unavailable");
        Object screen = state.screen.get();
        if (screen != null && state.waiting) cancel(screen);
        state.key = key;
        state.label = (String) label;
        ScriptApiAccess.call(helper, new String[]{"setLabel"}, state.label);
    }

    public static void arm(Object helper) {
        State state = state(helper);
        Object screen = state.screen.get();
        if (screen == null) return;
        cancel(screen);
        pending.put(screen, new WeakReference<>(helper));
        state.waiting = true;
        ScriptApiAccess.call(helper, new String[]{"setLabel"}, "Press a key");
    }
    public static void cancel(Object screen) {
        WeakReference<Object> reference = pending.remove(screen);
        Object helper = reference == null ? null : reference.get();
        if (helper != null) {
            State state = state(helper);
            state.waiting = false;
            ScriptApiAccess.call(helper, new String[]{"setLabel"}, state.label);
        }
    }

    @SuppressWarnings("removal")
    public static boolean key(Object screen, long window, int key, int scan, int action, int modifiers, Object event) {
        if (action != 0) blockedCharacters.remove(window);
        Stroke stroke = new Stroke(key, scan);
        java.util.Set<Stroke> previous = swallowed.get(window);
        if (previous != null && previous.contains(stroke)) {
            if (action == 0) {
                previous.remove(stroke);
                blockedCharacters.remove(window);
                if (previous.isEmpty()) swallowed.remove(window);
            } else blockedCharacters.add(window);
            return true;
        }
        if (action != 1 || screen == null) return false;
        WeakReference<Object> reference = pending.get(screen);
        Object helper = reference == null ? null : reference.get();
        if (helper == null) { pending.remove(screen); return false; }
        Object widgets = ScriptApiAccess.call(screen, new String[]{"getButtonWidgets"});
        if (widgets instanceof java.util.Collection<?> && !((java.util.Collection<?>) widgets).contains(helper)) {
            cancel(screen);
            return false;
        }
        State state = state(helper);
        Object context = ScriptApiAccess.call(state.callback, new String[]{"getCtx"});
        if (Boolean.TRUE.equals(ScriptApiAccess.call(context, new String[]{"isContextClosed"}))) {
            cancel(screen);
            return false;
        }
        Object nativeKey = nativeKey(key, scan, event);
        Object id = ScriptApiAccess.call(nativeKey, new String[]{"getName", "getTranslationKey", "method_1441"});
        Object text = ScriptApiAccess.call(nativeKey, new String[]{"getDisplayName", "getLocalizedText", "method_27445"});
        Object label = ScriptApiAccess.call(text, new String[]{"getString"});
        if (!(id instanceof String) || !(label instanceof String)) throw new IllegalStateException("Native key name is unavailable");
        pending.remove(screen);
        state.waiting = false;
        state.key = (String) id;
        state.label = (String) label;
        swallowed.computeIfAbsent(window, ignored -> new java.util.HashSet<>()).add(stroke);
        blockedCharacters.add(window);
        ScriptApiAccess.call(helper, new String[]{"setLabel"}, state.label);
        if (state.callback != null) {
            try { state.callback.accept(state.key, helper); }
            catch (VirtualMachineError | ThreadDeath fatal) { throw fatal; }
            catch (Throwable error) { SynapMcShared.error("[SynapMc] Keybind callback failed: " + error); }
        }
        return true;
    }

    private static Object nativeKey(int key, int scan, Object event) {
        for (String name : new String[]{"com.mojang.blaze3d.platform.InputConstants", "net.minecraft.class_3675", "net.minecraft.client.util.InputUtil"}) {
            try {
                Class<?> type = Class.forName(name);
                for (Method method : type.getMethods()) {
                    if (!Modifier.isStatic(method.getModifiers()) || !java.util.Set.of("getKey", "fromKeyCode", "method_15985").contains(method.getName())) continue;
                    if (event != null && method.getParameterCount() == 1 && method.getParameterTypes()[0].isInstance(event))
                        return method.invoke(null, event);
                    if (method.getParameterCount() == 2 && method.getParameterTypes()[0] == int.class && method.getParameterTypes()[1] == int.class)
                        return method.invoke(null, key, scan);
                }
            } catch (ClassNotFoundException ignored) { }
            catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot resolve native key", error); }
        }
        throw new IllegalStateException("Native keyboard API is unavailable");
    }
    public static boolean character(long window) { return blockedCharacters.contains(window); }

    public static boolean activeWindow(long handle) {
        Object window = ScriptApiAccess.call(ScriptApiAccess.client(), new String[]{"getWindow", "method_22683"});
        Object nativeHandle = ScriptApiAccess.call(window, new String[]{"handle", "getWindow", "getHandle", "method_4490"});
        return nativeHandle instanceof Number && ((Number) nativeHandle).longValue() == handle;
    }
}
