package com.gtinfinityascension.ascopt.mixin.gtpreviews;

import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;

import com.gtinfinityascension.ascopt.compat.gtceu.MultiblockIngredients;
import it.unimi.dsi.fastutil.chars.Char2ObjectMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

// EN: When EMI collects multiblock ingredients, skip aisle copying and 3D BlockPattern allocation and
// read the unique predicates directly from symbolMap.
// PT: Quando o EMI coleta ingredientes de multibloco, pula a cópia de corredores e a alocação 3D do
// BlockPattern, lendo os predicados únicos direto do symbolMap.
// ZH: 当 EMI 收集多方块材料时，跳过通道复制与 3D BlockPattern 分配，直接从 symbolMap 读取唯一谓词。
@Mixin(value = FactoryBlockPattern.class, remap = false)
public abstract class FactoryBlockPatternMixin {

    @Shadow
    @Final
    private Char2ObjectMap<TraceabilityPredicate> symbolMap;

    @Inject(method = "aisle", at = @At("HEAD"), cancellable = true)
    private void ascopt$skipAisle(String[] aisle, CallbackInfoReturnable<FactoryBlockPattern> cir) {
        if (MultiblockIngredients.currentCapture() != null) {
            MultiblockIngredients.markAisle(aisle);
            cir.setReturnValue((FactoryBlockPattern) (Object) this);
        }
    }

    @Inject(method = "aisleRepeatable", at = @At("HEAD"), cancellable = true)
    private void ascopt$skipAisleRepeatable(int minRepeat, int maxRepeat, String[] aisle,
                                            CallbackInfoReturnable<FactoryBlockPattern> cir) {
        if (MultiblockIngredients.currentCapture() != null) {
            MultiblockIngredients.markAisle(aisle);
            cir.setReturnValue((FactoryBlockPattern) (Object) this);
        }
    }

    @Inject(method = "setRepeatable(II)Lcom/gregtechceu/gtceu/api/pattern/FactoryBlockPattern;",
            at = @At("HEAD"),
            cancellable = true)
    private void ascopt$skipSetRepeatable(int minRepeat, int maxRepeat,
                                          CallbackInfoReturnable<FactoryBlockPattern> cir) {
        if (MultiblockIngredients.currentCapture() != null) {
            cir.setReturnValue((FactoryBlockPattern) (Object) this);
        }
    }

    @Inject(method = "build", at = @At("HEAD"), cancellable = true)
    private void ascopt$capturePredicatesOnBuild(CallbackInfoReturnable<BlockPattern> cir) {
        List<TraceabilityPredicate> target = MultiblockIngredients.currentCapture();
        if (target != null) {
            symbolMap.char2ObjectEntrySet().forEach(e -> {
                if (MultiblockIngredients.used(e.getCharKey())) target.add(e.getValue());
            });
            // EN: Abort before returning so memoized pattern suppliers do not cache null.
            // PT: Aborta antes de retornar para que suppliers memoizados não cacheiem null.
            // ZH: 在返回前中止，防止带缓存的 pattern supplier 缓存 null。
            throw MultiblockIngredients.CAPTURE_DONE;
        }
    }
}
