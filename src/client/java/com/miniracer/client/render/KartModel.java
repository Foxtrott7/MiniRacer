package com.miniracer.client.render;

import com.miniracer.MiniRacerMod;
import com.miniracer.config.KartParts;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/**
 * Detailed multi-layer Go-Kart 3D model with animated steering wheel, front spindles,
 * spinning wheels, bodywork tiers (Naked / Sidepods / Pro Aero Wing), exhaust variants,
 * and independently color-tinted primary, secondary, rim, and emissive passes.
 */
public class KartModel extends EntityModel<KartRenderState> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(MiniRacerMod.id("kart"), "main");

    public final ModelPart baseGroup;
    public final ModelPart primaryGroup;
    public final ModelPart secondaryGroup;
    public final ModelPart rimGroup;
    public final ModelPart emissiveGroup;

    private final ModelPart wheelFL, wheelFR, wheelRL, wheelRR;
    private final ModelPart rimFL, rimFR, rimRL, rimRR;
    private final ModelPart steeringWheel;
    private final ModelPart sidepodLeft, sidepodRight, rearWing;
    private final ModelPart exhaustStock, exhaustRace;

    public KartModel(ModelPart root) {
        super(root, RenderTypes::entityCutout);
        this.baseGroup = root.getChild("base");
        this.primaryGroup = root.getChild("primary");
        this.secondaryGroup = root.getChild("secondary");
        this.rimGroup = root.getChild("rims");
        this.emissiveGroup = root.getChild("emissive");

        this.wheelFL = baseGroup.getChild("wheel_fl");
        this.wheelFR = baseGroup.getChild("wheel_fr");
        this.wheelRL = baseGroup.getChild("wheel_rl");
        this.wheelRR = baseGroup.getChild("wheel_rr");
        this.exhaustStock = baseGroup.getChild("exhaust_stock");
        this.exhaustRace = baseGroup.getChild("exhaust_race");

        this.sidepodLeft = primaryGroup.getChild("sidepod_left");
        this.sidepodRight = primaryGroup.getChild("sidepod_right");
        this.rearWing = primaryGroup.getChild("rear_wing");

        this.steeringWheel = secondaryGroup.getChild("steering_wheel");

        this.rimFL = rimGroup.getChild("rim_fl");
        this.rimFR = rimGroup.getChild("rim_fr");
        this.rimRL = rimGroup.getChild("rim_rl");
        this.rimRR = rimGroup.getChild("rim_rr");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // 1. BASE MECHANICAL GROUP (dark rubber tires, chassis rails, engine, seat, exhaust)
        PartDefinition base = root.addOrReplaceChild("base", CubeListBuilder.create()
                        // Floor pan & main rails
                        .texOffs(0, 0).addBox(-4.5f, 21.0f, -9.0f, 9, 1, 18)
                        .texOffs(0, 20).addBox(-6.0f, 20.5f, -7.0f, 1.5f, 1.2f, 14)
                        .texOffs(0, 20).addBox(4.5f, 20.5f, -7.0f, 1.5f, 1.2f, 14)
                        // Front & rear axles
                        .texOffs(0, 36).addBox(-7.5f, 20.2f, -8.0f, 15, 1.2f, 1.2f)
                        .texOffs(0, 36).addBox(-8.2f, 20.0f, 6.2f, 16.4f, 1.4f, 1.4f)
                        // Racing bucket seat
                        .texOffs(34, 20).addBox(-3.2f, 17.5f, -1.5f, 6.4f, 3.5f, 5.5f)
                        .texOffs(34, 20).addBox(-3.0f, 12.8f, 2.8f, 6.0f, 5.5f, 1.4f)
                        // Steering column
                        .texOffs(0, 40).addBox(-0.6f, 15.0f, -5.8f, 1.2f, 6.0f, 1.2f)
                        // Right-mounted engine block + airbox
                        .texOffs(36, 0).addBox(3.2f, 17.2f, 1.5f, 4.0f, 3.8f, 4.8f)
                        .texOffs(36, 10).addBox(3.5f, 15.8f, 2.2f, 3.2f, 1.6f, 3.2f)
                        // Rear brake disc + sprocket
                        .texOffs(40, 32).addBox(-2.0f, 18.8f, 5.5f, 0.8f, 3.8f, 3.8f)
                        .texOffs(40, 32).addBox(1.4f, 18.8f, 5.5f, 0.8f, 3.8f, 3.8f)
                        // Rear bumper crash bar
                        .texOffs(0, 48).addBox(-6.5f, 19.6f, 9.0f, 13.0f, 1.5f, 1.2f),
                PartPose.ZERO);

        base.addOrReplaceChild("exhaust_stock", CubeListBuilder.create()
                        .texOffs(20, 40).addBox(4.0f, 18.2f, 6.2f, 2.0f, 2.0f, 4.5f),
                PartPose.ZERO);
        base.addOrReplaceChild("exhaust_race", CubeListBuilder.create()
                        .texOffs(20, 40).addBox(3.8f, 17.6f, 5.5f, 2.6f, 2.8f, 6.2f),
                PartPose.ZERO);

        // 4 rubber tires
        base.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 52).addBox(-1.6f, -2.5f, -2.5f, 3.2f, 5.0f, 5.0f),
                PartPose.offset(-7.8f, 21.5f, -7.4f));
        base.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(0, 52).addBox(-1.6f, -2.5f, -2.5f, 3.2f, 5.0f, 5.0f),
                PartPose.offset(7.8f, 21.5f, -7.4f));
        base.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(18, 52).addBox(-2.2f, -2.8f, -2.8f, 4.4f, 5.6f, 5.6f),
                PartPose.offset(-8.4f, 21.2f, 6.8f));
        base.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(18, 52).addBox(-2.2f, -2.8f, -2.8f, 4.4f, 5.6f, 5.6f),
                PartPose.offset(8.4f, 21.2f, 6.8f));

        // 2. PRIMARY BODYWORK GROUP (tinted with primaryColor)
        PartDefinition primary = root.addOrReplaceChild("primary", CubeListBuilder.create()
                        // Sculpted front nose cone + Nassau panel
                        .texOffs(0, 0).addBox(-5.2f, 19.2f, -12.0f, 10.4f, 2.4f, 3.6f)
                        .texOffs(0, 6).addBox(-2.2f, 15.8f, -8.5f, 4.4f, 3.8f, 3.5f),
                PartPose.ZERO);

        primary.addOrReplaceChild("sidepod_left", CubeListBuilder.create()
                        .texOffs(0, 12).addBox(-8.2f, 18.4f, -4.5f, 3.0f, 3.2f, 9.2f),
                PartPose.ZERO);
        primary.addOrReplaceChild("sidepod_right", CubeListBuilder.create()
                        .texOffs(0, 12).addBox(5.2f, 18.4f, -4.5f, 3.0f, 3.2f, 9.2f),
                PartPose.ZERO);
        primary.addOrReplaceChild("rear_wing", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-7.8f, 12.5f, 8.2f, 15.6f, 1.2f, 3.6f)
                        .texOffs(0, 12).addBox(-6.5f, 13.7f, 8.8f, 1.0f, 6.0f, 1.6f)
                        .texOffs(0, 12).addBox(5.5f, 13.7f, 8.8f, 1.0f, 6.0f, 1.6f),
                PartPose.ZERO);

        // 3. SECONDARY ACCENT GROUP (tinted with secondaryColor)
        PartDefinition secondary = root.addOrReplaceChild("secondary", CubeListBuilder.create()
                        .texOffs(0, 6).addBox(-2.0f, 18.8f, -12.1f, 4.0f, 1.4f, 3.5f)
                        .texOffs(0, 6).addBox(-1.6f, 15.9f, -8.6f, 3.2f, 2.2f, 0.5f),
                PartPose.ZERO);
        secondary.addOrReplaceChild("steering_wheel", CubeListBuilder.create()
                        .texOffs(40, 42).addBox(-2.4f, -2.0f, -0.5f, 4.8f, 4.0f, 1.0f),
                PartPose.offsetAndRotation(0.0f, 14.6f, -5.2f, -0.45f, 0.0f, 0.0f));

        // 4. RIM GROUP (tinted with rimColor)
        PartDefinition rims = root.addOrReplaceChild("rims", CubeListBuilder.create(), PartPose.ZERO);
        rims.addOrReplaceChild("rim_fl", CubeListBuilder.create().texOffs(40, 52).addBox(-1.7f, -1.3f, -1.3f, 3.4f, 2.6f, 2.6f),
                PartPose.offset(-7.8f, 21.5f, -7.4f));
        rims.addOrReplaceChild("rim_fr", CubeListBuilder.create().texOffs(40, 52).addBox(-1.7f, -1.3f, -1.3f, 3.4f, 2.6f, 2.6f),
                PartPose.offset(7.8f, 21.5f, -7.4f));
        rims.addOrReplaceChild("rim_rl", CubeListBuilder.create().texOffs(40, 52).addBox(-2.3f, -1.5f, -1.5f, 4.6f, 3.0f, 3.0f),
                PartPose.offset(-8.4f, 21.2f, 6.8f));
        rims.addOrReplaceChild("rim_rr", CubeListBuilder.create().texOffs(40, 52).addBox(-2.3f, -1.5f, -1.5f, 4.6f, 3.0f, 3.0f),
                PartPose.offset(8.4f, 21.2f, 6.8f));

        // 5. EMISSIVE LED HEADLIGHTS / UNDERGLOW
        root.addOrReplaceChild("emissive", CubeListBuilder.create()
                        .texOffs(52, 0).addBox(-4.6f, 19.6f, -12.2f, 2.0f, 1.0f, 0.4f)
                        .texOffs(52, 0).addBox(2.6f, 19.6f, -12.2f, 2.0f, 1.0f, 0.4f),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(KartRenderState state) {
        super.setupAnim(state);
        float steerRad = state.steeringAngle * 0.45f;
        float spinRad = (float) Math.toRadians(state.wheelSpinDeg);

        wheelFL.yRot = steerRad;
        wheelFR.yRot = steerRad;
        rimFL.yRot = steerRad;
        rimFR.yRot = steerRad;

        wheelFL.xRot = spinRad;
        wheelFR.xRot = spinRad;
        wheelRL.xRot = spinRad;
        wheelRR.xRot = spinRad;
        rimFL.xRot = spinRad;
        rimFR.xRot = spinRad;
        rimRL.xRot = spinRad;
        rimRR.xRot = spinRad;

        steeringWheel.zRot = -state.steeringAngle * 0.65f;

        boolean hasPods = state.bodywork != KartParts.BodyworkType.CLASSIC_NAKED;
        sidepodLeft.visible = hasPods;
        sidepodRight.visible = hasPods;
        rearWing.visible = state.bodywork == KartParts.BodyworkType.PRO_AERO_WING;

        boolean raceEx = state.exhaust != KartParts.ExhaustType.STOCK_MUFFLER;
        exhaustStock.visible = !raceEx;
        exhaustRace.visible = raceEx;
    }
}
