package com.gtinfinityascension.ascopt.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.gtinfinityascension.ascopt.AscoptConfig;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.util.IdentityHashMap;

/**
 * Pure client-side BlockEntityRenderer (BER) distance, frustum, and screen-size culling.
 *
 * <p>
 * Portions of the category prefixes and default distance thresholds were adapted from
 * RenderPulse (MIT License, Copyright (c) 2026 JGX (RenderPulse)).
 */
public final class BerCullingLogic {

    public enum Category {
        NEVER_CULL,
        PIPE,
        DETAIL,
        DEFAULT
    }

    public record ConfigSnapshot(
                                 double nearDistSq,
                                 double pipeDistSq,
                                 double detailDistSq,
                                 double defaultDistSq,
                                 double globalDistSq,
                                 double minScreenPixels,
                                 boolean frustumCulling) {

        public static ConfigSnapshot defaults() {
            return new ConfigSnapshot(24.0 * 24.0, 14.0 * 14.0, 32.0 * 32.0, 48.0 * 48.0, 96.0 * 96.0, 6.0, true);
        }

        public static ConfigSnapshot fromConfig() {
            if (!AscoptConfig.SPEC.isLoaded()) {
                return defaults();
            }
            double near = AscoptConfig.BER_NEAR_FULL_DISTANCE.get();
            double pipe = AscoptConfig.BER_PIPE_MAX_DISTANCE.get();
            double detail = AscoptConfig.BER_DETAIL_MAX_DISTANCE.get();
            double def = AscoptConfig.BER_DEFAULT_MAX_DISTANCE.get();
            double glob = AscoptConfig.BER_GLOBAL_MAX_DISTANCE.get();
            return new ConfigSnapshot(
                    near * near,
                    pipe * pipe,
                    detail * detail,
                    def * def,
                    glob * glob,
                    AscoptConfig.BER_MIN_SCREEN_PIXELS.get(),
                    AscoptConfig.BER_FRUSTUM_CULLING.get());
        }
    }

    private static final double MAX_CULLABLE_EXTENT = 32.0;

    private static final String[] NEVER_CULL_IDS = {
            "minecraft:beacon",
            "create:contraption"
    };

    private static final String[] PIPE_PREFIXES = {
            "ae2:cable_bus",
            "mekanism:basic_universal_cable",
            "mekanism:advanced_universal_cable",
            "mekanism:elite_universal_cable",
            "mekanism:ultimate_universal_cable",
            "mekanism:basic_pressurized_tube",
            "mekanism:advanced_pressurized_tube",
            "mekanism:elite_pressurized_tube",
            "mekanism:ultimate_pressurized_tube",
            "mekanism:basic_mechanical_pipe",
            "mekanism:advanced_mechanical_pipe",
            "mekanism:elite_mechanical_pipe",
            "mekanism:ultimate_mechanical_pipe",
            "mekanism:basic_logistical_transporter",
            "mekanism:advanced_logistical_transporter",
            "mekanism:elite_logistical_transporter",
            "mekanism:ultimate_logistical_transporter",
            "mekanism:basic_thermodynamic_conductor",
            "mekanism:advanced_thermodynamic_conductor",
            "mekanism:elite_thermodynamic_conductor",
            "mekanism:ultimate_thermodynamic_conductor",
            "pipez:",
            "laserio:",
            "enderio:conduit",
            "xnet:",
            "refinedstorage:cable",
            "integrateddynamics:cable"
    };

    private static final String[] DETAIL_PREFIXES = {
            "minecraft:chest",
            "minecraft:trapped_chest",
            "minecraft:ender_chest",
            "minecraft:sign",
            "minecraft:hanging_sign",
            "minecraft:mob_spawner",
            "minecraft:campfire",
            "minecraft:bed",
            "minecraft:skull",
            "minecraft:enchanting_table",
            "lootr:",
            "expatternprovider:ex_inscriber",
            "ae2:sky_stone_chest",
            "functionalstorage:",
            "storagedrawers:",
            "ironchest:",
            "sophisticatedstorage:",
            "sophisticatedbackpacks:",
            "thermal:",
            "refinedstorage:",
            "gtceu:",
            "create:mechanical_crafter",
            "create:belt",
            "create:funnel",
            "create:chute"
    };

