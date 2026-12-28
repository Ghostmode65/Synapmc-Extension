package com.synapmc.mixin;

import com.synapmc.ScrollDrawMethods;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = {"@CORE_PACKAGE@.client.api.sharedinterfaces.IDraw2D", "@CORE_PACKAGE@.client.api.classes.render.IDraw2D"}, remap=false)
public interface ScrollDrawMixin extends ScrollDrawMethods {}
