package com.synapmc.mixin;

import com.synapmc.ServerAddress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(targets = "@CORE_PACKAGE@.client.api.library.impl.FWorld", remap = false)
public abstract class WorldMixin {
    @Shadow public abstract String getCurrentServerAddress();
    @Unique public ServerAddress synapmc$serverAddress() { return ServerAddress.parse(getCurrentServerAddress()); }
}
