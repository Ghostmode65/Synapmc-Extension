package com.synapmc.mixin;

import com.synapmc.ScriptApiAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = {"@CORE_PACKAGE@.client.api.@HELPER_PACKAGE@.BlockPosHelper", "@CORE_PACKAGE@.client.api.@HELPER_PACKAGE@.world.BlockPosHelper"}, remap = false)
public abstract class BlockPosMixin {
    @Unique public Object getCenter() { return getCenter(0.5); }
    @Unique public Object getCenter(double yOffset) { return ScriptApiAccess.center(this, yOffset); }
}
