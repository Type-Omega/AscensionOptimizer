package com.gtinfinityascension.ascopt.compat.gtceu;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.api.pattern.predicates.SimplePredicate;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.gtinfinityascension.ascopt.AscensionOptimizer;
import com.gtinfinityascension.ascopt.mixin.gtpreviews.BlockPatternAccessor;
import com.gtinfinityascension.ascopt.mixin.gtpreviews.ModularEmiRecipeAccessor;
import dev.emi.emi.api.stack.EmiStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Every block a multiblock's pattern accepts, read from its predicates (no 3D walk, no preview world). */
public final class MultiblockIngredients {

    private static final ThreadLocal<List<TraceabilityPredicate>> CAPTURE = new ThreadLocal<>();
    /** Symbols the skipped aisles use: a pattern may define symbols no aisle places (module parts, spares). */
    private static final ThreadLocal<it.unimi.dsi.fastutil.chars.CharSet> USED = new ThreadLocal<>();

    public static final RuntimeException CAPTURE_DONE = new CaptureDoneException();

    private static final class CaptureDoneException extends RuntimeException {

        @Override
        public Throwable fillInStackTrace() {
            return this;
        }
    }

    private MultiblockIngredients() {}

    public static List<TraceabilityPredicate> currentCapture() {
        return CAPTURE.get();
    }

    public static void beginCapture(List<TraceabilityPredicate> target) {
        CAPTURE.set(target);
        USED.set(new it.unimi.dsi.fastutil.chars.CharOpenHashSet());
    }

    public static void endCapture() {
        CAPTURE.remove();
        USED.remove();
    }

    public static void markAisle(String[] aisle) {
        var used = USED.get();
        if (used == null) return;
        for (String row : aisle) for (int i = 0; i < row.length(); i++) used.add(row.charAt(i));
    }

    /** True when {@code symbol} appears in a captured aisle (or no aisle was seen, so nothing can be filtered). */
    public static boolean used(char symbol) {
        var used = USED.get();
        return used == null || used.isEmpty() || used.contains(symbol);
    }

    public static void fill(Object recipe, MultiblockMachineDefinition definition) {
        try {
            List<TraceabilityPredicate> captured = new ArrayList<>();
            BlockPattern pattern = null;
            beginCapture(captured);
            try {
                pattern = definition.getPatternFactory().get();
            } catch (CaptureDoneException ignored) {
                // Expected fast abort so memoized suppliers never cache a null BlockPattern.
            } finally {
                endCapture();
            }

            Map<Item, ItemStack> items = new LinkedHashMap<>();
            // EN: Huge patterns repeat the same predicate object at most positions; read each one once.
            // PT: Padrões enormes repetem o mesmo objeto de predicado na maioria das posições; cada um é lido uma vez.
            // ZH: 巨型结构的大多数位置共用同一个谓词对象；每个谓词只读取一次。
            Set<TraceabilityPredicate> seen = Collections.newSetFromMap(new IdentityHashMap<>());
            if (!captured.isEmpty()) {
                for (TraceabilityPredicate predicate : captured) {
                    if (predicate == null || !seen.add(predicate)) continue;
                    add(items, predicate.common);
                    add(items, predicate.limited);
                }
            } else if (pattern != null) {
                for (TraceabilityPredicate[][] layer : ((BlockPatternAccessor) pattern).ascopt$blockMatches())
                    for (TraceabilityPredicate[] row : layer)
                        for (TraceabilityPredicate predicate : row) {
                            if (predicate == null || !seen.add(predicate)) continue;
                            add(items, predicate.common);
                            add(items, predicate.limited);
                        }
            }
            items.remove(definition.getItem());
            List<dev.emi.emi.api.stack.EmiIngredient> inputs = ((ModularEmiRecipeAccessor) recipe).ascopt$inputs();
            for (ItemStack stack : items.values()) inputs.add(EmiStack.of(stack));
        } catch (RuntimeException e) {
            AscensionOptimizer.LOGGER.warn("Could not read the blocks of {} for EMI", definition.getId(), e);
        }
    }

    private static void add(Map<Item, ItemStack> items, List<SimplePredicate> predicates) {
        for (SimplePredicate predicate : predicates) {
            for (ItemStack stack : predicate.getCandidates()) {
                if (!stack.isEmpty()) items.putIfAbsent(stack.getItem(), stack);
            }
        }
    }
}
