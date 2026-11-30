package com.synapmc.mixin;

import com.synapmc.ClientMethods;
import com.synapmc.TickStartEvents;
import @CORE_PACKAGE@.core.MethodWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;


@Mixin(targets = "@CORE_PACKAGE@.client.api.library.impl.FClient", remap = false)
public abstract class ClientMixin {
    @Unique public String getOS() { return ClientMethods.getOS(); }
    @Unique public String jsVersion() { return ClientMethods.jsVersion(); }
    @Unique public boolean isFullscreen() { return ClientMethods.isFullscreen(); }
    @Unique public boolean toggleFullscreen(boolean enabled) { return ClientMethods.toggleFullscreen(enabled); }
    @Unique public void runAtTickStart(MethodWrapper<?, ?, ?, ?> callback) {
        java.util.Objects.requireNonNull(callback, "Tick-start callback is required");
        TickStartEvents.queue(callback, callback.getCtx());
    }
}
