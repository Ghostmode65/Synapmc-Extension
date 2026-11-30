package com.synapmc.mixin;

import com.synapmc.TradeMethods;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = {"@CORE_PACKAGE@.client.api.@HELPER_PACKAGE@.TradeOfferHelper", "@CORE_PACKAGE@.client.api.@HELPER_PACKAGE@.world.entity.TradeOfferHelper"}, remap = false)
public abstract class TradeOfferMixin {
    @Unique public boolean canTrade() { return TradeMethods.canTrade(this); }
}
