package com.gtinfinityascension.ascopt.gametest;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.chemical.material.ItemMaterialData;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.chemical.material.properties.FluidProperty;
import com.gregtechceu.gtceu.api.data.chemical.material.properties.PropertyKey;
import com.gregtechceu.gtceu.api.data.tag.TagUtil;
import com.gregtechceu.gtceu.api.fluids.store.FluidStorageKey;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.gtinfinityascension.ascopt.AscensionOptimizer;
import com.gtinfinityascension.ascopt.compat.gtceu.FluidMaterialScanMemo;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@PrefixGameTestTemplate(false)
@GameTestHolder(AscensionOptimizer.MOD_ID)
public final class GtFluidLookupGameTests {

    private GtFluidLookupGameTests() {}

    @GameTest(template = "qa_empty_5x5", batch = "gtfluidlookup", timeoutTicks = 40)
    public static void allRegisteredFluidsMatchOriginalScan(GameTestHelper h) {
        FluidMaterialScanMemo.reset();
        ItemMaterialData.FLUID_MATERIAL.clear();
        // Trigger population through the mixin path after tags are loaded.
        ChemicalHelper.getMaterial(Fluids.WATER);

        Map<Fluid, Material> expected = computeOriginalFluidMaterialMap();
        h.assertTrue(expected.size() > 100,
                "Expected GTCEu fluid tags to be loaded in GameTest, got size=" + expected.size());

        for (Fluid fluid : BuiltInRegistries.FLUID) {
            Material actual = ChemicalHelper.getMaterial(fluid);
            Material want = expected.getOrDefault(fluid, GTMaterials.NULL);
            h.assertTrue(actual == want,
                    "Mismatch for fluid " + BuiltInRegistries.FLUID.getKey(fluid) +
                            ": expected=" + want + ", actual=" + actual);
        }
        h.succeed();
    }

    @GameTest(template = "qa_empty_5x5", batch = "gtfluidlookup", timeoutTicks = 40)
    public static void rebuildsAfterClear(GameTestHelper h) {
        FluidMaterialScanMemo.reset();
        ItemMaterialData.FLUID_MATERIAL.clear();
        Material steam = ChemicalHelper.getMaterial(GTMaterials.Steam.getFluid());
        h.assertTrue(steam == GTMaterials.Steam,
                "Expected Steam fluid to resolve to GTMaterials.Steam after clear, got " + steam);
        h.succeed();
    }

    @GameTest(template = "qa_empty_5x5", batch = "gtfluidlookup", timeoutTicks = 40)
    public static void emptyScanMemoOnlyMatchesSameTagCount(GameTestHelper h) {
        FluidMaterialScanMemo.reset();
        h.assertFalse(FluidMaterialScanMemo.skip(5), "Fresh memo must not skip");
        FluidMaterialScanMemo.record(5, true);
        h.assertTrue(FluidMaterialScanMemo.skip(5), "Empty scan with 5 tag names must skip the next call with 5");
        h.assertFalse(FluidMaterialScanMemo.skip(6), "A new tag name must force a new scan");
        FluidMaterialScanMemo.record(5, false);
        h.assertFalse(FluidMaterialScanMemo.skip(5), "A non-empty scan must clear the memo");
        FluidMaterialScanMemo.reset();
        h.succeed();
    }

    @GameTest(template = "qa_empty_5x5", batch = "gtfluidlookup", timeoutTicks = 40)
    public static void boundTagsNeverRecordEmptyScan(GameTestHelper h) {
        FluidMaterialScanMemo.reset();
        ItemMaterialData.FLUID_MATERIAL.clear();
        ChemicalHelper.getMaterial(Fluids.WATER);
        long tags = BuiltInRegistries.FLUID.getTagNames().count();
        h.assertFalse(FluidMaterialScanMemo.skip(tags),
                "With material fluid tags bound the scan fills the map, so nothing may be memoized as empty");
        h.assertFalse(ItemMaterialData.FLUID_MATERIAL.isEmpty(), "Scan with bound tags must fill FLUID_MATERIAL");
        h.succeed();
    }

    private static Map<Fluid, Material> computeOriginalFluidMaterialMap() {
        Map<Fluid, Material> expected = new HashMap<>();
        Set<TagKey<Fluid>> allFluidTags = BuiltInRegistries.FLUID.getTagNames().collect(Collectors.toSet());
        for (Material material : GTCEuAPI.materialManager.getRegisteredMaterials()) {
            if (!material.hasProperty(PropertyKey.FLUID)) continue;
            FluidProperty property = material.getProperty(PropertyKey.FLUID);
            for (FluidStorageKey key : FluidStorageKey.allKeys()) {
                Fluid fluid = property.get(key);
                if (fluid == null) continue;
                TagKey<Fluid> tag = TagUtil.createFluidTag(BuiltInRegistries.FLUID.getKey(fluid).getPath());
                if (allFluidTags.remove(tag)) {
                    expected.put(fluid, material);
                }
            }
        }
        return expected;
    }
}
