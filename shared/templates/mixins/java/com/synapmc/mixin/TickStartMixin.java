package com.synapmc.mixin;

import com.synapmc.TickStartEvents;
import com.synapmc.ScrollWidgetInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "@MINECRAFT_CLASS@", remap = false)
public abstract class TickStartMixin {
    @Inject(method = "@MINECRAFT_TICK@()V", at = @At("HEAD"), remap = false)
    private void synapmc$tickStart(CallbackInfo ci) {
        TickStartEvents.onTickStart();
        ScrollWidgetInput.tick();
    }
}
