package com.synapmc.mixin;

import com.synapmc.KeybindButtons;
import com.synapmc.ScriptApiAccess;
import com.synapmc.ScrollWidgetInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Applied after JsMacros, so the HEAD injection precedes its existing global Key handler.
@Mixin(targets = "@KEYBOARD_CLASS@", priority = 900, remap = false)
public abstract class KeybindKeyboardMixin {
    @Inject(method = "@KEYBOARD_KEY_METHOD@", at = @At("HEAD"), cancellable = true, remap = false)
    private void synapmc$keybindPress(@KEYBOARD_KEY_PARAMETERS@, CallbackInfo ci) {
        if (KeybindButtons.activeWindow(window) && (@KEYBOARD_KEY_CALL@ || @SCROLL_WIDGET_KEY_CALL@)) ci.cancel();
    }
    @Inject(method = "@KEYBOARD_CHAR_METHOD@", at = @At("HEAD"), cancellable = true, remap = false)
    private void synapmc$keybindCharacter(@KEYBOARD_CHAR_PARAMETERS@, CallbackInfo ci) {
        if (KeybindButtons.activeWindow(window) && (KeybindButtons.character(window) || @SCROLL_WIDGET_CHAR_CALL@)) ci.cancel();
    }
}
