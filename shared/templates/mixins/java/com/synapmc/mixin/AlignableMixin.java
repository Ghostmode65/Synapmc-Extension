package com.synapmc.mixin;

import com.synapmc.LayoutElement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "@CORE_PACKAGE@.client.api.classes.render.components.Alignable", remap = false)
public interface AlignableMixin extends LayoutElement {}
