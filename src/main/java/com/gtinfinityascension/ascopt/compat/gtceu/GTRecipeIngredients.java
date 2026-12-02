package com.gtinfinityascension.ascopt.compat.gtceu;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.integration.xei.entry.fluid.FluidEntryList;
import com.gregtechceu.gtceu.integration.xei.entry.item.ItemEntryList;

import com.lowdragmc.lowdraglib.utils.Size;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.gtinfinityascension.ascopt.AscensionOptimizer;
import com.gtinfinityascension.ascopt.mixin.gtpreviews.ModularEmiRecipeAccessor;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Extracts EMI size, inputs, outputs, and catalysts directly from a {@link GTRecipe} without building UI widgets. */
public final class GTRecipeIngredients {

    private GTRecipeIngredients() {}

    public static void fill(Object emiRecipe, GTRecipe recipe) {
        try {
            ModularEmiRecipeAccessor acc = (ModularEmiRecipeAccessor) emiRecipe;
            Size size = recipe.recipeType.getRecipeUI().getJEISize();
            acc.ascopt$setWidth(size.width);
            acc.ascopt$setHeight(size.height);

            List<EmiIngredient> inputs = acc.ascopt$inputs();
            List<EmiStack> outputs = acc.ascopt$outputs();
            List<EmiIngredient> catalysts = acc.ascopt$catalysts();

            collect(recipe, recipe.inputs, IO.IN, inputs, outputs, catalysts);
            collect(recipe, recipe.tickInputs, IO.IN, inputs, outputs, catalysts);
            collect(recipe, recipe.outputs, IO.OUT, inputs, outputs, catalysts);
            collect(recipe, recipe.tickOutputs, IO.OUT, inputs, outputs, catalysts);
        } catch (RuntimeException e) {
            AscensionOptimizer.LOGGER.warn("Could not read ingredients of {} for EMI", recipe.getId(), e);
        }
    }

    private static void collect(GTRecipe recipe, Map<RecipeCapability<?>, List<Content>> map, IO io,
                                List<EmiIngredient> inputs, List<EmiStack> outputs, List<EmiIngredient> catalysts) {
        if (map == null || map.isEmpty()) return;

        List<Content> items = map.get(ItemRecipeCapability.CAP);
        if (items != null && !items.isEmpty()) {
            List<Object> entries = ItemRecipeCapability.CAP.createXEIContainerContents(items, recipe, io);
            int limit = Math.min(items.size(), entries.size());
            for (int i = 0; i < limit; i++) {
                if (!(entries.get(i) instanceof ItemEntryList list) || list.isEmpty()) continue;
                List<ItemStack> stacks = list.getStacks();
                List<EmiStack> emiStacks = new ArrayList<>(stacks.size());
                for (ItemStack stack : stacks) emiStacks.add(EmiStack.of(stack));
                addIngredient(items.get(i), io, EmiIngredient.of(emiStacks), inputs, outputs, catalysts);
            }
        }

        List<Content> fluids = map.get(FluidRecipeCapability.CAP);
        if (fluids != null && !fluids.isEmpty()) {
            List<Object> entries = FluidRecipeCapability.CAP.createXEIContainerContents(fluids, recipe, io);
            int limit = Math.min(fluids.size(), entries.size());
            for (int i = 0; i < limit; i++) {
                if (!(entries.get(i) instanceof FluidEntryList list) || list.isEmpty()) continue;
                List<FluidStack> stacks = list.getStacks();
                List<EmiStack> emiStacks = new ArrayList<>(stacks.size());
                for (FluidStack fs : stacks) emiStacks.add(EmiStack.of(fs.getFluid(), fs.getTag(), fs.getAmount()));
                addIngredient(fluids.get(i), io, EmiIngredient.of(emiStacks), inputs, outputs, catalysts);
            }
        }
    }

    private static void addIngredient(Content content, IO io, EmiIngredient ingredient,
                                      List<EmiIngredient> inputs, List<EmiStack> outputs,
                                      List<EmiIngredient> catalysts) {
        if (ingredient.isEmpty()) return;
        if (io == IO.OUT) {
            List<EmiStack> stacks = ingredient.getEmiStacks();
            if (!stacks.isEmpty()) outputs.add(stacks.get(0));
        } else if (content.chance == 0) {
            catalysts.add(ingredient);
        } else {
            inputs.add(ingredient);
        }
    }
}
