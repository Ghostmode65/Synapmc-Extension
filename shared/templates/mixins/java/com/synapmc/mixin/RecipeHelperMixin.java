package com.synapmc.mixin;

import com.synapmc.VanillaRecipeAccess;
import com.synapmc.VanillaRecipes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = {"@CORE_PACKAGE@.client.api.@HELPER_PACKAGE@.RecipeHelper", "@CORE_PACKAGE@.client.api.@HELPER_PACKAGE@.inventory.RecipeHelper"}, remap = false)
public abstract class RecipeHelperMixin implements VanillaRecipeAccess {
    @Unique private VanillaRecipes.Entry synapmc$vanillaRecipe;
    @Unique public VanillaRecipes.Entry synapmc$getVanillaRecipe() { return synapmc$vanillaRecipe; }
    @Unique public void synapmc$setVanillaRecipe(VanillaRecipes.Entry recipe) { synapmc$vanillaRecipe = recipe; }
}
