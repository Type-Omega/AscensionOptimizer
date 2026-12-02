package com.gtinfinityascension.ascopt.gametest;

import com.gregtechceu.gtceu.api.recipe.GTRecipe;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;

import com.gtinfinityascension.ascopt.AscensionOptimizer;
import com.gtinfinityascension.ascopt.compat.gtceu.GTRecipeIngredients;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The deferred EMI ingredients follow GTCEu's page: chanced outputs keep their chance, non-consumed inputs and
 * programmed circuits are catalysts with chance 0, and no more contents than the page has slots.
 */
@GameTestHolder(AscensionOptimizer.MOD_ID)
@net.minecraftforge.gametest.PrefixGameTestTemplate(false)
public final class GtRecipeIngredientsGameTests {

    private GtRecipeIngredientsGameTests() {}

    @GameTest(template = "qa_empty_5x5", batch = "gtpreviews", timeoutTicks = 40)
    public static void chancesCatalystsAndSlotsMatchThePage(GameTestHelper h) {
        if (!ModList.get().isLoaded("emi")) {
            h.succeed();
            return;
        }
        int chanced = 0, catalysts = 0, checked = 0;
        for (Recipe<?> r : h.getLevel().getRecipeManager().getRecipes()) {
            if (!(r instanceof GTRecipe recipe)) continue;
            List<EmiIngredient> in = new ArrayList<>(), cat = new ArrayList<>();
            List<EmiStack> out = new ArrayList<>();
            GTRecipeIngredients.read(recipe, in, out, cat);
            checked++;
            for (EmiStack o : out) if (o.getChance() > 0 && o.getChance() < 1) chanced++;
            for (EmiIngredient c : cat) {
                h.assertTrue(c.getChance() == 0, recipe.getId() + ": catalyst " + c + " has chance " + c.getChance());
                catalysts++;
            }
            int itemOutSlots = recipe.recipeType.getMaxOutputs(
                    com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability.CAP);
            int fluidOutSlots = recipe.recipeType.getMaxOutputs(
                    com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability.CAP);
            h.assertTrue(out.size() <= itemOutSlots + fluidOutSlots,
                    recipe.getId() + ": " + out.size() + " outputs for " + (itemOutSlots + fluidOutSlots) + " slots");
        }
        h.assertTrue(checked > 100, "GTCEu recipes loaded: " + checked);
        h.assertTrue(chanced > 0, "some outputs keep a chance below 100 %");
        h.assertTrue(catalysts > 0, "some non-consumed inputs are catalysts");
        h.succeed();
    }
}
