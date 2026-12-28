package com.synapmc.mixin;

import com.synapmc.ContainerBounds;
import com.synapmc.ScriptApiAccess;
import com.synapmc.InventorySearch;
import java.util.List;
import java.util.Map;
import @CORE_PACKAGE@.client.api.@HELPER_PACKAGE@.TextHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {"@CORE_PACKAGE@.client.api.classes.Inventory", "@CORE_PACKAGE@.client.api.classes.inventory.Inventory"}, remap = false)
public abstract class InventoryMixin {
    @Unique public List<Integer> find(Map<String, ?> filters) { return InventorySearch.find(this, filters); }
    @Unique public InventorySearch find() { return new InventorySearch(this); }
    @Unique public TextHelper synapmc$containerTitle() {
        return (TextHelper) ScriptApiAccess.wrapText(ScriptApiAccess.containerTitle(this), TextHelper.class);
    }
    @Unique public ContainerBounds containerBoundingBox() {
        return new ContainerBounds(ScriptApiAccess.field(this, "inventory"), "@CORE_PACKAGE@");
    }
    @Inject(method = "getSlotUnderMouse", at = @At("HEAD"), cancellable = true, remap = false)
    private void synapmc$closedInventory(CallbackInfoReturnable<Integer> cir) {
        Object inventory = ScriptApiAccess.field(this, "inventory");
        if (inventory == null || inventory != ScriptApiAccess.screen()) cir.setReturnValue(-1);
    }
    @Inject(method = "getSlotUnderMouse", at = @At("RETURN"), cancellable = true, remap = false)
    private void synapmc$missingSlot(CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValueI() < 0) cir.setReturnValue(-1);
    }
}
