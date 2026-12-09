package com.gtinfinityascension.ascopt.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.gtinfinityascension.ascopt.AscensionOptimizer;
import com.gtinfinityascension.ascopt.compat.ldlib.SpriteMetaMemo;

import java.util.concurrent.atomic.AtomicInteger;

@GameTestHolder(AscensionOptimizer.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LdlMetaGameTests {

    private LdlMetaGameTests() {}

    @GameTest(template = "qa_empty_5x5", batch = "ldlmeta", timeoutTicks = 40)
    public static void memoComputesOncePerSpriteAndAgainAfterClear(GameTestHelper helper) {
        SpriteMetaMemo a = new SpriteMetaMemo();
        SpriteMetaMemo b = new SpriteMetaMemo();
        AtomicInteger builds = new AtomicInteger();

        String first = a.get(() -> "a" + builds.incrementAndGet());
        String hit = a.get(() -> "a" + builds.incrementAndGet());
        helper.assertTrue(first.equals("a1") && hit.equals("a1"), "same sprite must reuse its value: " + hit);
        String other = b.get(() -> "b" + builds.incrementAndGet());
        helper.assertTrue(other.equals("b2"), "each sprite keeps its own value: " + other);

        SpriteMetaMemo.invalidateAll();
        String rebuilt = a.get(() -> "a" + builds.incrementAndGet());
        helper.assertTrue(rebuilt.equals("a3"), "clearCache must force a new lookup: " + rebuilt);
        helper.assertTrue(builds.get() == 3, "expected 3 lookups, got " + builds.get());
        helper.succeed();
    }

    @GameTest(template = "qa_empty_5x5", batch = "ldlmeta", timeoutTicks = 40)
    public static void memoKeepsANullAnswer(GameTestHelper helper) {
        SpriteMetaMemo memo = new SpriteMetaMemo();
        AtomicInteger builds = new AtomicInteger();
        memo.get(() -> {
            builds.incrementAndGet();
            return null;
        });
        memo.get(() -> {
            builds.incrementAndGet();
            return null;
        });
        helper.assertTrue(builds.get() == 1, "a null answer is still an answer, got " + builds.get() + " lookups");
        helper.succeed();
    }
}
