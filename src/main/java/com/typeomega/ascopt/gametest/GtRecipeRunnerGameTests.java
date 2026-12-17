package com.typeomega.ascopt.gametest;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeCapabilityHolder;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.machine.trait.RecipeHandlerGroupDistinctness;
import com.gregtechceu.gtceu.api.machine.trait.RecipeHandlerList;
import com.gregtechceu.gtceu.api.recipe.ActionResult;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeRunner;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

import net.minecraft.core.BlockPos;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;

import com.typeomega.ascopt.AscensionOptimizer;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Verifies the {@code gtreciperunner} single-handler fast-path for {@link RecipeRunner#handle}
 * in both {@code BUS_INDISTINCT} and {@code BUS_DISTINCT} modes, plus failure without consumption.
 */
@GameTestHolder(AscensionOptimizer.MOD_ID)
@net.minecraftforge.gametest.PrefixGameTestTemplate(false)
public final class GtRecipeRunnerGameTests {

    private GtRecipeRunnerGameTests() {}

    @GameTest(template = "qa_empty_5x5", batch = "gtreciperunner", timeoutTicks = 100)
    public static void singleHandlerFastPathConsumesAndFailsCleanly(GameTestHelper h) {
        GTRecipe sample = RecipeLookupOracle
                .recipesOf(h.getLevel().getRecipeManager(), GTRecipeTypes.MACERATOR_RECIPES)
                .stream()
                .filter(r -> r.getInputContents(ItemRecipeCapability.CAP).size() == 1)
                .findFirst()
                .orElse(null);
        h.assertTrue(sample != null, "expected a 1-item macerator recipe");

        var content = sample.getInputContents(ItemRecipeCapability.CAP).get(0);
        ItemStack[] matching = ItemRecipeCapability.CAP.of(content.content).getItems();
        h.assertTrue(matching.length > 0, "expected non-empty ingredient");
        ItemStack input = matching[0].copy();

        BlockPos pos = new BlockPos(1, 2, 1);
        h.setBlock(pos, GTMachines.MACERATOR[GTValues.LV].defaultBlockState());
        MetaMachine machine = MetaMachine.getMachine(h.getLevel(), h.absolutePos(pos));
        h.assertTrue(machine != null, "expected macerator MetaMachine");

        NotifiableItemStackHandler inv = new NotifiableItemStackHandler(machine, 1, IO.IN, IO.IN);
        inv.setStackInSlot(0, input.copy());
        RecipeHandlerList list = RecipeHandlerList.of(IO.IN, inv);
        list.setGroup(RecipeHandlerGroupDistinctness.BUS_DISTINCT);

        Map<IO, List<RecipeHandlerList>> proxies = new EnumMap<>(IO.class);
        proxies.put(IO.IN, List.of(list));
        IRecipeCapabilityHolder holder = new IRecipeCapabilityHolder() {
            @Override
            public Map<IO, List<RecipeHandlerList>> getCapabilitiesProxy() {
                return proxies;
            }

            @Override
            public Map<IO, Map<com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability<?>, List<com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler<?>>>> getCapabilitiesFlat() {
                return Map.of();
            }
        };

        ActionResult sim = new RecipeRunner(sample, IO.IN, false, holder, Map.of(), true).handle(sample.inputs);
        h.assertTrue(sim.isSuccess(), "simulated run should succeed");
        h.assertTrue(inv.getStackInSlot(0).getCount() == input.getCount(), "simulated run must not consume");

        ActionResult real = new RecipeRunner(sample, IO.IN, false, holder, Map.of(), false).handle(sample.inputs);
        h.assertTrue(real.isSuccess(), "real run should succeed");
        h.assertTrue(inv.getStackInSlot(0).isEmpty(), "real run must consume input");

        inv.setStackInSlot(0, new ItemStack(Items.BEDROCK, 1));
        ActionResult fail = new RecipeRunner(sample, IO.IN, false, holder, Map.of(), false).handle(sample.inputs);
        h.assertTrue(!fail.isSuccess(), "mismatched input must fail");
        h.assertTrue(inv.getStackInSlot(0).getCount() == 1, "failed run must not consume");
        h.succeed();
    }
}
