package com.gtinfinityascension.ascopt.gametest;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.blockentity.MetaMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.steam.SteamBoilerMachine;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.gtinfinityascension.ascopt.AscensionOptimizer;

import java.lang.reflect.Field;

@PrefixGameTestTemplate(false)
@GameTestHolder(AscensionOptimizer.MOD_ID)
public final class GtStreamsGameTests {

    private static final Field AUTO_OUTPUT_SUBS;

    static {
        try {
            AUTO_OUTPUT_SUBS = SteamBoilerMachine.class.getDeclaredField("autoOutputSubs");
            AUTO_OUTPUT_SUBS.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private GtStreamsGameTests() {}

    @GameTest(template = "qa_empty_5x5", batch = "gtstreams", timeoutTicks = 40)
    public static void steamBoilerExportsToSideButNotFrontOrBottom(GameTestHelper h) {
        BlockPos boilerPos = new BlockPos(2, 2, 2);
        h.setBlock(boilerPos, GTMachines.STEAM_SOLID_BOILER.left().getBlock());
        SteamBoilerMachine boiler = (SteamBoilerMachine) ((MetaMachineBlockEntity) h.getBlockEntity(boilerPos))
                .getMetaMachine();

        Direction front = boiler.getFrontFacing();
        BlockPos upPos = boilerPos.above();
        BlockPos frontPos = boilerPos.relative(front);
        BlockPos downPos = boilerPos.below();

        h.setBlock(upPos, GTMachines.FLUID_IMPORT_HATCH[GTValues.LV].getBlock());
        h.setBlock(frontPos, GTMachines.FLUID_IMPORT_HATCH[GTValues.LV].getBlock());
        h.setBlock(downPos, GTMachines.FLUID_IMPORT_HATCH[GTValues.LV].getBlock());

        boiler.steamTank.fillInternal(GTMaterials.Steam.getFluid(1000), IFluidHandler.FluidAction.EXECUTE);

        h.runAfterDelay(10, () -> {
            IFluidHandler upDrum = h.getBlockEntity(upPos)
                    .getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.DOWN).orElse(null);
            IFluidHandler frontDrum = h.getBlockEntity(frontPos)
                    .getCapability(ForgeCapabilities.FLUID_HANDLER, front.getOpposite()).orElse(null);
            IFluidHandler downDrum = h.getBlockEntity(downPos)
                    .getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElse(null);

            h.assertTrue(upDrum != null && !upDrum.getFluidInTank(0).isEmpty(),
                    "Expected steam boiler to export steam to top hatch (boilerTank=" +
                            boiler.steamTank.getFluidInTank(0).getAmount() + ")");
            h.assertTrue(frontDrum != null && frontDrum.getFluidInTank(0).isEmpty(),
                    "Expected steam boiler NOT to export steam through front face");
            h.assertTrue(downDrum != null && downDrum.getFluidInTank(0).isEmpty(),
                    "Expected steam boiler NOT to export steam through bottom face");
            h.succeed();
        });
    }

    @GameTest(template = "qa_empty_5x5", batch = "gtstreams", timeoutTicks = 40)
    public static void autoOutputSubscriptionTogglesWithNeighbor(GameTestHelper h) {
        BlockPos boilerPos = new BlockPos(2, 2, 2);
        BlockPos upPos = boilerPos.above();
        h.setBlock(boilerPos, GTMachines.STEAM_SOLID_BOILER.left().getBlock());
        SteamBoilerMachine boiler = (SteamBoilerMachine) ((MetaMachineBlockEntity) h.getBlockEntity(boilerPos))
                .getMetaMachine();

        h.runAfterDelay(2, () -> {
            h.assertTrue(getAutoOutputSub(boiler) == null,
                    "Expected autoOutputSubs to be null with no adjacent fluid handler");

            h.setBlock(upPos, GTMachines.STEEL_DRUM.getBlock());
            TickableSubscription sub = getAutoOutputSub(boiler);
            h.assertTrue(sub != null && sub.isStillSubscribed(),
                    "Expected autoOutputSubs to subscribe when adjacent fluid handler appears");

            h.setBlock(upPos, Blocks.AIR);
            h.assertTrue(getAutoOutputSub(boiler) == null,
                    "Expected autoOutputSubs to unsubscribe when adjacent fluid handler disappears");
            h.succeed();
        });
    }

    private static TickableSubscription getAutoOutputSub(SteamBoilerMachine boiler) {
        try {
            return (TickableSubscription) AUTO_OUTPUT_SUBS.get(boiler);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }
}
