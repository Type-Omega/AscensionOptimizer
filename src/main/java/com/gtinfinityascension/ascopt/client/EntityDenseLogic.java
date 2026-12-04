package com.gtinfinityascension.ascopt.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import com.gtinfinityascension.ascopt.AscoptConfig;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

/**
 * Pure client-side visual deduplication for densely stacked drops, XP orbs, and common mobs,
 * plus distant/small entity blob-shadow skipping. Never alters hitboxes, pickup, or server TPS.
 *
 * <p>
 * Cell sizes and default thresholds were adapted from RenderPulse
 * (MIT License, Copyright (c) 2026 JGX (RenderPulse)).
 */
public final class EntityDenseLogic {

    private static final double NEAR_PROTECT_DIST_SQ = 9.0; // <= 3 blocks
    private static final double INV_DROP_CELL = 4.0 / 3.0;  // 0.75 m^3 cells
    private static final long TYPE_SALT = 0x9E3779B97F4A7C15L;

    public static final class CellTracker {

        private final Long2IntOpenHashMap dropCells = new Long2IntOpenHashMap();
        private final Long2IntOpenHashMap xpCells = new Long2IntOpenHashMap();
        private final Long2IntOpenHashMap mobCells = new Long2IntOpenHashMap();

        public CellTracker() {
            dropCells.defaultReturnValue(0);
            xpCells.defaultReturnValue(0);
            mobCells.defaultReturnValue(0);
        }

        public void reset() {
            dropCells.clear();
            xpCells.clear();
            mobCells.clear();
        }

        public boolean shouldCull(
                                  Entity entity,
                                  double camX,
                                  double camY,
                                  double camZ,
                                  int maxDrops,
                                  int maxXp,
                                  int maxMobs) {
            if (isProtected(entity, camX, camY, camZ)) {
                return false;
            }
            if (entity instanceof ItemEntity itemEntity) {
                int cx = (int) Math.floor(entity.getX() * INV_DROP_CELL);
                int cy = (int) Math.floor(entity.getY() * INV_DROP_CELL);
                int cz = (int) Math.floor(entity.getZ() * INV_DROP_CELL);
                long key = BlockPos.asLong(cx, cy, cz) ^
                        ((long) System.identityHashCode(itemEntity.getItem().getItem()) * TYPE_SALT);
                int count = dropCells.get(key);
                if (count >= maxDrops) {
                    return true;
                }
                dropCells.put(key, count + 1);
                return false;
            }
            if (entity instanceof ExperienceOrb) {
                long key = BlockPos.asLong(entity.getBlockX(), entity.getBlockY(), entity.getBlockZ());
                int count = xpCells.get(key);
                if (count >= maxXp) {
                    return true;
                }
                xpCells.put(key, count + 1);
                return false;
            }
            if (entity instanceof Mob) {
                int cx = entity.getBlockX() >> 1;
                int cy = entity.getBlockY() >> 1;
                int cz = entity.getBlockZ() >> 1;
                long key = BlockPos.asLong(cx, cy, cz) ^ ((long) System.identityHashCode(entity.getType()) * TYPE_SALT);
                int count = mobCells.get(key);
                if (count >= maxMobs) {
                    return true;
                }
                mobCells.put(key, count + 1);
                return false;
            }
            return false;
        }
    }

    private static final CellTracker FRAME_TRACKER = new CellTracker();
    private static int frameMaxDrops = 3;
    private static int frameMaxXp = 3;
    private static int frameMaxMobs = 10;
    private static double frameShadowMaxDistSq = 256.0;

    private EntityDenseLogic() {}

    public static void beginFrame() {
        FRAME_TRACKER.reset();
        if (AscoptConfig.SPEC.isLoaded()) {
            frameMaxDrops = AscoptConfig.ENTITY_MAX_DROPS_PER_CELL.get();
            frameMaxXp = AscoptConfig.ENTITY_MAX_XP_PER_CELL.get();
            frameMaxMobs = AscoptConfig.ENTITY_MAX_MOBS_PER_CELL.get();
            double sd = AscoptConfig.ENTITY_SHADOW_MAX_DISTANCE.get();
            frameShadowMaxDistSq = sd * sd;
        } else {
            frameMaxDrops = 3;
            frameMaxXp = 3;
            frameMaxMobs = 10;
            frameShadowMaxDistSq = 256.0;
        }
    }

    public static boolean shouldCullInFrame(Entity entity, double camX, double camY, double camZ) {
        return FRAME_TRACKER.shouldCull(entity, camX, camY, camZ, frameMaxDrops, frameMaxXp, frameMaxMobs);
    }

    public static boolean shouldSkipBlobShadow(Entity entity) {
        if (entity == null || entity instanceof Player) {
            return false;
        }
        if (entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
            return true;
        }
        Minecraft mc = Minecraft.getInstance();
        Camera cam = mc != null ? mc.gameRenderer.getMainCamera() : null;
        if (cam == null) {
            return false;
        }
        Vec3 cp = cam.getPosition();
        return shouldSkipBlobShadow(entity, cp.x, cp.y, cp.z, frameShadowMaxDistSq);
    }

    public static boolean shouldSkipBlobShadow(
                                               Entity entity,
                                               double camX,
                                               double camY,
                                               double camZ,
                                               double maxDistSq) {
        if (entity == null || entity instanceof Player) {
            return false;
        }
        if (entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
            return true;
        }
        double dx = entity.getX() - camX;
        double dy = entity.getY() - camY;
        double dz = entity.getZ() - camZ;
        return (dx * dx + dy * dy + dz * dz) > maxDistSq;
    }

    public static boolean isProtected(Entity entity, double camX, double camY, double camZ) {
        if (entity == null || entity instanceof Player) {
            return true;
        }
        // EN: Always protect entities within 3 blocks, bosses, named, riding/ridden, babies, and tamed mobs.
        // PT: Sempre protege entidades a menos de 3 blocos, bosses, nomeadas, montarias, filhotes e domados.
        // ZH: 始终保护 3 格内的实体、Boss、已命名、骑乘中、幼年及已驯服生物。
        double dx = entity.getX() - camX;
        double dy = entity.getY() - camY;
        double dz = entity.getZ() - camZ;
        if ((dx * dx + dy * dy + dz * dz) <= NEAR_PROTECT_DIST_SQ) {
            return true;
        }
        if (entity.hasCustomName() || entity.isVehicle() || entity.isPassenger() || entity.isCurrentlyGlowing() ||
                !entity.canChangeDimensions()) {
            return true;
        }
        if (entity instanceof Mob mob) {
            if (mob.getMaxHealth() >= 100.0f || mob.isBaby() || mob.hurtTime > 0 || mob.isLeashed() ||
                    (mob instanceof TamableAnimal tame && tame.isTame())) {
                return true;
            }
        }
        return false;
    }
}
