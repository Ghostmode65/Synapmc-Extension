package com.synapmc.mixin;

import com.synapmc.VanillaRecipes;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = {"@CORE_PACKAGE@.client.api.classes.Inventory", "@CORE_PACKAGE@.client.api.classes.inventory.RecipeInventory"}, remap = false)
public abstract class RecipeInventoryMixin {
    @Unique public List<?> getVanillaRecipes() { return VanillaRecipes.recipes("@CORE_PACKAGE@"); }
    @Unique public Object getVanillaRecipe(String id) { return VanillaRecipes.recipe("@CORE_PACKAGE@", id); }
}
