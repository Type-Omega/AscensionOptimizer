package com.gtinfinityascension.ascopt.mixin.gtstreams;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.steam.SteamBoilerMachine;
import com.gregtechceu.gtceu.api.machine.steam.SteamWorkableMachine;
import com.gregtechceu.gtceu.utils.GTTransferUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Arrays;

// EN: Replaces Direction.stream() in SteamBoilerMachine#updateAutoOutputSubscription and #autoOutput
// with a loop over a static Direction[] array. @Overwrite avoids Stream and CallbackInfo allocations.
// PT: Troca Direction.stream() em SteamBoilerMachine#updateAutoOutputSubscription e #autoOutput
// por um laco sobre um array estatico Direction[]. @Overwrite evita alocacoes de Stream e CallbackInfo.
// ZH: 用静态 Direction[] 数组循环替换 SteamBoilerMachine#updateAutoOutputSubscription 与 #autoOutput 中的 Direction.stream()。
// 使用 @Overwrite 以避免 Stream 与 CallbackInfo 的分配。
@Mixin(value = SteamBoilerMachine.class, remap = false)
public abstract class SteamBoilerMachineMixin extends SteamWorkableMachine {

    private static final Direction[] ASCOPT_SIDES = Direction.values();
    private static final Direction[] ASCOPT_NO_DIRS = new Direction[0];

    @Shadow
    @Nullable
    protected TickableSubscription autoOutputSubs;

    protected SteamBoilerMachineMixin(IMachineBlockEntity holder, boolean isHighPressure, Object... args) {
        super(holder, isHighPressure, args);
    }

    /**
     * @author AscensionOptimizer
     * @reason Avoid Direction.stream() allocation when checking adjacent fluid handlers.
     */
    @Overwrite
    protected void updateAutoOutputSubscription() {
        Direction front = getFrontFacing();
        Level level = getLevel();
        BlockPos pos = getPos();
        boolean hasNeighbor = false;
        for (Direction direction : ASCOPT_SIDES) {
            if (direction != front && direction != Direction.DOWN &&
                    GTTransferUtils.hasAdjacentFluidHandler(level, pos, direction)) {
                hasNeighbor = true;
                break;
            }
        }
        if (hasNeighbor) {
            autoOutputSubs = subscribeServerTick(autoOutputSubs, this::autoOutput);
        } else if (autoOutputSubs != null) {
            autoOutputSubs.unsubscribe();
            autoOutputSubs = null;
        }
    }

    /**
     * @author AscensionOptimizer
     * @reason Avoid Direction.stream() pipeline allocation every 5 ticks per boiler.
     */
    @Overwrite
    protected void autoOutput() {
        if (getOffsetTimer() % 5 == 0) {
            Direction front = getFrontFacing();
            Level level = getLevel();
            BlockPos pos = getPos();
            Direction[] targets = new Direction[5];
            int count = 0;
            for (Direction direction : ASCOPT_SIDES) {
                if (direction != front && direction != Direction.DOWN &&
                        GTTransferUtils.hasAdjacentFluidHandler(level, pos, direction)) {
                    targets[count++] = direction;
                }
            }
            steamTank.exportToNearby(count == 0 ? ASCOPT_NO_DIRS :
                    count == targets.length ? targets : Arrays.copyOf(targets, count));
            updateAutoOutputSubscription();
        }
    }
}
