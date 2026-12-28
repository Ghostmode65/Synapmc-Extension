package com.synapmc;

import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Carries surface back-face and viewport state into Reloaded's deferred feature rendering. */
public final class QueuedSurfaceBackRendering {
    private static final ThreadLocal<Boolean> ACTIVE = new ThreadLocal<>();
    private static final ReferenceQueue<Object> COLLECTED = new ReferenceQueue<>();
    private record State(boolean back,SurfaceClip.Region clip) {}
    private static final State ORDINARY=new State(false,null);
    private static final Map<IdentityReference, State> SUBMITS = new HashMap<>();
    private static final ClassValue<Method> BUILD_GROUP = new ClassValue<>() {
        @Override protected Method computeValue(Class<?> renderer) {
            for (Class<?> type = renderer; type != null; type = type.getSuperclass())
                for (Method method : type.getDeclaredMethods())
                    if (method.getName().equals("buildGroup") && method.getParameterCount() == 2
                            && method.getParameterTypes()[1] == List.class) {
                        method.setAccessible(true);
                        return method;
                    }
            throw new IllegalStateException("Deferred feature renderer has no buildGroup method");
        }
    };

    private QueuedSurfaceBackRendering() {}

    private static final class IdentityReference extends WeakReference<Object> {
        private final int hash;
        private IdentityReference(Object value) { super(value, COLLECTED); hash = System.identityHashCode(value); }
        @Override public int hashCode() { return hash; }
        @Override public boolean equals(Object other) {
            return this == other || other instanceof IdentityReference reference && get() != null && get() == reference.get();
        }
    }

    public static Object collector(Object surface, Object collector) {
        return Boolean.TRUE.equals(ScriptApiAccess.field(surface, "renderBack")) ? wrap(collector) : collector;
    }

    private static Object wrap(Object collector) {
        if (Proxy.isProxyClass(collector.getClass()) && Proxy.getInvocationHandler(collector) instanceof BackCollector) return collector;
        for (Class<?> type = collector.getClass(); type != null; type = type.getSuperclass())
            for (Class<?> api : type.getInterfaces())
                for (Method method : api.getMethods())
                    if (method.getName().equals("submitCustomGeometry"))
                        return Proxy.newProxyInstance(api.getClassLoader(), new Class<?>[]{api}, new BackCollector(collector));
        throw new IllegalStateException("Surface submission collector is unavailable");
    }

    private record BackCollector(Object delegate) implements InvocationHandler {
        @Override public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (method.getDeclaringClass() == Object.class)
                return switch (method.getName()) {
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> "Surface back-face submissions (" + delegate + ")";
                };
            Boolean previous = ACTIVE.get();
            ACTIVE.set(true);
            try {
                Object result = method.invoke(delegate, args);
                return method.getName().equals("order") && result != null ? wrap(result) : result;
            } catch (InvocationTargetException error) { throw error.getCause(); }
            finally { restore(previous); }
        }
    }

    public static void tagSubmit(Object submit) {
        State state=new State(Boolean.TRUE.equals(ACTIVE.get()),SurfaceClip.current());
        if (state.equals(ORDINARY)) return;
        synchronized (SUBMITS) {
            clean();
            SUBMITS.put(new IdentityReference(submit), state);
        }
    }

    private static State tagged(Object submit) {
        synchronized (SUBMITS) {
            clean();
            return SUBMITS.getOrDefault(new IdentityReference(submit),ORDINARY);
        }
    }

    private static void clean() {
        IdentityReference reference;
        while ((reference = (IdentityReference) COLLECTED.poll()) != null) SUBMITS.remove(reference);
    }

    /** Keep node order and the native group while restoring each submission's surface state. */
    public static void buildGroups(Object renderer, Object context, List<?> submits) {
        Boolean previous = ACTIVE.get();
        try {
            int start = 0;
            do {
                State state = start < submits.size() ? tagged(submits.get(start)):ORDINARY;
                int end = start + 1;
                while (end < submits.size() && tagged(submits.get(end)).equals(state)) end++;
                ACTIVE.set(state.back());
                try (SurfaceClip clip=SurfaceClip.activate(state.clip())) {
                    BUILD_GROUP.get(renderer.getClass()).invoke(renderer, context, submits.isEmpty() ? submits : submits.subList(start, end));
                }
                start = end;
            } while (start < submits.size());
        } catch (InvocationTargetException error) {
            if (error.getCause() instanceof RuntimeException runtime) throw runtime;
            if (error.getCause() instanceof Error fatal) throw fatal;
            throw new IllegalStateException("Surface feature rendering failed", error.getCause());
        } catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot build surface feature geometry", error); }
        finally { restore(previous); }
    }

    public static Object layer(Object layer) {
        return Boolean.TRUE.equals(ACTIVE.get()) ? SurfaceBackRendering.layer(layer, false) : layer;
    }

    private static void restore(Boolean previous) {
        if (previous == null) ACTIVE.remove(); else ACTIVE.set(previous);
    }
}
