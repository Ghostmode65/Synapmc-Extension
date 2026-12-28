package com.synapmc;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Modern buffers and deferred features need their own pipelines with back-face culling disabled. */
public final class SurfaceBackRendering {
    private static final Map<Object, Map<Variant, Object>> LAYERS = new WeakHashMap<>();
    private record Variant(Object pipeline, Object depth) {}

    private SurfaceBackRendering() {}

    public static Object provider(Object surface, Object provider) {
        if (!Boolean.TRUE.equals(ScriptApiAccess.field(surface, "renderBack"))) return provider;
        boolean throughWalls = !Boolean.TRUE.equals(ScriptApiAccess.field(surface, "cull"));
        if (Proxy.isProxyClass(provider.getClass()) && Proxy.getInvocationHandler(provider) instanceof BackProvider back) {
            if (back.throughWalls == throughWalls) return provider;
            provider = back.delegate;
        }
        Class<?> api = providerApi(provider.getClass());
        return Proxy.newProxyInstance(api.getClassLoader(), new Class<?>[]{api}, new BackProvider(provider, throughWalls));
    }

    private static Class<?> providerApi(Class<?> provider) {
        for (Class<?> type = provider; type != null; type = type.getSuperclass())
            for (Class<?> api : type.getInterfaces())
                for (Method method : api.getMethods())
                    if (method.getName().equals("getBuffer") && method.getParameterCount() == 1) return api;
        throw new IllegalStateException("Surface buffer provider is unavailable");
    }

    private static final class BackProvider implements InvocationHandler {
        private final Object delegate;
        private final boolean throughWalls;

        private BackProvider(Object delegate, boolean throughWalls) {
            this.delegate = delegate;
            this.throughWalls = throughWalls;
        }

        @Override public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> "Surface back-face buffers (" + delegate + ")";
                };
            }
            if (method.getName().equals("getBuffer") && args != null && args.length == 1)
                args = new Object[]{layer(args[0], throughWalls)};
            try { return method.invoke(delegate, args); }
            catch (InvocationTargetException error) { throw error.getCause(); }
        }
    }

    /** Copies the pipeline and layer, preserving texture phases, blending, lighting, and buffer flags. */
    public static Object layer(Object original, boolean throughWalls) {
        Object state = ScriptApiAccess.field(original, "state");
        if (state != null && ScriptApiAccess.field(state, "pipeline") != null) return deferredLayer(original, state);
        Object pipeline = ScriptApiAccess.field(original, "pipeline", "field_56922");
        if (pipeline == null) return original; // Custom non-MultiPhase layers manage their own drawing.
        Object depth = ScriptApiAccess.field(pipeline, "depthTestFunction");
        if (throughWalls) {
            if (!(depth instanceof Enum<?>)) throw new IllegalStateException("Surface depth-test setting is unavailable");
            for (Object value : ((Enum<?>) depth).getDeclaringClass().getEnumConstants())
                if (((Enum<?>) value).name().equals("NO_DEPTH_TEST")) { depth = value; break; }
        }
        Variant key = new Variant(pipeline, depth);
        synchronized (LAYERS) {
            Map<Variant, Object> variants = LAYERS.computeIfAbsent(original, ignored -> new HashMap<>());
            Object cached = variants.get(key);
            if (cached != null) return cached;
            try {
                Object copiedPipeline = construct(pipeline.getClass(),
                        field(pipeline, "location"), field(pipeline, "vertexShader"), field(pipeline, "fragmentShader"),
                        field(pipeline, "shaderDefines"), field(pipeline, "samplers"), field(pipeline, "uniforms"),
                        field(pipeline, "blendFunction"), depth, field(pipeline, "polygonMode"), false,
                        field(pipeline, "writeColor"), field(pipeline, "writeAlpha"), field(pipeline, "writeDepth"),
                        field(pipeline, "colorLogic"), field(pipeline, "vertexFormat"), field(pipeline, "vertexFormatMode"),
                        field(pipeline, "depthBiasScaleFactor"), field(pipeline, "depthBiasConstant"), field(pipeline, "sortKey"));
                Object copy = construct(original.getClass(),
                        ScriptApiAccess.field(original, "name", "field_21363") + "_synapmc_back",
                        ScriptApiAccess.field(original, "expectedBufferSize", "field_20806"),
                        ScriptApiAccess.field(original, "hasCrumbling", "field_20975"),
                        ScriptApiAccess.field(original, "translucent", "field_21402"), copiedPipeline,
                        ScriptApiAccess.field(original, "phases", "field_21403"));
                variants.put(key, copy);
                return copy;
            } catch (ReflectiveOperationException error) {
                throw new IllegalStateException("Cannot create a double-sided surface pipeline", error);
            }
        }
    }

    private static Object deferredLayer(Object original, Object state) {
        Object pipeline = field(state, "pipeline");
        Object depth = ScriptApiAccess.field(pipeline, "depthStencilState"); // Null means no depth attachment on some pipelines.
        Variant key = new Variant(pipeline, depth);
        synchronized (LAYERS) {
            Map<Variant, Object> variants = LAYERS.computeIfAbsent(original, ignored -> new HashMap<>());
            Object cached = variants.get(key);
            if (cached != null) return cached;
            try {
                Object copiedPipeline = construct(pipeline.getClass(), field(pipeline, "location"), field(pipeline, "vertexShader"),
                        field(pipeline, "fragmentShader"), field(pipeline, "shaderDefines"), field(pipeline, "bindGroupLayouts"),
                        field(pipeline, "colorTargetStates"), depth, field(pipeline, "polygonMode"),
                        false, field(pipeline, "vertexFormatPerBuffer"), field(pipeline, "primitiveTopology"), field(pipeline, "sortKey"));
                Object copiedState = construct(state.getClass(), copiedPipeline, field(state, "textures"), field(state, "useLightmap"),
                        field(state, "useOverlay"), field(state, "layeringTransform"), field(state, "outputTarget"),
                        field(state, "textureTransform"), field(state, "outlineProperty"), field(state, "affectsCrumbling"), field(state, "sortOnUpload"));
                Object copy = construct(original.getClass(), field(original, "name") + "_synapmc_back", copiedState);
                variants.put(key, copy);
                return copy;
            } catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot create a deferred double-sided surface pipeline", error); }
        }
    }

    private static Object field(Object pipeline, String name) {
        Object value = ScriptApiAccess.field(pipeline, name);
        if (value == null) throw new IllegalStateException("Surface pipeline setting is unavailable: " + name);
        return value;
    }

    private static Object construct(Class<?> type, Object... args) throws ReflectiveOperationException {
        for (Constructor<?> constructor : type.getDeclaredConstructors()) {
            if (constructor.getParameterCount() != args.length) continue;
            constructor.setAccessible(true);
            return constructor.newInstance(args);
        }
        throw new NoSuchMethodException(type.getName() + " constructor with " + args.length + " arguments");
    }
}
