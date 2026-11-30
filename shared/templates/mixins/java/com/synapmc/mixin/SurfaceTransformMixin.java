package com.synapmc.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Older cores have a nested surface; surfaceBuilder uses the standalone class. */
@Pseudo
@Mixin(targets = "@CORE_PACKAGE@.client.api.classes.render.components3d.Surface", remap = false)
public abstract class SurfaceTransformMixin {}
