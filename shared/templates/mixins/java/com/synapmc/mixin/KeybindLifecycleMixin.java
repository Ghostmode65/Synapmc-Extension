package com.synapmc.mixin;

import com.synapmc.KeybindButtons;
import com.synapmc.ScriptApiAccess;
import com.synapmc.ScrollWidgetInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The central switch also covers screens whose removed() override never calls its parent. */
@Mixin(targets = "@SCREEN_SWITCH_CLASS@", remap = false)
public abstract class KeybindLifecycleMixin {
    @Inject(method = "@SCREEN_SWITCH_METHOD@", at = @At("HEAD"), remap = false)
    private void synapmc$cancelKeySelection(@Coerce Object nextScreen, CallbackInfo ci) {
        KeybindButtons.cancel(ScriptApiAccess.screen());
        ScrollWidgetInput.screenChanged();
    }
}
