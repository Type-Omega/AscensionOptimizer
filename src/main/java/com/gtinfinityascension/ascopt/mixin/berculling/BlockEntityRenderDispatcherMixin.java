package com.gtinfinityascension.ascopt.mixin.berculling;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.gtinfinityascension.ascopt.client.BerCullingLogic;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {

    @Inject(method = "setupAndRender", at = @At("HEAD"), cancellable = true)
    private static <T extends BlockEntity> void ascopt$cullBlockEntity(
                                                                       BlockEntityRenderer<T> renderer,
                                                                       T blockEntity,
                                                                       float partialTick,
                                                                       PoseStack poseStack,
                                                                       MultiBufferSource bufferSource,
                                                                       CallbackInfo ci) {
        if (BerCullingLogic.shouldCullBlockEntity(
                blockEntity,
                renderer,
                Minecraft.getInstance().gameRenderer.getMainCamera())) {
            ci.cancel();
        }
    }
}