    private static final IdentityHashMap<BlockEntityType<?>, Category> CATEGORY_CACHE = new IdentityHashMap<>();

    private static volatile Frustum currentFrustum = null;
    private static ConfigSnapshot frameConfig = ConfigSnapshot.defaults();
    private static int cachedScreenH = 1080;
    private static double cachedTanHalfFov = Math.tan(Math.toRadians(35.0));

    private static boolean gtLookupInit = false;
    private static Class<?> gtMachineBeClass = null;
    private static Class<?> gtMultiControllerClass = null;
    private static MethodHandle gtGetMetaMachine = null;

    private BerCullingLogic() {}

    public static void onFrameStart(Frustum frustum) {
        currentFrustum = frustum;
        frameConfig = ConfigSnapshot.fromConfig();
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getWindow() != null) {
            cachedScreenH = Math.max(1, mc.getWindow().getHeight());
            cachedTanHalfFov = Math.tan(Math.toRadians(mc.options.fov().get() * 0.5));
        }
    }

    public static <T extends BlockEntity> boolean shouldCullBlockEntity(
                                                                        T blockEntity,
                                                                        BlockEntityRenderer<T> renderer,
                                                                        Camera camera) {
        if (blockEntity == null || renderer == null || camera == null) {
            return false;
        }
        // EN: Never cull GTCEu/GTNA multiblock controllers or any typeomega:* dynamic block entity.
        // PT: Nunca corta controladores de multibloco GTCEu/GTNA nem qualquer block entity typeomega:*.
        // ZH: 永不剔除 GTCEu/GTNA 多方块控制器或任何 typeomega:* 动态方块实体。
        if (isProtectedMultiblock(blockEntity)) {
            return false;
        }
        Category category = classify(blockEntity);
        if (category == Category.NEVER_CULL) {
            return false;
        }

        AABB renderBounds = blockEntity.getRenderBoundingBox();
        Vec3 camPos = camera.getPosition();
        return shouldCull(
                blockEntity.getBlockPos(),
                category,
                renderer.shouldRenderOffScreen(blockEntity),
                renderBounds,
                camPos.x,
                camPos.y,
                camPos.z,
                currentFrustum,
                cachedScreenH,
                cachedTanHalfFov,
                frameConfig);
    }

    public static boolean shouldCull(
                                     BlockPos pos,
                                     Category category,
                                     boolean offscreenRenderer,
                                     AABB renderBounds,
                                     double camX,
                                     double camY,
                                     double camZ,
                                     Frustum frustum,
                                     int screenHeight,
                                     double tanHalfFov,
                                     ConfigSnapshot cfg) {
        if (category == Category.NEVER_CULL) {
            return false;
        }
        // EN: Infinite or oversized (> 32 blocks) render boxes belong to megastructures and must never be culled.
        // PT: Caixas infinitas ou maiores que 32 blocos pertencem a megaestruturas e nunca podem ser cortadas.
        // ZH: 无限大或超过 32 格的渲染包围盒属于巨型结构，绝不能被距离或视锥剔除。
        if (isLargeOrInfiniteBounds(renderBounds)) {
            return false;
        }

        double dx = (pos.getX() + 0.5) - camX;
        double dy = (pos.getY() + 0.5) - camY;
        double dz = (pos.getZ() + 0.5) - camZ;
        double distSq = dx * dx + dy * dy + dz * dz;

        if (category == Category.PIPE && distSq > cfg.pipeDistSq()) {
            return true;
        }
        if (distSq <= cfg.nearDistSq()) {
            return false;
        }
        if (offscreenRenderer && cfg.frustumCulling() && frustum != null && !frustum.isVisible(renderBounds)) {
            return true;
        }
        if (distSq > cfg.globalDistSq()) {
            return true;
        }

        double maxDistSq = offscreenRenderer ? cfg.globalDistSq() :
                (category == Category.DETAIL ? cfg.detailDistSq() : cfg.defaultDistSq());
        if (distSq > maxDistSq) {
            return true;
        }

        if (!offscreenRenderer && cfg.minScreenPixels() > 0.0 && tanHalfFov > 0.0) {
            double dist = Math.sqrt(distSq);
            double worldHeightAtDist = 2.0 * dist * tanHalfFov;
            if (worldHeightAtDist > 0.001) {
                double approxSize = Math.max(0.4, Math.min(8.0, renderBounds.getSize()));
                double projectedPx = (approxSize / worldHeightAtDist) * screenHeight;
                if (projectedPx < cfg.minScreenPixels()) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isLargeOrInfiniteBounds(AABB bounds) {
        if (bounds == null) {
            return true;
        }
        if (!Double.isFinite(bounds.minX) || !Double.isFinite(bounds.maxX) || !Double.isFinite(bounds.minY) ||
                !Double.isFinite(bounds.maxY) || !Double.isFinite(bounds.minZ) || !Double.isFinite(bounds.maxZ)) {
            return true;
        }
        double maxSide = Math.max(bounds.getXsize(), Math.max(bounds.getYsize(), bounds.getZsize()));
        return maxSide > MAX_CULLABLE_EXTENT;
    }

    public static boolean isProtectedMultiblock(BlockEntity be) {
        if (be == null) {
            return false;
        }
        ResourceLocation blockKey = BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock());
        if (blockKey != null && "typeomega".equals(blockKey.getNamespace())) {
            return true;
        }
        ensureGtLookup();
        if (gtMachineBeClass != null && gtMachineBeClass.isInstance(be)) {
            try {
                Object metaMachine = gtGetMetaMachine.invoke(be);
                if (gtMultiControllerClass.isInstance(metaMachine)) {
                    return true;
                }
            } catch (Throwable ignored) {}
        }
        return false;
    }

    public static Category classify(BlockEntity be) {
        BlockEntityType<?> type = be.getType();
        Category cached = CATEGORY_CACHE.get(type);
        if (cached != null) {
            return cached;
        }
        ResourceLocation key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
        String id = key != null ? key.toString() : "";
        Category result = classifyId(id);
        CATEGORY_CACHE.put(type, result);
        return result;
    }

    public static Category classifyId(String id) {
        if (id == null || id.isEmpty() || id.startsWith("typeomega:")) {
            return Category.NEVER_CULL;
        }
        for (String never : NEVER_CULL_IDS) {
            if (id.equals(never)) {
                return Category.NEVER_CULL;
            }
        }
        for (String pipe : PIPE_PREFIXES) {
            if (id.equals(pipe) || id.startsWith(pipe)) {
                return Category.PIPE;
            }
        }
        for (String detail : DETAIL_PREFIXES) {
            if (id.equals(detail) || id.startsWith(detail)) {
                return Category.DETAIL;
            }
        }
        return Category.DEFAULT;
    }

    private static void ensureGtLookup() {
        if (gtLookupInit) {
            return;
        }
        gtLookupInit = true;
        try {
            Class<?> mbe = Class.forName("com.gregtechceu.gtceu.api.machine.IMachineBlockEntity");
            Class<?> ctrl = Class.forName("com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController");
            MethodHandle mh = MethodHandles.publicLookup().unreflect(mbe.getMethod("getMetaMachine"));
            gtMachineBeClass = mbe;
            gtMultiControllerClass = ctrl;
            gtGetMetaMachine = mh;
        } catch (Throwable ignored) {
            gtMachineBeClass = null;
            gtMultiControllerClass = null;
            gtGetMetaMachine = null;
        }
    }
}
