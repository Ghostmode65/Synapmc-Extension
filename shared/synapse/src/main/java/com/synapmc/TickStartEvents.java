package com.synapmc;

import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** A native tick-start boundary with a snapshot of one-shot callbacks. */
public final class TickStartEvents {
    public static final String NAME = "TickStart";
    private record Task(Runnable callback, Object context) {}
    private static final ArrayDeque<Task> pending = new ArrayDeque<>();
    private static final Map<Object, Thread> borrowed = new IdentityHashMap<>();

    private TickStartEvents() {}

    public static void register(Object registry, Class<?> eventType) {
        TooltipEvents.register(registry, NAME, eventType);
    }

    public static void queue(Runnable callback, Object context) {
        Objects.requireNonNull(callback, "Tick-start callback is required");
        if (Boolean.FALSE.equals(ScriptApiAccess.field(callback, "await")))
            throw new IllegalArgumentException("Use JavaWrapper.methodToJava, not methodToJavaAsync, for tick-start callbacks");
        if (context != null && Boolean.TRUE.equals(ScriptApiAccess.call(context, new String[]{"isContextClosed"})))
            throw new IllegalStateException("Cannot queue a callback from a closed script context");
        synchronized (pending) { pending.addLast(new Task(callback, context)); }
    }

    @SuppressWarnings("removal")
    public static void onTickStart() {
        ICoreAccess core = SynapMcShared.core;
        if (core == null) return;
        List<Task> batch;
        synchronized (pending) {
            batch = new ArrayList<>(pending);
            pending.clear();
        }
        for (Task task : batch) {
            Thread previous = null;
            boolean protectedThread = false;
            try {
                if (task.context() != null && Boolean.TRUE.equals(ScriptApiAccess.call(task.context(), new String[]{"isContextClosed"}))) continue;
                if (task.context() != null) synchronized (borrowed) {
                    previous = borrowed.put(task.context(), Thread.currentThread());
                    protectedThread = true;
                }
                task.callback().run();
            } catch (VirtualMachineError | ThreadDeath fatal) { throw fatal; }
            catch (Throwable error) { report(core, error); }
            finally {
                if (protectedThread) synchronized (borrowed) {
                    if (previous == null) borrowed.remove(task.context());
                    else borrowed.put(task.context(), previous);
                }
            }
        }
        try { core.triggerTickStartEvent(); }
        catch (VirtualMachineError | ThreadDeath fatal) { throw fatal; }
        catch (Throwable error) { report(core, error); }
    }

    private static void report(ICoreAccess core, Throwable error) {
        try { core.logTickStartError(error); }
        catch (RuntimeException loggingError) { SynapMcShared.error("[SynapMc] TickStart failed: " + error); }
    }

    /** Older language wrappers bind engine threads as script-owned; closure must not interrupt them. */
    public static Set<Thread> closingThreads(Object context, Set<Thread> threads) {
        Thread engine;
        synchronized (borrowed) { engine = borrowed.get(context); }
        if (engine == null || !Boolean.TRUE.equals(ScriptApiAccess.field(context, "closed")) || !threads.contains(engine)) return threads;
        Set<Thread> owned = new LinkedHashSet<>(threads);
        owned.remove(engine);
        return owned;
    }

    /** Early Legacy cores use an event interface instead of the newer event base class. */
    public static Object legacyEvent(Class<?> eventInterface) {
        return Proxy.newProxyInstance(eventInterface.getClassLoader(), new Class<?>[]{eventInterface}, (proxy, method, args) -> {
            return switch (method.getName()) {
                case "getEventName" -> NAME;
                case "joinable" -> true;
                case "toString" -> NAME + ":{}";
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                default -> throw new UnsupportedOperationException(method.getName());
            };
        });
    }
}
