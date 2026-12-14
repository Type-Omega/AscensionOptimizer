package com.gtinfinityascension.ascopt.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.gtinfinityascension.ascopt.AscensionOptimizer;
import com.gtinfinityascension.ascopt.compat.ldlib.DirtyBits;

import java.util.BitSet;
import java.util.Random;

@GameTestHolder(AscensionOptimizer.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LdlSyncGameTests {

    private LdlSyncGameTests() {}

    @GameTest(template = "qa_empty_5x5", batch = "ldlsync", timeoutTicks = 40)
    public static void dirtyBitsMatchBitSetSetForAnySequence(GameTestHelper helper) {
        Random random = new Random(4242);
        BitSet expected = new BitSet();
        BitSet actual = new BitSet();
        for (int i = 0; i < 100_000; i++) {
            int index = random.nextInt(300);
            boolean value = random.nextInt(4) == 0;
            expected.set(index, value);
            DirtyBits.set(actual, index, value);
            if (!expected.equals(actual) || expected.length() != actual.length() ||
                    expected.isEmpty() != actual.isEmpty()) {
                helper.fail("diverged at step " + i + ": " + expected + " vs " + actual);
                return;
            }
        }
        helper.succeed();
    }
}
