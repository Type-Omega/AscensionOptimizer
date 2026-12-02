package com.gtinfinityascension.ascopt.gametest;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.api.pattern.predicates.SimplePredicate;
import com.gregtechceu.gtceu.common.data.machines.GTMultiMachines;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.gtinfinityascension.ascopt.AscensionOptimizer;
import com.gtinfinityascension.ascopt.compat.gtceu.MultiblockIngredients;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@PrefixGameTestTemplate(false)
@GameTestHolder(AscensionOptimizer.MOD_ID)
public final class GtPreviewsGameTests {

    private static final Field BLOCK_MATCHES;

    static {
        try {
            BLOCK_MATCHES = BlockPattern.class.getDeclaredField("blockMatches");
            BLOCK_MATCHES.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private GtPreviewsGameTests() {}

    @GameTest(template = "qa_empty_5x5", batch = "gtpreviews", timeoutTicks = 40)
    public static void capturedPredicatesMatchFullBlockPattern(GameTestHelper h) {
        if (!ModList.get().isLoaded("emi")) {
            h.succeed();
            return;
        }
        verifyMultiblock(h, GTMultiMachines.ELECTRIC_BLAST_FURNACE);
        verifyMultiblock(h, GTMultiMachines.DISTILLATION_TOWER);
        h.succeed();
    }

    private static void verifyMultiblock(GameTestHelper h, MultiblockMachineDefinition definition) {
        BlockPattern full = definition.getPatternFactory().get();
        Set<Item> expected = new LinkedHashSet<>();
        TraceabilityPredicate[][][] blockMatches;
        try {
            blockMatches = (TraceabilityPredicate[][][]) BLOCK_MATCHES.get(full);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
        for (TraceabilityPredicate[][] layer : blockMatches) {
            for (TraceabilityPredicate[] row : layer) {
                for (TraceabilityPredicate pred : row) {
                    if (pred == null) continue;
                    collectItems(expected, pred.common);
                    collectItems(expected, pred.limited);
                }
            }
        }

        List<TraceabilityPredicate> captured = new ArrayList<>();
        MultiblockIngredients.beginCapture(captured);
        boolean aborted = false;
        try {
            definition.getPatternFactory().get();
        } catch (RuntimeException e) {
            if (e == MultiblockIngredients.CAPTURE_DONE) {
                aborted = true;
            } else {
                throw e;
            }
        } finally {
            MultiblockIngredients.endCapture();
        }

        h.assertTrue(aborted,
                "Expected FactoryBlockPattern capture to abort 3D BlockPattern allocation for " + definition.getId());
        h.assertTrue(!captured.isEmpty(),
                "Expected FactoryBlockPattern capture to collect predicates for " + definition.getId());

        Set<Item> actual = new LinkedHashSet<>();
        for (TraceabilityPredicate pred : captured) {
            if (pred == null) continue;
            collectItems(actual, pred.common);
            collectItems(actual, pred.limited);
        }

        h.assertTrue(actual.equals(expected),
                "Captured items mismatch for " + definition.getId() +
                        ": expected=" + expected.size() + ", actual=" + actual.size());
    }

    private static void collectItems(Set<Item> items, List<SimplePredicate> predicates) {
        for (SimplePredicate predicate : predicates) {
            for (ItemStack stack : predicate.getCandidates()) {
                if (!stack.isEmpty()) items.add(stack.getItem());
            }
        }
    }
}
