package com.synapmc;

import java.lang.reflect.Method;

/** Restore the missing drawing steps using Minecraft's own widget/text renderers. */
public final class SliderRendering {
    private SliderRendering() {}

    private static final ClassValue<Method> labels = new ClassValue<>() {
        @Override protected Method computeValue(Class<?> widget) {
            for (Class<?> type = widget; type != null; type = type.getSuperclass())
                for (Method method : type.getDeclaredMethods())
                    if ((method.getName().equals("method_49604") && method.getParameterCount() == 4)
                            || (method.getName().equals("extractScrollingStringOverContents") && method.getParameterCount() == 3)) {
                        method.setAccessible(true);
                        return method;
                    }
            throw new IllegalStateException("Native slider label renderer is unavailable");
        }
    };

    public static void label(Object widget, Object context) {
        boolean active = Boolean.TRUE.equals(ScriptApiAccess.field(widget, "active", "field_22763"));
        float alpha = ((Number) ScriptApiAccess.field(widget, "alpha", "field_22765")).floatValue();
        int color = (active ? 0xFFFFFF : 0xA0A0A0) | ((int) Math.ceil(alpha * 255) << 24);
        if ((color >>> 24) == 0) return;
        try {
            Method method = labels.get(widget.getClass());
            if (method.getParameterCount() == 4) {
                Object font = ScriptApiAccess.field(ScriptApiAccess.client(), "font", "textRenderer", "field_1772");
                method.invoke(widget, context, font, 2, color);
            } else {
                Object collector = ScriptApiAccess.call(context, new String[]{"textRenderer"});
                Object parameters = ScriptApiAccess.call(collector, new String[]{"defaultParameters"});
                Object faded = ScriptApiAccess.call(parameters, new String[]{"withOpacity"}, alpha);
                ScriptApiAccess.call(collector, new String[]{"defaultParameters"}, faded);
                Object message = ScriptApiAccess.call(widget, new String[]{"getMessage", "method_25369"});
                if (!active) {
                    Object copy = ScriptApiAccess.call(message, new String[]{"copy"});
                    message = ScriptApiAccess.call(copy, new String[]{"withStyle"},
                            (java.util.function.UnaryOperator<Object>) style -> ScriptApiAccess.call(style, new String[]{"withColor"}, 0xA0A0A0));
                }
                // The third argument is horizontal padding; the collector carries opacity/style.
                method.invoke(widget, collector, message, 2);
            }
        } catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot draw slider label", error); }
    }

    /** 1.20.1 still uses slider.png, before the GUI sprite atlas was introduced. */
    public static void legacyTrack(Object widget, Object context) {
        try {
            Class<?> nativeSlider = Class.forName("net.minecraft.class_357");
            var field = nativeSlider.getDeclaredField("field_41787");
            field.setAccessible(true);
            Object texture = field.get(null);
            int x = integer(widget, "method_46426"), y = integer(widget, "method_46427");
            int width = integer(widget, "method_25368"), height = integer(widget, "method_25364");
            boolean active = Boolean.TRUE.equals(ScriptApiAccess.field(widget, "field_22763"));
            ScriptApiAccess.call(context, new String[]{"method_49697"}, texture, x, y, width, height,
                    20, 4, 200, 20, 0, active ? 0 : 20);
        } catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot draw Legacy slider track", error); }
    }

    private static int integer(Object widget, String name) {
        return ((Number) ScriptApiAccess.call(widget, new String[]{name})).intValue();
    }
}
