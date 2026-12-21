package com.typeomega.ascopt.gametest;

import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.gametest.GameTestHolder;

import com.typeomega.ascopt.AscensionOptimizer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * F1 parity contract, step one: GTCEu's own RecipeDB must agree with {@link RecipeLookupOracle} on real pack recipes
 * (LV–HV machines and the EBF). Any faster lookup has to pass the same cases before it can replace the original.
 */
@GameTestHolder(AscensionOptimizer.MOD_ID)
@net.minecraftforge.gametest.PrefixGameTestTemplate(false)
public final class RecipeLookupParityGameTests {

    private static final int SAMPLE_PER_TYPE = 60;

    private RecipeLookupParityGameTests() {}

    private static List<GTRecipeType> types() {
        return List.of(GTRecipeTypes.MACERATOR_RECIPES, GTRecipeTypes.ASSEMBLER_RECIPES,
                GTRecipeTypes.CHEMICAL_RECIPES, GTRecipeTypes.ELECTROLYZER_RECIPES, GTRecipeTypes.MIXER_RECIPES,
                GTRecipeTypes.CENTRIFUGE_RECIPES, GTRecipeTypes.BLAST_RECIPES, GTRecipeTypes.CUTTER_RECIPES,
                GTRecipeTypes.PACKER_RECIPES);
    }

    /** Every recipe RecipeDB offers before the predicate accepts one; the predicate here accepts none. */
    private static List<GTRecipe> dbAll(GTRecipeType type, List<ItemStack> items, List<FluidStack> fluids) {
        List<GTRecipe> seen = new ArrayList<>();
        GTRecipe found = type.db().find(RecipeLookupOracle.asMap(items, fluids), r -> {
            seen.add(r);
            return false;
        });
        if (found != null) throw new IllegalStateException("predicate rejected everything, got " + found.getId());
        return seen;
    }

    private static String compare(GTRecipeType type, String label, List<GTRecipe> all, List<ItemStack> items,
                                  List<FluidStack> fluids) {
        List<GTRecipe> db = dbAll(type, items, fluids);
        Set<GTRecipe> dbSet = new LinkedHashSet<>(db);
        if (dbSet.size() != db.size()) return label + ": RecipeDB offered a recipe twice";
        Set<GTRecipe> oracle = RecipeLookupOracle.matches(all, items, fluids);
        if (dbSet.equals(oracle)) return null;
        Set<GTRecipe> onlyDb = new LinkedHashSet<>(dbSet), onlyOracle = new LinkedHashSet<>(oracle);
        onlyDb.removeAll(oracle);
        onlyOracle.removeAll(dbSet);
        return label + " items=" + items + " fluids=" + fluids + " onlyDb=" + ids(onlyDb) + " onlyOracle=" +
                ids(onlyOracle);
    }

    private static List<String> ids(Set<GTRecipe> set) {
        return set.stream().limit(3).map(r -> r.getId().toString()).toList();
    }

