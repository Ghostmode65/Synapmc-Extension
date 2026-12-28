package com.synapmc.mixin;

import com.synapmc.DrawTextClicks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs before native gameplay, screen, and global script mouse handlers. */
@Mixin(targets = "@MOUSE_CLASS@", priority = 900, remap = false)
public abstract class DrawTextMouseMixin {
    @Inject(method = "@MOUSE_BUTTON_METHOD@", at = @At("HEAD"), cancellable = true, remap = false)
    private void synapmc$drawTextClick(@MOUSE_BUTTON_PARAMETERS@, CallbackInfo ci) {
        if (DrawTextClicks.mouse(this,window,@MOUSE_BUTTON_VALUE@,action,"@CORE_PACKAGE@")) ci.cancel();
    }
}
