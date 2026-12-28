package com.synapmc.mixin;

import com.synapmc.KeybindButtons;
import com.synapmc.KeybindClick;
import com.synapmc.ScriptApiAccess;
import @CORE_PACKAGE@.core.MethodWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(targets = "@SCREEN_CLASS@", remap = false)
public abstract class KeybindScreenMixin {
    @Unique public Object addKeybindButton() { return addKeybindButton(null); }
    @Unique public Object addKeybindButton(MethodWrapper<String, Object, ?, ?> callback) {
        return addKeybindButton(0, 0, 100, 20, callback);
    }
    @Unique public Object addKeybindButton(int x, int y, int width, int height) {
        return addKeybindButton(x, y, width, height, null);
    }
    @Unique public Object addKeybindButton(int x, int y, int width, int height, MethodWrapper<String, Object, ?, ?> callback) {
        Object button = ScriptApiAccess.call(this, new String[]{"addButton"}, x, y, width, height, "Press a key", new KeybindClick());
        return KeybindButtons.attach(this, button, callback);
    }
}
