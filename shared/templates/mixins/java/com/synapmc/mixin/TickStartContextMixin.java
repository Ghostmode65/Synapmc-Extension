package com.synapmc.mixin;

import com.synapmc.TickStartEvents;
import java.util.Set;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "@CORE_PACKAGE@.core.language.BaseScriptContext", remap = false)
public abstract class TickStartContextMixin {
    @Inject(method = "getBoundThreads()Ljava/util/Set;", at = @At("RETURN"), cancellable = true, remap = false)
    private void synapmc$protectTickStartThread(CallbackInfoReturnable<Set<Thread>> cir) {
        Set<Thread> safe = TickStartEvents.closingThreads(this, cir.getReturnValue());
        if (safe != cir.getReturnValue()) cir.setReturnValue(safe);
    }
}
