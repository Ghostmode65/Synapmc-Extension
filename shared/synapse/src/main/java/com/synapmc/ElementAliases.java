package com.synapmc;

/** Short forms that delegate to native element setters and parent removal. */
public final class ElementAliases {
    private ElementAliases() {}

    public static Object rotate(Object element, double rotation, Boolean center) {
        ScriptApiAccess.call(element, new String[]{"setRotateCenter"}, center == null || center);
        ScriptApiAccess.call(element, new String[]{"setRotation"}, rotation);
        return element;
    }

    public static Object remove(Object element) {
        Object parent = ScriptApiAccess.field(element, "parent");
        if (parent != null) ScriptApiAccess.call(parent, new String[]{"removeElement"}, element);
        return element;
    }
}
