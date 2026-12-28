package com.synapmc.mixin;

import @CORE_PACKAGE@.client.api.classes.TextBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "@CORE_PACKAGE@.client.api.classes.TextBuilder", remap = false)
public abstract class TextBuilderColorMixin {
    @Shadow public abstract TextBuilder withColor(int red, int green, int blue);

    @Inject(method = "withColor(I)L@CORE_INTERNAL@/client/api/classes/TextBuilder;", at = @At("HEAD"), cancellable = true, remap = false)
    private void synapmc$packedColor(int color, CallbackInfoReturnable<TextBuilder> callback) {
        if (color >= 0 && color <= 0xffffff)
            callback.setReturnValue(withColor((color >>> 16) & 255, (color >>> 8) & 255, color & 255));
    }
}
