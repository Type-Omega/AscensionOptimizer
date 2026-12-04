package com.gtinfinityascension.ascopt.gametest;

import com.gregtechceu.gtceu.common.data.machines.GTMultiMachines;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.gtinfinityascension.ascopt.AscensionOptimizer;
import com.gtinfinityascension.ascopt.client.BerCullingLogic;
import com.gtinfinityascension.ascopt.client.BerCullingLogic.Category;
import com.gtinfinityascension.ascopt.client.BerCullingLogic.ConfigSnapshot;

@PrefixGameTestTemplate(false)
@GameTestHolder(AscensionOptimizer.MOD_ID)
public final class BerCullingGameTests {

    private BerCullingGameTests() {}

    @GameTest(template = "qa_empty_5x5", batch = "berculling")
    public static void infiniteAndOversizedBoundsAreNeverCulled(GameTestHelper h) {
        ConfigSnapshot cfg = ConfigSnapshot.defaults();
        BlockPos farPos = new BlockPos(500, 64, 500);
        AABB infinite = new AABB(Double.NEGATIVE_INFINITY, 0, 0, Double.POSITIVE_INFINITY, 1, 1);
        AABB oversized = new AABB(0, 0, 0, 33.0, 2.0, 2.0);

        h.assertFalse(
                BerCullingLogic.shouldCull(farPos, Category.DEFAULT, true, infinite, 0, 64, 0, null, 1080, 0.7, cfg),
                "Infinite render bounds must never be culled");
        h.assertFalse(
                BerCullingLogic.shouldCull(farPos, Category.DETAIL, true, oversized, 0, 64, 0, null, 1080, 0.7, cfg),
                "Render bounds > 32 blocks must never be culled");
        h.succeed();
    }

    @GameTest(template = "qa_empty_5x5", batch = "berculling")
    public static void gtceuMultiblockControllerIsProtected(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, GTMultiMachines.ELECTRIC_BLAST_FURNACE.getBlock());
        BlockEntity be = h.getBlockEntity(pos);

        h.assertTrue(be != null, "Expected EBF controller BlockEntity");
        h.assertTrue(BerCullingLogic.isProtectedMultiblock(be),
                "GTCEu multiblock controller must be protected from BER culling");
        h.assertTrue(BerCullingLogic.classifyId("typeomega:star_lifter") == Category.NEVER_CULL,
                "typeomega:* dynamic block entities must be classified as NEVER_CULL");
        h.succeed();
    }

    @GameTest(template = "qa_empty_5x5", batch = "berculling")
    public static void pipeDetailAndScreenSizeCullingDecisions(GameTestHelper h) {
        ConfigSnapshot cfg = ConfigSnapshot.defaults();
        AABB unitBox = new AABB(0, 0, 0, 1, 1, 1);

        h.assertTrue(BerCullingLogic.classifyId("ae2:cable_bus") == Category.PIPE,
                "ae2:cable_bus must classify as PIPE");
        h.assertFalse(
                BerCullingLogic.shouldCull(new BlockPos(10, 64, 0), Category.PIPE, false, unitBox, 0, 64, 0, null, 1080,
                        0.7, cfg),
                "Pipe at 10 blocks (<= 14) must not be culled");
        h.assertTrue(
                BerCullingLogic.shouldCull(new BlockPos(16, 64, 0), Category.PIPE, false, unitBox, 0, 64, 0, null, 1080,
                        0.7, cfg),
                "Pipe at 16 blocks (> 14) must be culled");

        h.assertFalse(
                BerCullingLogic.shouldCull(new BlockPos(26, 64, 0), Category.DETAIL, false, unitBox, 0, 64, 0, null,
                        1080,
                        0.7, cfg),
                "Detail BER at 26 blocks (<= 32, ~29px) must not be culled");
        h.assertTrue(
                BerCullingLogic.shouldCull(new BlockPos(36, 64, 0), Category.DETAIL, false, unitBox, 0, 64, 0, null,
                        1080,
                        0.7, cfg),
                "Detail BER at 36 blocks (> 32) must be culled");
        h.succeed();
    }
}
