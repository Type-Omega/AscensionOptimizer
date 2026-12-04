package com.gtinfinityascension.ascopt.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.gtinfinityascension.ascopt.AscensionOptimizer;
import com.gtinfinityascension.ascopt.client.EntityDenseLogic;
import com.gtinfinityascension.ascopt.client.EntityDenseLogic.CellTracker;

@PrefixGameTestTemplate(false)
@GameTestHolder(AscensionOptimizer.MOD_ID)
public final class EntityDenseGameTests {

    private EntityDenseGameTests() {}

    @GameTest(template = "qa_empty_5x5", batch = "entitydense")
    public static void itemAndMobCellCountsAndReset(GameTestHelper h) {
        CellTracker tracker = new CellTracker();
        double camX = 100.0, camY = 64.0, camZ = 100.0;

        for (int i = 0; i < 5; i++) {
            ItemEntity drop = new ItemEntity(h.getLevel(), 0.5, 64.5, 0.5, new ItemStack(Items.IRON_INGOT));
            boolean culled = tracker.shouldCull(drop, camX, camY, camZ, 3, 3, 10);
            if (i < 3) {
                h.assertFalse(culled, "First 3 drops in cell must render (index " + i + ")");
            } else {
                h.assertTrue(culled, "Drop beyond limit 3 in cell must be culled (index " + i + ")");
            }
        }

        tracker.reset();
        ItemEntity afterReset = new ItemEntity(h.getLevel(), 0.5, 64.5, 0.5, new ItemStack(Items.IRON_INGOT));
        h.assertFalse(tracker.shouldCull(afterReset, camX, camY, camZ, 3, 3, 10),
                "Cell count must reset cleanly between frames");

        for (int i = 0; i < 12; i++) {
            Zombie z = new Zombie(EntityType.ZOMBIE, h.getLevel());
            z.setPos(0.5, 64.0, 0.5);
            boolean culled = tracker.shouldCull(z, camX, camY, camZ, 3, 3, 10);
            if (i < 10) {
                h.assertFalse(culled, "First 10 mobs in 2m^3 cell must render (index " + i + ")");
            } else {
                h.assertTrue(culled, "Mob beyond limit 10 in cell must be culled (index " + i + ")");
            }
        }
        h.succeed();
    }

    @GameTest(template = "qa_empty_5x5", batch = "entitydense")
    public static void protectedEntitiesAreNeverCulled(GameTestHelper h) {
        CellTracker tracker = new CellTracker();
        double camX = 100.0, camY = 64.0, camZ = 100.0;

        // Fill cell to limit=1 first with a plain zombie
        Zombie plain = new Zombie(EntityType.ZOMBIE, h.getLevel());
        plain.setPos(0.5, 64.0, 0.5);
        h.assertFalse(tracker.shouldCull(plain, camX, camY, camZ, 1, 1, 1), "First zombie fills limit");

        // Named, baby, and boss must never be culled even with limit=1
        Zombie named = new Zombie(EntityType.ZOMBIE, h.getLevel());
        named.setPos(0.5, 64.0, 0.5);
        named.setCustomName(Component.literal("Bob"));
        h.assertFalse(tracker.shouldCull(named, camX, camY, camZ, 1, 1, 1), "Named entity must be protected");

        Zombie baby = new Zombie(EntityType.ZOMBIE, h.getLevel());
        baby.setPos(0.5, 64.0, 0.5);
        baby.setBaby(true);
        h.assertFalse(tracker.shouldCull(baby, camX, camY, camZ, 1, 1, 1), "Baby mob must be protected");

        WitherBoss boss = new WitherBoss(EntityType.WITHER, h.getLevel());
        boss.setPos(0.5, 64.0, 0.5);
        h.assertFalse(tracker.shouldCull(boss, camX, camY, camZ, 1, 1, 1), "Boss mob must be protected");

        // Entity within 3 blocks of camera must never be culled
        ItemEntity nearDrop = new ItemEntity(h.getLevel(), 101.0, 64.0, 101.0, new ItemStack(Items.DIAMOND));
        h.assertFalse(tracker.shouldCull(nearDrop, camX, camY, camZ, 0, 0, 0),
                "Entities within 3 blocks must never be culled");
        h.succeed();
    }

    @GameTest(template = "qa_empty_5x5", batch = "entitydense")
    public static void blobShadowSkipsItemsXpAndDistantMobs(GameTestHelper h) {
        ItemEntity drop = new ItemEntity(h.getLevel(), 0.0, 64.0, 0.0, new ItemStack(Items.GOLD_INGOT));
        ExperienceOrb xp = new ExperienceOrb(h.getLevel(), 0.0, 64.0, 0.0, 5);
        Zombie nearMob = new Zombie(EntityType.ZOMBIE, h.getLevel());
        nearMob.setPos(5.0, 64.0, 0.0);
        Zombie farMob = new Zombie(EntityType.ZOMBIE, h.getLevel());
        farMob.setPos(20.0, 64.0, 0.0);

        h.assertTrue(EntityDenseLogic.shouldSkipBlobShadow(drop, 0, 64, 0, 256.0),
                "ItemEntity blob shadow must be skipped");
        h.assertTrue(EntityDenseLogic.shouldSkipBlobShadow(xp, 0, 64, 0, 256.0),
                "ExperienceOrb blob shadow must be skipped");
        h.assertFalse(EntityDenseLogic.shouldSkipBlobShadow(nearMob, 0, 64, 0, 256.0),
                "Near mob (<= 16 blocks) blob shadow must render");
        h.assertTrue(EntityDenseLogic.shouldSkipBlobShadow(farMob, 0, 64, 0, 256.0),
                "Distant mob (> 16 blocks) blob shadow must be skipped");
        h.succeed();
    }
}
