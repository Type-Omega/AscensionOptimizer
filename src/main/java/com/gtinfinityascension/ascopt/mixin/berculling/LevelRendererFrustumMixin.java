package com.gtinfinityascension.ascopt.mixin.berculling;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.culling.Frustum;

import com.gtinfinityascension.ascopt.client.BerCullingLogic;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererFrustumMixin {

    @Shadow
    private Frustum cullingFrustum;

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void ascopt$captureFrustum(
                                       PoseStack poseStack,
                                       float partialTick,
                                       long finishNanoTime,
                                       boolean renderBlockOutline,
                                       Camera camera,
                                       GameRenderer gameRenderer,
                                       LightTexture lightTexture,
                                       Matrix4f projectionMatrix,
                                       CallbackInfo ci) {
        BerCullingLogic.onFrameStart(this.cullingFrustum);
    }
}
