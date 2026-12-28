package com.synapmc;

import java.util.Locale;
import java.util.Objects;

/** Pixel geometry for the native, scaled Alignable coordinate system. */
public final class UiLayout {
    private UiLayout() {}

    public static String normalize(String value) {
        if (value==null) throw new AlignmentException();
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "left" -> "leftonleft";
            case "right" -> "rightonright";
            case "leftside" -> "rightonleft";
            case "rightside" -> "leftonright";
            case "center" -> "centeroncenter";
            case "top" -> "topontop";
            case "bottom" -> "bottomonbottom";
            case "under" -> "toponbottom";
            case "above" -> "bottomontop";
            default -> value.toLowerCase(Locale.ROOT);
        };
    }

    public static Object align(Object element, Object other, String alignment, int offset, boolean horizontal) {
        int position = position(element, other, alignment, offset, horizontal);
        move(element, horizontal ? position : start(element, true), horizontal ? start(element, false) : position);
        return element;
    }

    public static int position(Object element, Object other, String alignment, int offset, boolean horizontal) {
        Objects.requireNonNull(element, "Element is required");
        String normalized = normalize(alignment);
        String[] parts = normalized.split("on", -1);
        if (parts.length == 1) parts = new String[]{parts[0], parts[0]};
        if (parts.length != 2) throw new AlignmentException();
        int ownPercent = percent(parts[0], horizontal), targetPercent = percent(parts[1], horizontal);
        int targetStart = other == null ? 0 : start(other, horizontal);
        int targetSize = other == null ? parentSize(element, horizontal) : size(other, horizontal);
        if (other == null && ownPercent == targetPercent)
            return (targetSize - size(element, horizontal)) * ownPercent / 100 + offset;
        return targetStart + targetSize * targetPercent / 100 - size(element, horizontal) * ownPercent / 100 + offset;
    }

    private static int percent(String value, boolean horizontal) {
        if (value.equals(horizontal ? "left" : "top")) return 0;
        if (value.equals("center")) return 50;
        if (value.equals(horizontal ? "right" : "bottom")) return 100;
        if (value.matches("(?:100|[0-9]{1,2})%")) return Integer.parseInt(value.substring(0, value.length() - 1));
        throw new AlignmentException();
    }

    public static Object stack(Object anchor, Object[] elements, String alignment, int padding, boolean vertical) {
        Objects.requireNonNull(elements, "Elements are required");
        // Calculate the entire layout before moving anything, so invalid input leaves it untouched.
        int[][] positions = new int[elements.length][2];
        int next = start(anchor, !vertical) + size(anchor, !vertical) + padding;
        java.util.Set<Object> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        seen.add(anchor);
        for (int i = 0; i < elements.length; i++) {
            Object element = Objects.requireNonNull(elements[i], "Stack element is required");
            if (!seen.add(element)) throw new IllegalArgumentException("Stack elements must be distinct from each other and the anchor");
            int cross = position(element, anchor, alignment, 0, vertical);
            positions[i][0] = vertical ? cross : next;
            positions[i][1] = vertical ? next : cross;
            next += size(element, !vertical) + padding;
        }
        for (int i = 0; i < elements.length; i++) move(elements[i], positions[i][0], positions[i][1]);
        return anchor;
    }

    private static int number(Object owner, String... methods) {
        Object result = ScriptApiAccess.call(owner, methods);
        if (result instanceof Number) return ((Number) result).intValue();
        throw new IllegalArgumentException("Element has no geometry: " + owner);
    }
    public static int start(Object element, boolean horizontal) {
        return horizontal ? number(element, "getScaledLeft", "getX") : number(element, "getScaledTop", "getY");
    }
    public static int size(Object element, boolean horizontal) {
        if (!horizontal && ScriptApiAccess.call(element, new String[]{"getScaledHeight", "getHeight"}) == null) {
            Object raw = ScriptApiAccess.call(element, new String[]{"getRaw"});
            return number(raw, "getHeight", "method_25364");
        }
        return horizontal ? number(element, "getScaledWidth", "getWidth") : number(element, "getScaledHeight", "getHeight");
    }
    private static int parentSize(Object element, boolean horizontal) {
        if (element instanceof ScrollWidgetAccess access && access.synapmc$getWidgetFrame()!=null) {
            ScrollingFrame frame=access.synapmc$getWidgetFrame();
            return horizontal ? frame.contentWidth():frame.getCanvasSize();
        }
        Object value = ScriptApiAccess.call(element, new String[]{horizontal ? "getParentWidth" : "getParentHeight"});
        if (value instanceof Number) return ((Number) value).intValue();
        Object screen = ScriptApiAccess.screen();
        Object dimension = ScriptApiAccess.field(screen, horizontal ? "width" : "height", horizontal ? "field_22789" : "field_22790");
        if (dimension instanceof Number) return ((Number) dimension).intValue();
        throw new IllegalStateException("Parent dimensions are unavailable");
    }
    public static void move(Object element, int x, int y) {
        if (ScriptApiAccess.call(element, new String[]{"moveTo", "setPos"}, x, y) == null)
            throw new IllegalArgumentException("Element cannot be moved: " + element);
    }

    public static Object scaleToText(Object helper, int padding) {
        if (padding < 0) throw new IllegalArgumentException("Text padding must be nonnegative");
        boolean cycling = false;
        for (Class<?> type = helper.getClass(); type != null; type = type.getSuperclass())
            if (type.getSimpleName().equals("CyclingButtonWidgetHelper")) cycling = true;
        Object label = cycling ? ScriptApiAccess.largestText(helper) : ScriptApiAccess.call(helper, new String[]{"getLabel"});
        Object width = ScriptApiAccess.call(label, new String[]{"getWidth"});
        if (!(width instanceof Number)) {
            Object font = ScriptApiAccess.field(ScriptApiAccess.client(), "font", "textRenderer", "field_1772");
            width = ScriptApiAccess.call(font, new String[]{"width", "getWidth", "method_27525"}, label);
        }
        if (!(width instanceof Number)) throw new IllegalStateException("Text width is unavailable");
        ScriptApiAccess.call(helper, new String[]{"setWidth"}, Math.addExact(((Number) width).intValue(), Math.multiplyExact(padding, 2)));
        return helper;
    }
    public static double scaledDimension(Object hud, boolean horizontal) {
        int pixels = number(hud, horizontal ? "getWindowWidth" : "getWindowHeight");
        int scale = number(hud, "getScaleFactor");
        if (scale <= 0) throw new IllegalStateException("GUI scale factor must be positive");
        return pixels / (double) scale;
    }
}
