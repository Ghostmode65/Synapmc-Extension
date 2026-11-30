package com.synapmc.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** The plugin checks the upstream renderer before adding missing drawing steps. */
@Pseudo
@Mixin(targets = "@GUI_PACKAGE@.elements.Slider", remap = false)
public abstract class SliderRenderMixin {}
