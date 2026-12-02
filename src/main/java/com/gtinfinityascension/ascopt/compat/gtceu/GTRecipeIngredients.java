package com.gtinfinityascension.ascopt.compat.gtceu;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.data.DimensionMarker;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeCondition;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.ResearchData;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.ingredient.IntCircuitIngredient;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.recipe.condition.DimensionCondition;
import com.gregtechceu.gtceu.common.recipe.condition.ResearchCondition;
import com.gregtechceu.gtceu.config.ConfigHolder;
import com.gregtechceu.gtceu.integration.xei.entry.fluid.FluidEntryList;
import com.gregtechceu.gtceu.integration.xei.entry.item.ItemEntryList;
import com.gregtechceu.gtceu.utils.ResearchManager;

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

            read(recipe, acc.ascopt$inputs(), acc.ascopt$outputs(), acc.ascopt$catalysts());
        } catch (RuntimeException e) {
            AscensionOptimizer.LOGGER.warn("Could not read ingredients of {} for EMI", recipe.getId(), e);
        }
    }

    /** What GTCEu's page shows for {@code recipe}, split as EMI reads it from the page's slots. */
    public static void read(GTRecipe recipe, List<EmiIngredient> inputs, List<EmiStack> outputs,
                            List<EmiIngredient> catalysts) {
        collect(recipe, merge(recipe.inputs, recipe.tickInputs), IO.IN, inputs, outputs, catalysts);
        collect(recipe, merge(recipe.outputs, recipe.tickOutputs), IO.OUT, inputs, outputs, catalysts);
        research(recipe, catalysts);
        dimensionMarkers(recipe, inputs);
    }

    /** The dimension marker GTCEu's page shows as an input slot for each dimension condition. */
    private static void dimensionMarkers(GTRecipe recipe, List<EmiIngredient> inputs) {
        for (RecipeCondition<?> condition : recipe.conditions) {
            if (condition.getTooltips() == null || !(condition instanceof DimensionCondition dim)) continue;
            DimensionMarker marker = GTRegistries.DIMENSION_MARKERS.getOrDefault(dim.getDimension().location(),
                    new DimensionMarker(99, () -> net.minecraft.world.level.block.Blocks.BARRIER,
                            dim.getDimension().toString()));
            inputs.add(EmiStack.of(marker.getIcon()));
        }
    }

    /** The research data items of an assembly-line-style recipe, shown as a catalyst like GTCEu's research slot. */
    private static void research(GTRecipe recipe, List<EmiIngredient> catalysts) {
        if (!hasResearchSlot(recipe)) return;
        // EN: The research slot is the item slot after the normal ones: with more item inputs than normal slots it
        // shows the extra input instead (see slots()).
        // PT: O slot de pesquisa é o slot de item depois dos normais: com mais entradas de item que slots normais,
        // ele mostra a entrada extra (ver slots()).
        // ZH: 研究槽位是普通槽位之后的物品槽位：物品输入多于普通槽位时，它显示多出的输入（见 slots()）。
        if (itemInputs(recipe) > recipe.recipeType.getMaxInputs(ItemRecipeCapability.CAP)) return;
        ResearchCondition condition = recipe.conditions.stream().filter(ResearchCondition.class::isInstance)
                .map(ResearchCondition.class::cast).findAny().orElse(null);
        if (condition == null) return;
        List<EmiStack> data = new ArrayList<>();
        for (ResearchData.ResearchEntry entry : condition.data) {
            ItemStack stick = entry.getDataItem().copy();
            ResearchManager.writeResearchToNBT(stick.getOrCreateTag(), entry.getResearchId(), recipe.recipeType);
            data.add(EmiStack.of(stick));
        }
        if (!data.isEmpty()) catalysts.add(EmiIngredient.of(data));
    }

    /** Per-tick contents follow the normal ones of the same capability, as in GTRecipeWidget. */
    private static Map<RecipeCapability<?>, List<Content>> merge(Map<RecipeCapability<?>, List<Content>> normal,
                                                                 Map<RecipeCapability<?>, List<Content>> tick) {
        Map<RecipeCapability<?>, List<Content>> out = new java.util.LinkedHashMap<>();
        if (normal != null) normal.forEach((cap, list) -> out.put(cap, new ArrayList<>(list)));
        if (tick != null) tick.forEach((cap, list) -> out.computeIfAbsent(cap, c -> new ArrayList<>()).addAll(list));
        return out;
    }

    // EN: GTCEu's page has getMaxInputs/getMaxOutputs slots per capability and drops what does not fit, so EMI's
    // index never saw those contents; the same cut keeps search and "uses" identical.
    // PT: A página do GTCEu tem getMaxInputs/getMaxOutputs slots por capacidade e descarta o que não cabe, então o
    // índice do EMI nunca via esses conteúdos; o mesmo corte mantém a busca e o "usos" idênticos.
    // ZH: GTCEu 页面每种能力只有 getMaxInputs/getMaxOutputs 个槽位，放不下的内容被丢弃，EMI 索引从未看到它们；
    // 同样的截断使搜索和“用途”保持一致。
    private static int slots(GTRecipe recipe, RecipeCapability<?> cap, IO io) {
        if (io == IO.OUT) return recipe.recipeType.getMaxOutputs(cap);
        int extra = cap == ItemRecipeCapability.CAP && hasResearchSlot(recipe) ? 1 : 0;
        return recipe.recipeType.getMaxInputs(cap) + extra;
    }

    private static boolean hasResearchSlot(GTRecipe recipe) {
        return recipe.recipeType.isHasResearchSlot() && ConfigHolder.INSTANCE.machines.enableResearch;
    }

    private static int itemInputs(GTRecipe recipe) {
        List<Content> normal = recipe.inputs.get(ItemRecipeCapability.CAP);
        List<Content> tick = recipe.tickInputs.get(ItemRecipeCapability.CAP);
        return (normal == null ? 0 : normal.size()) + (tick == null ? 0 : tick.size());
    }

    private static void collect(GTRecipe recipe, Map<RecipeCapability<?>, List<Content>> map, IO io,
                                List<EmiIngredient> inputs, List<EmiStack> outputs, List<EmiIngredient> catalysts) {
        if (map == null || map.isEmpty()) return;

        List<Content> items = map.get(ItemRecipeCapability.CAP);
        if (items != null && !items.isEmpty()) {
            List<Object> entries = ItemRecipeCapability.CAP.createXEIContainerContents(items, recipe, io);
            int limit = Math.min(Math.min(items.size(), entries.size()), slots(recipe, ItemRecipeCapability.CAP, io));
            for (int i = 0; i < limit; i++) {
                if (!(entries.get(i) instanceof ItemEntryList list) || list.isEmpty()) continue;
                List<ItemStack> stacks = list.getStacks();
                List<EmiStack> emiStacks = new ArrayList<>(stacks.size());
                for (ItemStack stack : stacks) emiStacks.add(EmiStack.of(stack));
                Content content = items.get(i);
                boolean catalyst = content.chance == 0 ||
                        ItemRecipeCapability.CAP.of(content.content) instanceof IntCircuitIngredient;
                addIngredient(recipe, content, io, catalyst, EmiIngredient.of(emiStacks), inputs, outputs, catalysts);
            }
        }

        List<Content> fluids = map.get(FluidRecipeCapability.CAP);
        if (fluids != null && !fluids.isEmpty()) {
            List<Object> entries = FluidRecipeCapability.CAP.createXEIContainerContents(fluids, recipe, io);
            int limit = Math.min(Math.min(fluids.size(), entries.size()), slots(recipe, FluidRecipeCapability.CAP, io));
            for (int i = 0; i < limit; i++) {
                if (!(entries.get(i) instanceof FluidEntryList list) || list.isEmpty()) continue;
                List<FluidStack> stacks = list.getStacks();
                List<EmiStack> emiStacks = new ArrayList<>(stacks.size());
                for (FluidStack fs : stacks) emiStacks.add(EmiStack.of(fs.getFluid(), fs.getTag(), fs.getAmount()));
                Content content = fluids.get(i);
                addIngredient(recipe, content, io, content.chance == 0, EmiIngredient.of(emiStacks), inputs, outputs,
                        catalysts);
            }
        }
    }

    // EN: Same rules as GTCEu's slot widgets (ItemRecipeCapability/FluidRecipeCapability.applyWidgetInfo): the chance
    // is the boosted chance at the recipe's own tier, and a non-consumed input or a programmed circuit is a catalyst.
    // PT: Mesmas regras dos slots do GTCEu (applyWidgetInfo de item e fluido): a chance é a chance com bônus no
    // próprio tier da receita, e uma entrada não consumida ou um circuito programado é catalisador.
    // ZH: 与 GTCEu 槽位组件（物品/流体 applyWidgetInfo）规则相同：概率为配方自身等级下的加成概率，不消耗的输入或编程电路
    // 视为催化剂。
    private static void addIngredient(GTRecipe recipe, Content content, IO io, boolean catalyst,
                                      EmiIngredient ingredient, List<EmiIngredient> inputs, List<EmiStack> outputs,
                                      List<EmiIngredient> catalysts) {
        if (ingredient.isEmpty()) return;
        int tier = RecipeHelper.getRecipeEUtTier(recipe);
        float chance = (float) recipe.recipeType.getChanceFunction().getBoostedChance(content, tier, tier) /
                content.maxChance;
        ingredient.setChance(chance);
        if (io == IO.OUT) {
            List<EmiStack> stacks = ingredient.getEmiStacks();
            if (!stacks.isEmpty()) outputs.add(stacks.get(0).setChance(chance));
        } else if (catalyst) {
            catalysts.add(ingredient);
        } else {
            inputs.add(ingredient);
        }
    }
}
