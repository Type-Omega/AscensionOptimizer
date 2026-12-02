package com.gtinfinityascension.ascopt.mixin.gtfluidlookup;

import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.chemical.material.ItemMaterialData;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// EN: Skips the full material/tag scan in ChemicalHelper#getMaterial(Fluid) when fluid tags are not bound yet.
// Otherwise FLUID_MATERIAL stays empty and every call during recipe registration re-scans all materials.
// PT: Pula a varredura completa de materiais e tags em ChemicalHelper#getMaterial(Fluid) enquanto as tags de fluido
// ainda não existem. Sem isso, FLUID_MATERIAL continua vazio e toda chamada no registro de receitas re-varre tudo.
// ZH: 在流体标签尚未绑定时跳过 ChemicalHelper#getMaterial(Fluid) 中的全量材料与标签扫描。
// 否则 FLUID_MATERIAL 会一直为空，导致配方注册期间的每次调用都重复扫描所有材料。
@Mixin(value = ChemicalHelper.class, remap = false)
public abstract class ChemicalHelperMixin {

    @Inject(method = "getMaterial(Lnet/minecraft/world/level/material/Fluid;)Lcom/gregtechceu/gtceu/api/data/chemical/material/Material;",
            at = @At("HEAD"),
            cancellable = true)
    private static void ascopt$skipScanBeforeFluidTags(Fluid fluid, CallbackInfoReturnable<Material> cir) {
        if (ItemMaterialData.FLUID_MATERIAL.isEmpty() && BuiltInRegistries.FLUID.getTagNames().findAny().isEmpty()) {
            cir.setReturnValue(GTMaterials.NULL);
        }
    }
}
