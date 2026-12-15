package com.typeomega.ascopt.gametest;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reference for the F1 recipe lookup: a plain scan over every recipe of a type, with no index.
 * <p>
 * EN: GTCEu's RecipeDB only checks that each input is present; amounts are checked later by matchRecipe. The oracle
 * does the same, so any lookup we write must return exactly this set. Recipes that need inputs other than items and
 * fluids are left out of both sides, because the map lookup cannot offer them.
 * PT: o RecipeDB do GTCEu só confere se cada entrada está presente; quantidades ficam para o matchRecipe. O oráculo
 * faz o mesmo, então qualquer busca nossa tem que devolver exatamente este conjunto. Receitas que pedem entradas além
 * de item e fluido ficam fora dos dois lados, porque a busca por mapa não consegue oferecê-las.
 * ZH: GTCEu 的 RecipeDB 只检查每个输入是否存在，数量由 matchRecipe 之后检查。本参照实现同样处理，因此我们写的任何查找
 * 都必须返回完全相同的集合。需要物品和流体以外输入的配方两边都排除，因为基于映射的查找无法提供这些输入。
 */
final class RecipeLookupOracle {

    private RecipeLookupOracle() {}

    static List<GTRecipe> recipesOf(RecipeManager manager, GTRecipeType type) {
        List<GTRecipe> out = new ArrayList<>();
        for (var r : manager.getRecipes()) {
            if (r instanceof GTRecipe g && g.recipeType == type && onlyItemsAndFluids(g)) out.add(g);
        }
        return out;
    }

    static boolean onlyItemsAndFluids(GTRecipe recipe) {
        for (RecipeCapability<?> cap : recipe.inputs.keySet()) {
            if (cap != ItemRecipeCapability.CAP && cap != FluidRecipeCapability.CAP) return false;
        }
        return !recipe.inputs.isEmpty();
    }

    static Set<GTRecipe> matches(List<GTRecipe> recipes, List<ItemStack> items, List<FluidStack> fluids) {
        Set<GTRecipe> out = new LinkedHashSet<>();
        for (GTRecipe r : recipes) if (accepts(r, items, fluids)) out.add(r);
        return out;
    }

    static boolean accepts(GTRecipe recipe, List<ItemStack> items, List<FluidStack> fluids) {
        for (Content c : recipe.inputs.getOrDefault(ItemRecipeCapability.CAP, List.of())) {
            if (!(c.content instanceof Ingredient ing) || items.stream().noneMatch(ing)) return false;
        }
        for (Content c : recipe.inputs.getOrDefault(FluidRecipeCapability.CAP, List.of())) {
            if (!(c.content instanceof FluidIngredient ing) || fluids.stream().noneMatch(ing::test)) return false;
        }
        return true;
    }

    /** One stack per input, as a machine holding exactly this recipe would. Null if an input has no example. */
    static Map<RecipeCapability<?>, List<Object>> inputsFor(GTRecipe recipe, List<ItemStack> items,
                                                            List<FluidStack> fluids) {
        for (Content c : recipe.inputs.getOrDefault(ItemRecipeCapability.CAP, List.of())) {
            ItemStack[] stacks = c.content instanceof Ingredient ing ? ing.getItems() : new ItemStack[0];
            if (stacks.length == 0) return null;
            items.add(stacks[0].copy());
        }
        for (Content c : recipe.inputs.getOrDefault(FluidRecipeCapability.CAP, List.of())) {
            FluidStack[] stacks = c.content instanceof FluidIngredient ing ? ing.getStacks() : new FluidStack[0];
            if (stacks.length == 0) return null;
            fluids.add(stacks[0].copy());
        }
        return asMap(items, fluids);
    }

    static Map<RecipeCapability<?>, List<Object>> asMap(List<ItemStack> items, List<FluidStack> fluids) {
        return Map.of(ItemRecipeCapability.CAP, new ArrayList<>(items), FluidRecipeCapability.CAP,
                new ArrayList<>(fluids));
    }
}
