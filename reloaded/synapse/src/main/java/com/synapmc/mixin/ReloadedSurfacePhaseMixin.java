package com.synapmc.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = {"net.minecraft.client.renderer.feature.phase.SimpleFeatureRenderPhase",
        "net.minecraft.client.renderer.feature.phase.TranslucentFeatureRenderPhase"}, remap = false)
public abstract class ReloadedSurfacePhaseMixin {}
