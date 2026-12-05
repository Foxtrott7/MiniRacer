package com.miniracer.client.render;

import com.miniracer.MiniRacerMod;
import com.miniracer.config.PitbikeParts;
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
 * Detailed Pitbike 3D model with proper forward-raked front fork (2 concentric wheels only!),
 * telescoping USD fork travel, articulated rear swingarm, exhaust tiers, and color-tinted passes.
 */
public class PitbikeModel extends EntityModel<PitbikeRenderState> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(MiniRacerMod.id("pitbike"), "main");

    private static final float FORK_RAKE = -0.28f; // angles fork forward toward -Z

    public final ModelPart baseGroup;
    public final ModelPart primaryGroup;
    public final ModelPart secondaryGroup;
    public final ModelPart rimGroup;
    public final ModelPart emissiveGroup;

    private final ModelPart frontForkBase, frontWheelBase, rearWheelBase, exhaustRace;
    private final ModelPart frontFenderPrim, frontPlatePrim, handguardsPrim;
    private final ModelPart frontForkSec;
    private final ModelPart frontForkRim, frontRim, rearRim;
    private final ModelPart headlightEmissive;

    public PitbikeModel(ModelPart root) {
        super(root, RenderTypes::entityCutout);
        this.baseGroup = root.getChild("base");
        this.primaryGroup = root.getChild("primary");
        this.secondaryGroup = root.getChild("secondary");
        this.rimGroup = root.getChild("rims");
        this.emissiveGroup = root.getChild("emissive");

        this.frontForkBase = baseGroup.getChild("front_fork_base");
        this.frontWheelBase = frontForkBase.getChild("front_wheel_base");
        this.rearWheelBase = baseGroup.getChild("rear_wheel_base");
        this.exhaustRace = baseGroup.getChild("exhaust_race");

        this.frontFenderPrim = primaryGroup.getChild("front_fender");
        this.frontPlatePrim = primaryGroup.getChild("front_plate");
        this.handguardsPrim = frontPlatePrim.getChild("handguards");

        this.frontForkSec = secondaryGroup.getChild("front_fork_sec");
        this.frontForkRim = rimGroup.getChild("front_fork_rim");
        this.frontRim = frontForkRim.getChild("front_rim");
        this.rearRim = rimGroup.getChild("rear_rim");
        this.headlightEmissive = emissiveGroup.getChild("headlight");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // 1. BASE MECHANICALS
        PartDefinition base = root.addOrReplaceChild("base", CubeListBuilder.create()
                        // Engine crankcase + forward-slanted cylinder
                        .texOffs(34, 0).addBox(-2.2f, 15.2f, -2.5f, 4.4f, 4.2f, 5.0f)
                        .texOffs(34, 10).addBox(-1.6f, 13.0f, -5.2f, 3.2f, 3.0f, 3.2f)
                        // Perimeter frame cradle
                        .texOffs(0, 0).addBox(-1.8f, 12.2f, -5.5f, 3.6f, 2.0f, 9.5f)
                        .texOffs(0, 12).addBox(-1.5f, 13.2f, 3.5f, 3.0f, 1.8f, 6.2f)
                        // Rear swingarm + mono-shock
                        .texOffs(0, 22).addBox(-2.0f, 17.8f, 2.2f, 4.0f, 1.4f, 6.8f)
                        .texOffs(22, 22).addBox(-0.7f, 13.6f, 3.0f, 1.4f, 4.2f, 1.4f)
                        // Seat
                        .texOffs(28, 22).addBox(-2.1f, 11.2f, -0.5f, 4.2f, 2.0f, 8.6f)
                        // Stock exhaust
                        .texOffs(20, 36).addBox(1.8f, 14.5f, 1.5f, 1.6f, 1.8f, 6.8f),
                PartPose.ZERO);

        base.addOrReplaceChild("exhaust_race", CubeListBuilder.create()
                        .texOffs(20, 36).addBox(1.7f, 13.6f, 1.0f, 2.0f, 2.4f, 8.0f),
                PartPose.ZERO);

        base.addOrReplaceChild("rear_wheel_base", CubeListBuilder.create()
                        .texOffs(0, 44).addBox(-1.8f, -4.2f, -4.2f, 3.6f, 8.4f, 8.4f),
                PartPose.offset(0.0f, 19.8f, 8.4f));

        PartDefinition forkBase = base.addOrReplaceChild("front_fork_base", CubeListBuilder.create()
                        // Steering triple clamp & lower fork legs
                        .texOffs(48, 20).addBox(-2.3f, -1.0f, -0.8f, 4.6f, 1.5f, 1.6f)
                        .texOffs(48, 24).addBox(-2.2f, 0.5f, -0.6f, 1.1f, 9.2f, 1.2f)
                        .texOffs(48, 24).addBox(1.1f, 0.5f, -0.6f, 1.1f, 9.2f, 1.2f)
                        // Wide MX handlebars + grips
                        .texOffs(34, 34).addBox(-5.8f, -2.5f, -0.4f, 11.6f, 0.9f, 0.9f),
                PartPose.offsetAndRotation(0.0f, 10.6f, -6.2f, FORK_RAKE, 0.0f, 0.0f));

        forkBase.addOrReplaceChild("front_wheel_base", CubeListBuilder.create()
                        .texOffs(0, 44).addBox(-1.6f, -4.4f, -4.4f, 3.2f, 8.8f, 8.8f),
                PartPose.offset(0.0f, 9.2f, 0.0f));

        // 2. PRIMARY PLASTICS GROUP
        PartDefinition primary = root.addOrReplaceChild("primary", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.8f, 11.4f, -4.2f, 5.6f, 3.2f, 4.8f)
                        .texOffs(0, 10).addBox(-2.2f, 11.8f, 4.2f, 4.4f, 1.1f, 5.6f),
                PartPose.ZERO);

        primary.addOrReplaceChild("front_fender", CubeListBuilder.create()
                        .texOffs(0, 10).addBox(-1.6f, 1.8f, -5.2f, 3.2f, 0.9f, 5.5f),
                PartPose.offsetAndRotation(0.0f, 11.0f, -6.2f, 0.10f, 0.0f, 0.0f));

        PartDefinition plate = primary.addOrReplaceChild("front_plate", CubeListBuilder.create()
                        .texOffs(0, 6).addBox(-2.1f, -1.8f, -1.4f, 4.2f, 3.4f, 0.9f),
                PartPose.offsetAndRotation(0.0f, 10.6f, -6.2f, FORK_RAKE, 0.0f, 0.0f));
        plate.addOrReplaceChild("handguards", CubeListBuilder.create()
                        .texOffs(0, 6).addBox(-6.0f, -2.8f, -1.3f, 2.4f, 1.4f, 1.0f)
                        .texOffs(0, 6).addBox(3.6f, -2.8f, -1.3f, 2.4f, 1.4f, 1.0f),
                PartPose.ZERO);

        // 3. SECONDARY GROUP (frame accents, anodized USD fork uppers)
        PartDefinition secondary = root.addOrReplaceChild("secondary", CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-2.5f, 12.6f, 2.2f, 5.0f, 2.2f, 5.0f),
                PartPose.ZERO);
        secondary.addOrReplaceChild("front_fork_sec", CubeListBuilder.create()
                        .texOffs(48, 24).addBox(-2.4f, -0.5f, -0.7f, 1.4f, 5.4f, 1.4f)
                        .texOffs(48, 24).addBox(1.0f, -0.5f, -0.7f, 1.4f, 5.4f, 1.4f),
                PartPose.offsetAndRotation(0.0f, 10.6f, -6.2f, FORK_RAKE, 0.0f, 0.0f));

        // 4. RIM GROUP (concentric with front_wheel_base & rear_wheel_base!)
        PartDefinition rims = root.addOrReplaceChild("rims", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition forkRim = rims.addOrReplaceChild("front_fork_rim", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0f, 10.6f, -6.2f, FORK_RAKE, 0.0f, 0.0f));
        forkRim.addOrReplaceChild("front_rim", CubeListBuilder.create()
                        .texOffs(34, 48).addBox(-1.7f, -2.6f, -2.6f, 3.4f, 5.2f, 5.2f),
                PartPose.offset(0.0f, 9.2f, 0.0f));
        rims.addOrReplaceChild("rear_rim", CubeListBuilder.create()
                        .texOffs(34, 48).addBox(-1.9f, -2.5f, -2.5f, 3.8f, 5.0f, 5.0f),
                PartPose.offset(0.0f, 19.8f, 8.4f));

        // 5. EMISSIVE HEADLIGHT
        PartDefinition emissive = root.addOrReplaceChild("emissive", CubeListBuilder.create(), PartPose.ZERO);
        emissive.addOrReplaceChild("headlight", CubeListBuilder.create()
                        .texOffs(52, 0).addBox(-1.4f, -1.2f, -1.6f, 2.8f, 1.8f, 0.4f),
                PartPose.offsetAndRotation(0.0f, 10.6f, -6.2f, FORK_RAKE, 0.0f, 0.0f));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(PitbikeRenderState state) {
        super.setupAnim(state);
        float steerRad = state.steeringAngle * 0.42f;
        float spinRad = (float) Math.toRadians(state.wheelSpinDeg);

        frontForkBase.yRot = steerRad;
        frontForkSec.yRot = steerRad;
        frontForkRim.yRot = steerRad;
        frontFenderPrim.yRot = steerRad;
        frontPlatePrim.yRot = steerRad;
        headlightEmissive.yRot = steerRad;

        float compPx = state.frontSuspComp * 2.2f;
        frontForkBase.setPos(0.0f, 10.6f + compPx, -6.2f);
        frontForkRim.setPos(0.0f, 10.6f + compPx, -6.2f);
        frontPlatePrim.setPos(0.0f, 10.6f + compPx, -6.2f);
        headlightEmissive.setPos(0.0f, 10.6f + compPx, -6.2f);

        frontWheelBase.xRot = spinRad;
        rearWheelBase.xRot = spinRad;
        frontRim.xRot = spinRad;
        rearRim.xRot = spinRad;

        handguardsPrim.visible = state.bodywork == PitbikeParts.BodyworkType.SUPERMOTO_KIT;
        exhaustRace.visible = state.exhaust != PitbikeParts.ExhaustType.STOCK_SILENCER;
    }
}
