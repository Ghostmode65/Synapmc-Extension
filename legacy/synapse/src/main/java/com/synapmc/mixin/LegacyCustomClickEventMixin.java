package com.synapmc.mixin;

import org.spongepowered.asm.mixin.Mixin;

/** Marker for the equality repair; the plugin preserves existing upstream overrides. */
@Mixin(targets = "xyz.wagyourtail.jsmacros.client.access.CustomClickEvent", remap = false)
public abstract class LegacyCustomClickEventMixin {}