    @GameTest(template = "qa_empty_5x5", batch = "recipedb", timeoutTicks = 400)
    public static void recipeDbMatchesPlainScan(GameTestHelper h) {
        int exact = 0, permuted = 0, missing = 0, emptyCases = 0;
        for (GTRecipeType type : types()) {
            List<GTRecipe> all = RecipeLookupOracle.recipesOf(h.getLevel().getRecipeManager(), type);
            h.assertTrue(!all.isEmpty(), type.registryName + " has recipes");

            String div = compare(type, type.registryName + " empty", all, List.of(), List.of());
            h.assertTrue(div == null, String.valueOf(div));
            emptyCases++;

            int step = Math.max(1, all.size() / SAMPLE_PER_TYPE);
            for (int i = 0; i < all.size(); i += step) {
                GTRecipe recipe = all.get(i);
                List<ItemStack> items = new ArrayList<>();
                List<FluidStack> fluids = new ArrayList<>();
                if (RecipeLookupOracle.inputsFor(recipe, items, fluids) == null) continue;

                div = compare(type, recipe.getId() + " exact", all, items, fluids);
                h.assertTrue(div == null, String.valueOf(div));
                h.assertTrue(dbAll(type, items, fluids).contains(recipe), recipe.getId() + " finds itself");
                exact++;

                List<ItemStack> revItems = new ArrayList<>(items);
                List<FluidStack> revFluids = new ArrayList<>(fluids);
                Collections.reverse(revItems);
                Collections.reverse(revFluids);
                div = compare(type, recipe.getId() + " permuted", all, revItems, revFluids);
                h.assertTrue(div == null, String.valueOf(div));
                permuted++;

                if (items.size() + fluids.size() > 1) {
                    List<ItemStack> fewer = new ArrayList<>(items);
                    List<FluidStack> fewerFluids = new ArrayList<>(fluids);
                    if (!fewer.isEmpty()) fewer.remove(0);
                    else fewerFluids.remove(0);
                    div = compare(type, recipe.getId() + " one input missing", all, fewer, fewerFluids);
                    h.assertTrue(div == null, String.valueOf(div));
                    missing++;
                }
            }
        }
        List<GTRecipeType> cTypes = new ArrayList<>();
        List<java.util.Map<com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability<?>, List<Object>>> cMaps = new ArrayList<>();
        for (GTRecipeType type : types()) {
            List<GTRecipe> all = RecipeLookupOracle.recipesOf(h.getLevel().getRecipeManager(), type);
            for (int i = 0; i < all.size(); i += Math.max(1, all.size() / SAMPLE_PER_TYPE)) {
                var map = RecipeLookupOracle.inputsFor(all.get(i), new ArrayList<>(), new ArrayList<>());
                if (map == null) continue;
                cTypes.add(type);
                cMaps.add(map);
            }
        }
        long t0 = System.nanoTime();
        for (int round = 0; round < 50; round++)
            for (int i = 0; i < cMaps.size(); i++) cTypes.get(i).db().find(cMaps.get(i), r -> true);
        long calls = 50L * cMaps.size();
        AscensionOptimizer.LOGGER.info("RecipeDB timing: {} finds, {} ns/find", calls,
                (System.nanoTime() - t0) / Math.max(1, calls));
        h.assertTrue(exact > 0 && permuted > 0 && missing > 0 && emptyCases > 0,
                "every group has cases: exact=" + exact + " permuted=" + permuted + " missing=" + missing);
        AscensionOptimizer.LOGGER.info("RecipeDB parity: exact={} permuted={} missing={} empty={}", exact, permuted,
                missing, emptyCases);
        h.succeed();
    }

    @GameTest(template = "qa_empty_5x5", batch = "recipedb", timeoutTicks = 200)
    public static void recipeDbRespectsPredicateRejectionAndOrder(GameTestHelper h) {
        int checked = 0;
        for (GTRecipeType type : List.of(GTRecipeTypes.CUTTER_RECIPES, GTRecipeTypes.ASSEMBLER_RECIPES)) {
            List<GTRecipe> all = RecipeLookupOracle.recipesOf(h.getLevel().getRecipeManager(), type);
            for (GTRecipe r : all) {
                List<ItemStack> items = new ArrayList<>();
                List<FluidStack> fluids = new ArrayList<>();
                var map = RecipeLookupOracle.inputsFor(r, items, fluids);
                if (map == null) continue;
                List<GTRecipe> offered = dbAll(type, items, fluids);
                if (offered.size() < 2) continue;

                GTRecipe first = offered.get(0);
                GTRecipe second = offered.get(1);
                GTRecipe accepted = type.db().find(map, cand -> cand != first);
                h.assertTrue(accepted == second,
                        type.registryName + ": rejecting first should yield second (" + second.getId() + "), got " +
                                (accepted == null ? "null" : accepted.getId()));
                checked++;
                if (checked >= 10) break;
            }
        }
        h.assertTrue(checked > 0, "expected at least 1 multi-candidate case");
        h.succeed();
    }
}
