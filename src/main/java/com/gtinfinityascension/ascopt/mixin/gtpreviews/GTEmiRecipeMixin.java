package com.gtinfinityascension.ascopt.mixin.gtpreviews;

import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.integration.emi.recipe.GTEmiRecipe;

import com.gtinfinityascension.ascopt.compat.gtceu.GTRecipeIngredients;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Populates GTEmiRecipe size and ingredients from GTRecipe without constructing GTRecipeWidget. */
@Mixin(value = GTEmiRecipe.class, remap = false)
public abstract class GTEmiRecipeMixin {

    @Inject(method = "<init>", at = @At("RETURN"))
    private void ascopt$ingredientsFromRecipe(GTRecipe recipe, EmiRecipeCategory category, CallbackInfo ci) {
        GTRecipeIngredients.fill(this, recipe);
    }
}
