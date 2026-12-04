package com.gtinfinityascension.ascopt;

import com.gregtechceu.gtceu.api.data.chemical.material.ItemMaterialData;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import com.gtinfinityascension.ascopt.gametest.BerCullingGameTests;
import com.gtinfinityascension.ascopt.gametest.EntityDenseGameTests;
import com.gtinfinityascension.ascopt.gametest.GtFluidLookupGameTests;
import com.gtinfinityascension.ascopt.gametest.GtPreviewsGameTests;
import com.gtinfinityascension.ascopt.gametest.GtStreamsGameTests;
import com.gtinfinityascension.ascopt.mixin.AscoptMixinPlugin;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(AscensionOptimizer.MOD_ID)
@SuppressWarnings("removal")
public final class AscensionOptimizer {

    public static final String MOD_ID = "ascopt";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public AscensionOptimizer() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, AscoptConfig.SPEC);
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener((RegisterGameTestsEvent e) -> e.register(EntityDenseGameTests.class));
        if (ModList.get().isLoaded("gtceu")) {
            FMLJavaModLoadingContext.get().getModEventBus().addListener((RegisterGameTestsEvent e) -> {
                e.register(GtStreamsGameTests.class);
                e.register(GtFluidLookupGameTests.class);
                e.register(GtPreviewsGameTests.class);
                e.register(BerCullingGameTests.class);
            });
            if (AscoptMixinPlugin.isFeatureEnabled("gtfluidlookup")) {
                // EN: Rebuild FLUID_MATERIAL after datapack /reload or tag sync so tag changes are never stale.
                // PT: Limpa FLUID_MATERIAL após /reload ou sincronização de tags para nunca manter mapa desatualizado.
                // ZH: 在数据包 /reload 或标签同步后清空 FLUID_MATERIAL，确保标签变更后不会使用过期缓存。
                MinecraftForge.EVENT_BUS
                        .addListener((TagsUpdatedEvent e) -> ItemMaterialData.FLUID_MATERIAL.clear());
            }
        }
    }
}
