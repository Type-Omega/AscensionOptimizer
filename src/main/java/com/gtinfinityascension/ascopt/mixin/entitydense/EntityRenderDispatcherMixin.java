package com.gtinfinityascension.ascopt.mixin.entitydense;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.Vec3;

import com.gtinfinityascension.ascopt.client.EntityDenseLogic;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void ascopt$cullDenseEntity(
                                                           E entity,
                                                           Frustum frustum,
                                                           double camX,
                                                           double camY,
                                                           double camZ,
                                                           CallbackInfoReturnable<Boolean> cir) {
        Camera cam = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vec3 cp = cam != null ? cam.getPosition() : new Vec3(camX, camY, camZ);
        if (EntityDenseLogic.shouldCullInFrame(entity, cp.x, cp.y, cp.z)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "renderShadow", at = @At("HEAD"), cancellable = true)
    private static void ascopt$skipBlobShadow(
                                              PoseStack poseStack,
                                              MultiBufferSource buffer,
                                              Entity entity,
                                              float weight,
                                              float partialTicks,
                                              LevelReader level,
                                              float radius,
                                              CallbackInfo ci) {
        if (EntityDenseLogic.shouldSkipBlobShadow(entity)) {
            ci.cancel();
        }
    }
}
