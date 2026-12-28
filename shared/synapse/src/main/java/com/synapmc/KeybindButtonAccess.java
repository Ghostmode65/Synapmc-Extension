package com.synapmc;

/** State attached to the original JsMacros helper, preserving all its native methods. */
public interface KeybindButtonAccess {
    KeybindButtons.State synapmc$keybindState();
    void synapmc$keybindState(KeybindButtons.State state);
    default String getKey() {
        KeybindButtons.State state = synapmc$keybindState();
        return state == null ? null : state.key();
    }
    default Object setKey(String key) {
        KeybindButtons.setKey(this, key);
        return this;
    }
    default boolean isWaitingForKey() {
        KeybindButtons.State state = synapmc$keybindState();
        return state != null && state.waiting();
    }
}
