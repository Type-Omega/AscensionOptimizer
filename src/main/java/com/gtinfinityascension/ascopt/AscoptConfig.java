package com.gtinfinityascension.ascopt;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Runtime switches. Mixins are switched on or off before the game loads, by {@code config/ascopt-mixins.properties}
 * (see {@link com.gtinfinityascension.ascopt.mixin.AscoptMixinPlugin}); this spec holds the options read later.
 */
public final class AscoptConfig {

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue LOG_TIMINGS;
    public static final ForgeConfigSpec.IntValue SPAWN_CHUNK_RADIUS;

    // berculling options
    public static final ForgeConfigSpec.DoubleValue BER_NEAR_FULL_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue BER_PIPE_MAX_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue BER_DETAIL_MAX_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue BER_DEFAULT_MAX_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue BER_GLOBAL_MAX_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue BER_MIN_SCREEN_PIXELS;
    public static final ForgeConfigSpec.BooleanValue BER_FRUSTUM_CULLING;

    // entitydense options
    public static final ForgeConfigSpec.IntValue ENTITY_MAX_DROPS_PER_CELL;
    public static final ForgeConfigSpec.IntValue ENTITY_MAX_XP_PER_CELL;
    public static final ForgeConfigSpec.IntValue ENTITY_MAX_MOBS_PER_CELL;
    public static final ForgeConfigSpec.DoubleValue ENTITY_SHADOW_MAX_DISTANCE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        LOG_TIMINGS = b.comment("Log how long each startup phase took (for comparing runs).")
                .define("logTimings", true);
        SPAWN_CHUNK_RADIUS = b.comment("Radius of the always-loaded spawn chunk square. Vanilla is 11 (21x21 = 441",
                "ticking chunks); 3 keeps 5x5 = 25. Needs the spawnchunks mixin feature on.")
                .defineInRange("spawnChunkRadius", 3, 2, 11);

        b.push("berculling");
        BER_NEAR_FULL_DISTANCE = b.comment("Distance in blocks within which non-pipe BERs always render.")
                .defineInRange("nearFullDetailDistance", 24.0, 4.0, 256.0);
        BER_PIPE_MAX_DISTANCE = b.comment("Max render distance in blocks for pipe/cable BERs (e.g. AE2 cable_bus).")
                .defineInRange("pipeBerMaxDistance", 14.0, 4.0, 256.0);
        BER_DETAIL_MAX_DISTANCE = b
                .comment("Max render distance in blocks for detail BERs (chests, drawers, machines).")
                .defineInRange("detailBerMaxDistance", 32.0, 4.0, 256.0);
        BER_DEFAULT_MAX_DISTANCE = b.comment("Max render distance in blocks for other BERs.")
                .defineInRange("defaultBerMaxDistance", 48.0, 4.0, 256.0);
        BER_GLOBAL_MAX_DISTANCE = b
                .comment("Hard max render distance in blocks for BERs (except protected multiblocks).")
                .defineInRange("globalBerMaxDistance", 96.0, 8.0, 512.0);
        BER_MIN_SCREEN_PIXELS = b.comment("Minimum projected screen height in pixels; 0 disables screen-size culling.")
                .defineInRange("minScreenSizePixels", 6.0, 0.0, 64.0);
        BER_FRUSTUM_CULLING = b
                .comment("Frustum-cull BERs that return shouldRenderOffScreen()=true (bounds <= 32 blocks).")
                .define("frustumCulling", true);
        b.pop();

        b.push("entitydense");
        ENTITY_MAX_DROPS_PER_CELL = b.comment("Max rendered ItemEntities of the same item per 0.75m^3 cell.")
                .defineInRange("maxDropsPerCell", 3, 1, 64);
        ENTITY_MAX_XP_PER_CELL = b.comment("Max rendered ExperienceOrbs per 1m^3 cell.")
                .defineInRange("maxXpPerCell", 3, 1, 64);
        ENTITY_MAX_MOBS_PER_CELL = b.comment("Max rendered common Mobs of the same type per 2m^3 cell.")
                .defineInRange("maxMobsPerCell", 10, 1, 64);
        ENTITY_SHADOW_MAX_DISTANCE = b
                .comment("Max distance in blocks to render entity blob shadows (items/XP always skipped).")
                .defineInRange("shadowMaxDistance", 16.0, 4.0, 128.0);
        b.pop();

        SPEC = b.build();
    }

    private AscoptConfig() {}

    /** Ticket level radius for the spawn START ticket; falls back to vanilla before the config is loaded. */
    public static int spawnTicketRadius() {
        return SPEC.isLoaded() ? SPAWN_CHUNK_RADIUS.get() : 11;
    }

    /** Chunks that must be ticking before the world opens: a square of side 2 * radius - 1. */
    public static int spawnTickingChunks() {
        int side = 2 * spawnTicketRadius() - 1;
        return side * side;
    }
}
