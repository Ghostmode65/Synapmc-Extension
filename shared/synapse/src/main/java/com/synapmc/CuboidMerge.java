package com.synapmc;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** An explicitly rebuilt render view; the Draw3D's source elements remain editable. */
public final class CuboidMerge {
    private final List<?> source;
    private final int sourceSize;
    private final List<Object> rendered;

    private CuboidMerge(List<?> source, List<Object> rendered) {
        this.source = source;
        this.sourceSize = source.size();
        this.rendered = rendered;
    }

    public static List<?> source(Object draw) {
        Object elements = ScriptApiAccess.field(draw, "elements", "boxes");
        if (!(elements instanceof List<?> list)) throw new IllegalStateException("Draw3D elements are unavailable");
        return list;
    }

    public static Class<?> boxType(Object draw, String corePackage) {
        String name = draw.getClass().getName();
        String box = name.equals(corePackage + ".client.api.classes.Draw3D")
                ? name + "$Box" : corePackage + ".client.api.classes.render.components3d.Box";
        try { return Class.forName(box, true, draw.getClass().getClassLoader()); }
        catch (ClassNotFoundException e) { throw new IllegalStateException("Native 3D boxes are unavailable", e); }
    }

    /** Caller holds the source list's monitor through construction and publication. */
    public static CuboidMerge build(List<?> source, Class<?> boxType) {
        BoxAccess access = ACCESS.get(boxType);
        List<Cuboid> cuboids = new ArrayList<>();
        for (int i = 0; i < source.size(); i++) {
            Object element = source.get(i);
            // Subclasses may have their own rendering or additional style properties.
            if (element == null || element.getClass() != boxType) continue;
            Cuboid cuboid = access.read(element, i);
            if (cuboid != null) cuboids.add(cuboid);
        }

        int previousSize;
        do {
            previousSize = cuboids.size();
            for (int axis = 0; axis < 3; axis++) cuboids = mergeAxis(cuboids, axis);
        } while (cuboids.size() < previousSize);

        Object[] replacements = new Object[source.size()];
        boolean[] hidden = new boolean[source.size()];
        for (Cuboid cuboid : cuboids) {
            if (cuboid.members.size() == 1) continue;
            for (int index : cuboid.members) hidden[index] = true;
            replacements[cuboid.first] = access.create(cuboid);
        }
        List<Object> rendered = new ArrayList<>(source.size());
        for (int i = 0; i < source.size(); i++) {
            if (replacements[i] != null) rendered.add(replacements[i]);
            else if (!hidden[i]) rendered.add(source.get(i));
        }
        return new CuboidMerge(source, rendered);
    }

    /** Size guards also catch native trace-line cleanup, which bypasses public mutators. */
    public List<?> renderList(List<?> elements) {
        return elements == source && elements.size() == sourceSize ? rendered : elements;
    }

    private static List<Cuboid> mergeAxis(List<Cuboid> cuboids, int axis) {
        Map<Key, List<Cuboid>> groups = new LinkedHashMap<>();
        int a = (axis + 1) % 3, b = (axis + 2) % 3;
        for (Cuboid cuboid : cuboids) {
            Key key = new Key(cuboid.style, cuboid.min[a], cuboid.max[a], cuboid.min[b], cuboid.max[b]);
            groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(cuboid);
        }
        List<Cuboid> result = new ArrayList<>(cuboids.size());
        Comparator<Cuboid> order = Comparator.comparingDouble((Cuboid box) -> box.min[axis])
                .thenComparingDouble(box -> box.max[axis]).thenComparingInt(box -> box.first);
        for (List<Cuboid> group : groups.values()) {
            group.sort(order);
            Cuboid current = null;
            for (Cuboid next : group) {
                if (current != null && current.max[axis] == next.min[axis]) {
                    current.max[axis] = next.max[axis];
                    current.first = Math.min(current.first, next.first);
                    current.members.addAll(next.members);
                } else {
                    current = next;
                    result.add(current);
                }
            }
        }
        return result;
    }

    private record Style(int color, int fillColor, boolean fill, boolean cull) { }
    private record Key(Style style, double minA, double maxA, double minB, double maxB) { }

    private static final class Cuboid {
        final double[] min = new double[3], max = new double[3];
        final Style style;
        final List<Integer> members = new ArrayList<>();
        int first;
        Cuboid(Style style, int index) {
            this.style = style;
            this.first = index;
            members.add(index);
        }
    }

    private static final ClassValue<BoxAccess> ACCESS = new ClassValue<>() {
        @Override protected BoxAccess computeValue(Class<?> type) { return new BoxAccess(type); }
    };

    private static final class BoxAccess {
        final Field pos, color, fillColor, fill, cull;
        final Field[] starts = new Field[3], ends = new Field[3];
        final Constructor<?> constructor;
        BoxAccess(Class<?> type) {
            try {
                pos = type.getField("pos");
                color = type.getField("color");
                fillColor = type.getField("fillColor");
                fill = type.getField("fill");
                cull = type.getField("cull");
                for (int i = 0; i < 3; i++) {
                    String axis = new String[]{"x", "y", "z"}[i];
                    starts[i] = pos.getType().getField(axis + "1");
                    ends[i] = pos.getType().getField(axis + "2");
                }
                constructor = type.getConstructor(double.class, double.class, double.class,
                        double.class, double.class, double.class, int.class, int.class, boolean.class, boolean.class);
            } catch (ReflectiveOperationException e) { throw new IllegalStateException("Unsupported native 3D box", e); }
        }

        Cuboid read(Object box, int index) {
            try {
                Object position = pos.get(box);
                if (position == null) return null;
                Cuboid cuboid = new Cuboid(new Style(color.getInt(box), fillColor.getInt(box),
                        fill.getBoolean(box), cull.getBoolean(box)), index);
                for (int i = 0; i < 3; i++) {
                    double start = starts[i].getDouble(position), end = ends[i].getDouble(position);
                    if (!Double.isFinite(start) || !Double.isFinite(end) || start == end) return null;
                    // Canonicalize signed zero so exact span keys agree with touching comparisons.
                    cuboid.min[i] = Math.min(start, end) + 0.0;
                    cuboid.max[i] = Math.max(start, end) + 0.0;
                }
                return cuboid;
            } catch (ReflectiveOperationException e) { throw new IllegalStateException("Cannot read native 3D box", e); }
        }

        Object create(Cuboid box) {
            try {
                Object result = constructor.newInstance(box.min[0], box.min[1], box.min[2],
                        box.max[0], box.max[1], box.max[2], box.style.color, box.style.fillColor,
                        box.style.fill, box.style.cull);
                // Some native constructors normalize zero alpha; retain the exact original ARGB values.
                color.setInt(result, box.style.color);
                fillColor.setInt(result, box.style.fillColor);
                return result;
            } catch (ReflectiveOperationException e) { throw new IllegalStateException("Cannot create merged native 3D box", e); }
        }
    }
}
