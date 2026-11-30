package com.synapmc.mixin;

import com.synapmc.TradeMethods;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = {"@CORE_PACKAGE@.client.api.classes.VillagerInventory", "@CORE_PACKAGE@.client.api.classes.inventory.VillagerInventory"}, remap = false)
public abstract class VillagerTradeMixin {
    @Unique public Object findTrade(String nameOrId, boolean select) { return TradeMethods.findTrade(this, nameOrId, select); }
}
