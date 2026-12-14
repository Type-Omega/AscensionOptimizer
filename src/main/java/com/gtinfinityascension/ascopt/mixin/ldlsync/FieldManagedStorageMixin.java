package com.gtinfinityascension.ascopt.mixin.ldlsync;

import com.lowdragmc.lowdraglib.syncdata.field.FieldManagedStorage;

import com.gtinfinityascension.ascopt.compat.ldlib.DirtyBits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.BitSet;

// EN: LDLib marks every synced field clean after each sync with BitSet.set(i, false); clearing a bit always rescans the
// BitSet (recalculateWordsInUse), even when the bit was already clear. That was 4 % of the server thread on the
// reference factory (JFR). Clearing only a set bit leaves the same BitSet; onSyncChanged still runs as before.
// PT: O LDLib marca cada campo sincronizado como limpo após cada sync com BitSet.set(i, false); limpar um bit sempre
// reavalia o BitSet (recalculateWordsInUse), mesmo com o bit já limpo. Eram 4 % da thread do servidor na fábrica de
// referência (JFR). Limpar só bit ligado deixa o mesmo BitSet; onSyncChanged continua sendo chamado como antes.
// ZH: LDLib 每次同步后用 BitSet.set(i, false) 将每个同步字段标记为干净；清除位总会重新扫描 BitSet
// （recalculateWordsInUse），即使该位已是 0。在参考工厂中这占服务器线程的 4 %（JFR）。只清除已置位的位，
// BitSet 结果相同；onSyncChanged 仍照常调用。
@Mixin(value = FieldManagedStorage.class, remap = false)
public abstract class FieldManagedStorageMixin {

    @Redirect(method = { "lambda$init$1", "lambda$init$2" },
              at = @At(value = "INVOKE", target = "Ljava/util/BitSet;set(IZ)V"),
              require = 2)
    private void ascopt$setDirtyBit(BitSet bits, int index, boolean value) {
        DirtyBits.set(bits, index, value);
    }
}
