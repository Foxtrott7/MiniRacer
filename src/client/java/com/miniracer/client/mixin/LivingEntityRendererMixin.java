package com.miniracer.client.mixin;

import com.miniracer.client.render.PitbikeRiderPose;
import com.miniracer.entity.PitbikeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tilts the rider together with the Pitbike during cornering lean and wheelies.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, S extends LivingEntityRenderState> {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void miniracer$extractPitbikePose(T entity, S state, float partialTick, CallbackInfo ci) {
        if (entity.getVehicle() instanceof PitbikeEntity pitbike) {
            float lean = Mth.lerp(partialTick, pitbike.prevLeanDeg, pitbike.getLeanAngleDeg());
            float wheelie = Mth.lerp(partialTick, pitbike.prevWheelieDeg, pitbike.getWheelieAngleDeg());
            state.setData(PitbikeRiderPose.KEY, new PitbikeRiderPose(lean, wheelie));
        } else {
            state.setData(PitbikeRiderPose.KEY, null);
        }
    }

    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("TAIL"))
    private void miniracer$applyPitbikeRiderLean(S state, PoseStack poseStack, float bodyRot, float scale, CallbackInfo ci) {
        PitbikeRiderPose pose = state.getData(PitbikeRiderPose.KEY);
        if (pose != null && (Math.abs(pose.leanDeg()) > 0.1f || Math.abs(pose.wheelieDeg()) > 0.1f)) {
            poseStack.rotateDegrees(Axis.ZP, pose.leanDeg());
            poseStack.rotateDegrees(Axis.XP, -pose.wheelieDeg() * 0.65f);
        }
    }
}
