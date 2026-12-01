package com.gtinfinityascension.ascopt.gametest;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.blockentity.MetaMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.steam.SteamBoilerMachine;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.gtinfinityascension.ascopt.AscensionOptimizer;

@PrefixGameTestTemplate(false)
@GameTestHolder(AscensionOptimizer.MOD_ID)
public final class GtStreamsGameTests {

    private GtStreamsGameTests() {}

    @GameTest(template = "qa_empty_5x5", batch = "gtstreams", timeoutTicks = 40)
    public static void machineCapabilityHandlersMatchExpected(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, GTMachines.CHEMICAL_REACTOR[GTValues.LV].getBlock());
        MetaMachine machine = ((MetaMachineBlockEntity) h.getBlockEntity(pos)).getMetaMachine();

        for (Direction side : Direction.values()) {
            h.assertTrue(machine.getItemHandlerCap(side, true) != null,
                    "Expected item handler on side " + side);
            h.assertTrue(machine.getFluidHandlerCap(side, true) != null,
                    "Expected fluid handler on side " + side);
        }
        h.assertTrue(machine.getItemHandlerCap(null, false) != null, "Expected null-side item handler");
        h.assertTrue(machine.getFluidHandlerCap(null, false) != null, "Expected null-side fluid handler");
        h.succeed();
    }

    @GameTest(template = "qa_empty_5x5", batch = "gtstreams", timeoutTicks = 40)
    public static void steamBoilerExportsToAdjacentTank(GameTestHelper h) {
        BlockPos boilerPos = new BlockPos(2, 2, 2);
        BlockPos tankPos = boilerPos.above();
        h.setBlock(boilerPos, GTMachines.STEAM_SOLID_BOILER.left().getBlock());
        h.setBlock(tankPos, GTMachines.WOODEN_DRUM.getBlock());

        SteamBoilerMachine boiler = (SteamBoilerMachine) ((MetaMachineBlockEntity) h.getBlockEntity(boilerPos))
                .getMetaMachine();
        boiler.steamTank.fillInternal(GTMaterials.Steam.getFluid(1000), IFluidHandler.FluidAction.EXECUTE);

        h.runAfterDelay(10, () -> {
            IFluidHandler drum = h.getBlockEntity(tankPos)
                    .getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.DOWN).orElse(null);
            h.assertTrue(drum != null && !drum.getFluidInTank(0).isEmpty(),
                    "Expected steam boiler auto-output to export steam to adjacent drum");
            h.succeed();
        });
    }
}
