package com.gtinfinityascension.ascopt.mixin.gtfluidlookup;

import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.chemical.material.ItemMaterialData;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;

import com.gtinfinityascension.ascopt.compat.gtceu.FluidMaterialScanMemo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// EN: ChemicalHelper#getMaterial(Fluid) re-scans every material whenever FLUID_MATERIAL is empty. During recipe
// registration it stays empty (reinitializeMaterialData clears it and no material fluid tag exists yet), so each
// inputFluids() call paid a full scan. Skip it when there are no fluid tags, or when the last scan with the same tag
// names found nothing (see FluidMaterialScanMemo). Results are the same as GTCEu's.
// PT: ChemicalHelper#getMaterial(Fluid) varre todos os materiais sempre que FLUID_MATERIAL está vazio. No registro de
// receitas ele fica vazio (reinitializeMaterialData limpa e ainda não há tag de fluido de material), então cada
// inputFluids() pagava uma varredura inteira. Pula sem tags de fluido ou quando a última varredura com os mesmos nomes
// de tag não achou nada (ver FluidMaterialScanMemo). O resultado é o mesmo do GTCEu.
// ZH: 每当 FLUID_MATERIAL 为空时，ChemicalHelper#getMaterial(Fluid) 都会扫描全部材料。配方注册期间它一直为空
// （reinitializeMaterialData 会清空它，且尚无材料流体标签），因此每次 inputFluids() 都要完整扫描一次。
// 当没有流体标签，或上次以相同标签名扫描结果为空时跳过（见 FluidMaterialScanMemo）。结果与 GTCEu 相同。
@Mixin(value = ChemicalHelper.class, remap = false)
public abstract class ChemicalHelperMixin {

    @Inject(method = "getMaterial(Lnet/minecraft/world/level/material/Fluid;)Lcom/gregtechceu/gtceu/api/data/chemical/material/Material;",
            at = @At("HEAD"),
            cancellable = true)
    private static void ascopt$skipRepeatedEmptyScan(Fluid fluid, CallbackInfoReturnable<Material> cir) {
        if (!ItemMaterialData.FLUID_MATERIAL.isEmpty()) {
            return;
        }
        long tagCount = BuiltInRegistries.FLUID.getTagNames().count();
        if (tagCount == 0 || FluidMaterialScanMemo.skip(tagCount)) {
            cir.setReturnValue(GTMaterials.NULL);
        }
    }

    @Inject(method = "getMaterial(Lnet/minecraft/world/level/material/Fluid;)Lcom/gregtechceu/gtceu/api/data/chemical/material/Material;",
            at = @At("RETURN"))
    private static void ascopt$rememberEmptyScan(Fluid fluid, CallbackInfoReturnable<Material> cir) {
        if (ItemMaterialData.FLUID_MATERIAL.isEmpty()) {
            FluidMaterialScanMemo.record(BuiltInRegistries.FLUID.getTagNames().count(), true);
        }
    }
}
