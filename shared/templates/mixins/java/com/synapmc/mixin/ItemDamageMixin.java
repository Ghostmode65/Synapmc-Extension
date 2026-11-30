package com.synapmc.mixin;

import com.synapmc.EntityItemMethods;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = {"@CORE_PACKAGE@.client.api.@HELPER_PACKAGE@.ItemStackHelper", "@CORE_PACKAGE@.client.api.@HELPER_PACKAGE@.inventory.ItemStackHelper"}, remap = false)
public abstract class ItemDamageMixin {
    @Unique public boolean isDamaged(double percentage) { return EntityItemMethods.isDamaged(this, percentage); }
}
