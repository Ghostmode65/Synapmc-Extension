package com.synapmc;

/** Private backing data for a native RecipeHelper used for vanilla recipe inspection. */
public interface VanillaRecipeAccess {
    VanillaRecipes.Entry synapmc$getVanillaRecipe();
    void synapmc$setVanillaRecipe(VanillaRecipes.Entry recipe);
}
