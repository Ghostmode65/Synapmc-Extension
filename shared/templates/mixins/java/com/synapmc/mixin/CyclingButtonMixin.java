package com.synapmc.mixin;

import com.synapmc.ScriptApiAccess;
import @CORE_PACKAGE@.client.api.@HELPER_PACKAGE@.TextHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = "@CORE_PACKAGE@.client.api.@HELPER_PACKAGE@.screen.CyclingButtonWidgetHelper", remap = false)
public abstract class CyclingButtonMixin {
    @Unique public TextHelper getLargestTextWidth() { return (TextHelper) ScriptApiAccess.wrapText(ScriptApiAccess.largestText(this), TextHelper.class); }
}
