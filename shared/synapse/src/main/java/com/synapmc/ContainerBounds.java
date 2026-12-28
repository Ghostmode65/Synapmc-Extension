package com.synapmc;

/** Container background bounds in scaled GUI pixels. */
public final class ContainerBounds {
    public final int x, y, width, height;
    private final Object screen;

    public ContainerBounds(Object screen, String corePackage) {
        this.screen = screen;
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

    /** Create a rectangle owned by the container screen, at its background bounds. */
    public Object createBox(int color, int alpha, int fillColor, int fillAlpha, boolean fill) {
        Object box = ScriptApiAccess.call(screen, new String[]{"addRect"},
                x, y, x + width, y + height, fillColor, fill ? fillAlpha : 0);
        if (box == null) throw new IllegalStateException("Container screen cannot add rectangles");
        if (ScriptApiAccess.call(box, new String[]{"addBorder"}, color, alpha, 1.0) == null)
            throw new IllegalStateException("Rectangle borders are unavailable");
        return box;
    }
}
