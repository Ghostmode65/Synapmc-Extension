package com.synapmc.mixin;

import com.synapmc.AlignmentErrorDisplay;
import @CORE_PACKAGE@.core.language.BaseWrappedException;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets="@CORE_PACKAGE@.core.Core",remap=false)
public abstract class AlignmentErrorMixin {
    @Inject(method="wrapException",at=@At("RETURN"),cancellable=true,remap=false)
    private void synapmc$alignmentError(Throwable error,CallbackInfoReturnable<BaseWrappedException<?>> cir) {
        BaseWrappedException<?> original=cir.getReturnValue();
        BaseWrappedException<?> simplified=AlignmentErrorDisplay.simplify(error,original);
        if (simplified!=original) cir.setReturnValue(simplified);
    }
}
