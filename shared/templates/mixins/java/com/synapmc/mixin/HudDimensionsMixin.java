package com.synapmc.mixin;

import com.synapmc.UiLayout;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(targets = "@CORE_PACKAGE@.client.api.library.impl.FHud", remap = false)
public abstract class HudDimensionsMixin {
    @Unique public double getScaledWidth() { return UiLayout.scaledDimension(this, true); }
    @Unique public double getScaledHeight() { return UiLayout.scaledDimension(this, false); }
}
