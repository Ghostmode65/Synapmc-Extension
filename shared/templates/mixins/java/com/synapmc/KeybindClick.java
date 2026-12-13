package com.synapmc;

import @CORE_PACKAGE@.core.MethodWrapper;

/** Internal Java callback accepted by the unmodified native addButton API. */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class KeybindClick extends MethodWrapper {
    @Override public void accept(Object button) { KeybindButtons.arm(button); }
    @Override public void accept(Object button, Object screen) { accept(button); }
    @Override public Object apply(Object button) { accept(button); return button; }
    @Override public Object apply(Object button, Object screen) { return apply(button); }
    @Override public boolean test(Object button) { return false; }
    @Override public boolean test(Object button, Object screen) { return false; }
    @Override public void run() {}
    @Override public Object get() { return null; }
    @Override public int compare(Object first, Object second) { return 0; }
}
