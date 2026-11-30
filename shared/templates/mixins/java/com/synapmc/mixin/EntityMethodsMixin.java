package com.synapmc.mixin;

import com.synapmc.EntityItemMethods;
import com.synapmc.EntityGroundMethods;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = {"@CORE_PACKAGE@.client.api.@HELPER_PACKAGE@.EntityHelper", "@CORE_PACKAGE@.client.api.@HELPER_PACKAGE@.world.entity.EntityHelper"}, remap = false)
public abstract class EntityMethodsMixin {
    @Unique public boolean isMob() { return EntityItemMethods.isMob(this); }
    @Unique public boolean isPassive() { return EntityItemMethods.isPassive(this); }
    @Unique public Object closestEntity(String entityType, double distance) { return EntityItemMethods.closestEntity(this, entityType, distance); }
    @Unique public Object findGroundBlock() { return findGroundBlock(null); }
    @Unique public Object findGroundBlock(Double maximumDistance) { return EntityGroundMethods.find(this, maximumDistance, "@CORE_PACKAGE@"); }
}
