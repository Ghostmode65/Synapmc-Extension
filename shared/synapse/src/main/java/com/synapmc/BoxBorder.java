package com.synapmc;

/** Four native line elements owned and rendered by their rectangle. */
public final class BoxBorder {
    public static final class Lines {
        public final Object top, bottom, left, right;
        private Lines(Object top, Object bottom, Object left, Object right) {
            this.top = top; this.bottom = bottom; this.left = left; this.right = right;
        }
    }

    private final Object box;
    private final Lines lines;

    public BoxBorder(Object box, String corePackage, int color, int alpha, double thickness) {
        if (!Double.isFinite(thickness) || thickness <= 0) throw new IllegalArgumentException("Border thickness must be positive");
        if (alpha < 0 || alpha > 255) throw new IllegalArgumentException("Alpha must be between 0 and 255");
        this.box = box;
        try {
            Class<?> line = Class.forName(corePackage + ".client.api.classes.render.components.Line");
            var constructor = line.getConstructor(int.class, int.class, int.class, int.class, int.class,
                    float.class, float.class, int.class);
            int rgba = (color & 0xffffff) | (alpha << 24);
            lines = new Lines(constructor.newInstance(0, 0, 0, 0, rgba, 0f, (float) thickness, 0),
                constructor.newInstance(0, 0, 0, 0, rgba, 0f, (float) thickness, 0),
                constructor.newInstance(0, 0, 0, 0, rgba, 0f, (float) thickness, 0),
                constructor.newInstance(0, 0, 0, 0, rgba, 0f, (float) thickness, 0));
        } catch (ReflectiveOperationException e) { throw new IllegalStateException("Native 2D lines require JsMacros 1.8.4 or later", e); }
        for (Object line : new Object[]{lines.top, lines.bottom, lines.left, lines.right})
            ScriptApiAccess.call(line, new String[]{"setColor"}, color, alpha);
        reAlign();
    }

    public Lines getLines() { return lines; }
    public double thickness() { return ((Number)ScriptApiAccess.field(lines.top,"width")).doubleValue(); }
    public int color() { return ((Number)ScriptApiAccess.field(lines.top,"color")).intValue(); }

    public BoxBorder reAlign() {
        int x1 = number("x1"), y1 = number("y1"), x2 = number("x2"), y2 = number("y2");
        align(lines.top, x1, y1, x2, y1);
        align(lines.bottom, x1, y2, x2, y2);
        align(lines.left, x1, y1, x1, y2);
        align(lines.right, x2, y1, x2, y2);
        return this;
    }

    private int number(String name) { return ((Number) ScriptApiAccess.field(box, name)).intValue(); }

    private void align(Object line, int x1, int y1, int x2, int y2) {
        ScriptApiAccess.call(line, new String[]{"setPos"}, x1, y1, x2, y2);
        ScriptApiAccess.call(line, new String[]{"setZIndex"}, number("zIndex"));
    }

    public void render(Object context, int mouseX, int mouseY, float delta) {
        for (Object line : new Object[]{lines.top, lines.bottom, lines.left, lines.right}) {
            // Current native Line renderers truncate both +/- half-width to zero for a one-pixel line.
            // Draw thin, unrotated axis-aligned edges as pixel fills; preserve native rendering otherwise.
            double thickness = ((Number) ScriptApiAccess.field(line, "width")).doubleValue();
            Object rotation = ScriptApiAccess.field(line, "rotation");
            int x1 = coordinate(line, "x1"), y1 = coordinate(line, "y1");
            int x2 = coordinate(line, "x2"), y2 = coordinate(line, "y2");
            if (thickness > 0 && thickness < 2 && (rotation == null || ((Number) rotation).doubleValue() == 0)
                    && (x1 == x2 || y1 == y2)) {
                int pixels = Math.max(1, (int) Math.round(thickness));
                int color = coordinate(line, "color");
                if (y1 == y2) GuiPaint.fill(context, box, Math.min(x1, x2), y1, Math.max(x1, x2), y1 + pixels, color);
                else GuiPaint.fill(context, box, x1, Math.min(y1, y2), x1 + pixels, Math.max(y1, y2), color);
            } else ScriptApiAccess.call(line, new String[]{"extractRenderState", "method_25394", "render"}, context, mouseX, mouseY, delta);
        }
    }

    private static int coordinate(Object line, String name) { return ((Number) ScriptApiAccess.field(line, name)).intValue(); }
}
