package com.synapmc;

import java.util.Iterator;
import java.util.NoSuchElementException;

/** A surface-owned outline rendered with the surface's normal geometry, depth, and back-face settings. */
public final class SurfaceBorder {
    private final String core;
    private final int color;
    private final int thickness;
    private Object[] edges;

    public SurfaceBorder(String core, int color) {
        this(core,color,1);
    }

    public SurfaceBorder(String core, int color, int thickness) {
        this.core = core;
        this.color = 0xff000000 | (color & 0xffffff);
        this.thickness = validateThickness(thickness);
    }

    public static void install(Object surface, boolean enabled, int color, String core) {
        install(surface,enabled,color,1,core);
    }

    public static void install(Object surface, boolean enabled, int color, int thickness, String core) {
        ((SurfaceBorderAccess)surface).synapmc$setBorder(enabled ? new SurfaceBorder(core, color, thickness) : null);
    }

    public static int validateThickness(int thickness) {
        if (thickness<1) throw new IllegalArgumentException("Border thickness must be a positive number of surface pixels");
        return thickness;
    }

    public static Iterator<?> iterator(Iterator<?> source, Object surface) {
        if (!(surface instanceof SurfaceBorderAccess access) || access.synapmc$getBorder() == null) return source;
        int width = ((Number)ScriptApiAccess.call(surface, new String[]{"getWidth"})).intValue();
        int height = ((Number)ScriptApiAccess.call(surface, new String[]{"getHeight"})).intValue();
        if (width <= 0 || height <= 0) return source;
        SurfaceBorder border = access.synapmc$getBorder();
        return new Iterator<Object>() {
            private int edge, maxZ;
            private boolean prepared;
            @Override public boolean hasNext() { return source.hasNext() || edge < 4; }
            @Override public Object next() {
                if (source.hasNext()) {
                    Object element = source.next();
                    Object z = ScriptApiAccess.call(element, new String[]{"getZIndex"});
                    if (z instanceof Number number) maxZ = Math.max(maxZ, number.intValue());
                    return element;
                }
                if (edge >= 4) throw new NoSuchElementException();
                if (!prepared) {
                    border.prepare(surface, width, height, maxZ == Integer.MAX_VALUE ? maxZ : maxZ + 1);
                    prepared = true;
                }
                return border.edges[edge++];
            }
        };
    }

    private void prepare(Object surface, int width, int height, int zIndex) {
        if (edges == null) {
            try {
                Class<?> rect = Class.forName(core + ".client.api.classes.render.components.Rect", true, surface.getClass().getClassLoader());
                var constructor = rect.getConstructor(int.class, int.class, int.class, int.class, int.class, float.class, int.class);
                edges = new Object[4];
                for (int i = 0; i < edges.length; i++) {
                    edges[i] = constructor.newInstance(0, 0, 0, 0, color, 0f, zIndex);
                    ScriptApiAccess.call(edges[i], new String[]{"setParent"}, surface);
                }
            } catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot create native surface border rectangles", error); }
        }
        int horizontal=Math.min(thickness,width),vertical=Math.min(thickness,height);
        int[][] positions = {{0,0,width,vertical}, {0,height-vertical,width,height}, {0,0,horizontal,height}, {width-horizontal,0,width,height}};
        for (int i = 0; i < edges.length; i++) {
            int[] position = positions[i];
            ScriptApiAccess.call(edges[i], new String[]{"setPos"}, position[0], position[1], position[2], position[3]);
            ScriptApiAccess.call(edges[i], new String[]{"setZIndex"}, zIndex);
        }
    }
}
