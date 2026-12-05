package com.miniracer.client.render;

import com.miniracer.MiniRacerMod;
import com.miniracer.config.VehicleConfig;
import com.miniracer.entity.PitbikeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class PitbikeRenderer extends EntityRenderer<PitbikeEntity, PitbikeRenderState> {
    public static final Identifier TEXTURE = MiniRacerMod.id("textures/entity/pitbike.png");
    private final PitbikeModel model;

    public PitbikeRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.56f;
        this.model = new PitbikeModel(ctx.bakeLayer(PitbikeModel.LAYER_LOCATION));
    }

    @Override
    public PitbikeRenderState createRenderState() {
        return new PitbikeRenderState();
    }

    @Override
    public void extractRenderState(PitbikeEntity entity, PitbikeRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.yRot = entity.getYRot(partialTick);
        state.leanAngleDeg = Mth.lerp(partialTick, entity.prevLeanDeg, entity.getLeanAngleDeg());
        state.wheeliePitchDeg = Mth.lerp(partialTick, entity.prevWheelieDeg, entity.getWheelieAngleDeg());
        state.steeringAngle = Mth.lerp(partialTick, entity.prevSteer, entity.getSteeringAngle());
        state.wheelSpinDeg = Mth.lerp(partialTick, entity.prevWheelSpinDeg, entity.getWheelSpinAngleDeg());
        state.frontSuspComp = Mth.lerp(partialTick, entity.prevFrontSusp, entity.getFrontSuspensionComp());
        state.rearSuspComp = Mth.lerp(partialTick, entity.prevRearSusp, entity.getRearSuspensionComp());

        VehicleConfig cfg = entity.getVehicleConfig();
        state.primaryColor = cfg.appearance().primaryColor();
        state.secondaryColor = cfg.appearance().secondaryColor();
        state.rimColor = cfg.appearance().rimColor();
        state.bodywork = cfg.pitbikeBodywork();
        state.suspension = cfg.pitbikeSuspension();
        state.tires = cfg.pitbikeTires();
        state.exhaust = cfg.pitbikeExhaust();
        state.headlightsOn = entity.areHeadlightsActive();
    }

    @Override
    public void submit(PitbikeRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, 180.0f - state.yRot);
        // Dynamic cornering lean angle & wheelie pitch around rear axle pivot!
        poseStack.rotateDegrees(Axis.ZP, state.leanAngleDeg);
        poseStack.translate(0.0f, 0.25f, -0.52f);
        poseStack.rotateDegrees(Axis.XP, -state.wheeliePitchDeg);
        poseStack.translate(0.0f, -0.25f, 0.52f);

        poseStack.scale(-1.0f, -1.0f, 1.0f);
        poseStack.translate(0.0f, -1.501f + state.rearSuspComp * 0.08f, 0.0f);

        model.setupAnim(state);

        int overlay = OverlayTexture.NO_OVERLAY;
        var rt = RenderTypes.entityCutout(TEXTURE);

        collector.submitModelPart(model.baseGroup, poseStack, rt, state.lightCoords, overlay, null, 0xFFFFFFFF, state.outlineColor);
        collector.submitModelPart(model.primaryGroup, poseStack, rt, state.lightCoords, overlay, null, 0xFF000000 | state.primaryColor, state.outlineColor);
        collector.submitModelPart(model.secondaryGroup, poseStack, rt, state.lightCoords, overlay, null, 0xFF000000 | state.secondaryColor, state.outlineColor);
        collector.submitModelPart(model.rimGroup, poseStack, rt, state.lightCoords, overlay, null, 0xFF000000 | state.rimColor, state.outlineColor);

        if (state.headlightsOn) {
            collector.submitModelPart(model.emissiveGroup, poseStack, RenderTypes.entityTranslucentEmissive(TEXTURE),
                    0x00F000F0, overlay, null, 0xFFE8FAFF, state.outlineColor);
        }

        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
}
