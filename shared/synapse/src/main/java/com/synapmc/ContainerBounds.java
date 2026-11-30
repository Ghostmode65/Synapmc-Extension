package com.synapmc;

/** Container background bounds in scaled GUI pixels. */
public final class ContainerBounds {
    public final int x, y, width, height;
    private final String corePackage;

    public ContainerBounds(Object screen, String corePackage) {
        this.corePackage = corePackage;
        x = number(screen, "leftPos", "x", "field_2776");
        y = number(screen, "topPos", "y", "field_2800");
        width = number(screen, "imageWidth", "backgroundWidth", "field_2792");
        height = number(screen, "imageHeight", "backgroundHeight", "field_2779");
    }

    private static int number(Object screen, String... names) {
        Object value = ScriptApiAccess.field(screen, names);
        if (!(value instanceof Number)) throw new IllegalStateException("Container bounds are unavailable: " + names[0]);
        return ((Number) value).intValue();
    }

    /** Add the returned native Rect to a Draw2D with reAddElement. */
    public Object createBox(int color, int alpha, int fillColor, int fillAlpha, boolean fill) {
        try {
            Class<?> rect;
            try { rect = Class.forName(corePackage + ".client.api.classes.render.components.Rect"); }
            catch (ClassNotFoundException e) { rect = Class.forName(corePackage + ".client.api.sharedclasses.RenderCommon$Rect"); }
            Object box = rect.getConstructor(int.class, int.class, int.class, int.class, int.class,
                    int.class, float.class, int.class)
                .newInstance(x, y, x + width, y + height, fillColor, fill ? fillAlpha : 0, 0f, 0);
            ScriptApiAccess.call(box, new String[]{"addBorder"}, color, alpha, 1.0);
            return box;
        } catch (ReflectiveOperationException e) { throw new IllegalStateException("Cannot create container box", e); }
    }
}
