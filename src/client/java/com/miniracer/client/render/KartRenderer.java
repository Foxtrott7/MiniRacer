package com.miniracer.client.render;

import com.miniracer.MiniRacerMod;
import com.miniracer.config.VehicleConfig;
import com.miniracer.entity.KartEntity;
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

public class KartRenderer extends EntityRenderer<KartEntity, KartRenderState> {
    public static final Identifier TEXTURE = MiniRacerMod.id("textures/entity/kart.png");
    private final KartModel model;

    public KartRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.72f;
        this.model = new KartModel(ctx.bakeLayer(KartModel.LAYER_LOCATION));
    }

    @Override
    public KartRenderState createRenderState() {
        return new KartRenderState();
    }

    @Override
    public void extractRenderState(KartEntity entity, KartRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.yRot = entity.getYRot(partialTick);
        state.steeringAngle = Mth.lerp(partialTick, entity.prevSteer, entity.getSteeringAngle());
        state.wheelSpinDeg = Mth.lerp(partialTick, entity.prevWheelSpinDeg, entity.getWheelSpinAngleDeg());
        state.suspBounce = Mth.lerp(partialTick, entity.prevFrontSusp, entity.getFrontSuspensionComp());

        VehicleConfig cfg = entity.getVehicleConfig();
        state.primaryColor = cfg.appearance().primaryColor();
        state.secondaryColor = cfg.appearance().secondaryColor();
        state.rimColor = cfg.appearance().rimColor();
        state.bodywork = cfg.kartBodywork();
        state.exhaust = cfg.kartExhaust();
        state.engine = cfg.kartEngine();
        state.headlightsOn = entity.areHeadlightsActive();
        state.underglowOn = cfg.appearance().underglowEnabled() && entity.isEngineRunning();
    }

    @Override
    public void submit(KartRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, 180.0f - state.yRot);
        poseStack.scale(-1.0f, -1.0f, 1.0f);
        poseStack.translate(0.0f, -1.501f + state.suspBounce * 0.04f, 0.0f);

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
