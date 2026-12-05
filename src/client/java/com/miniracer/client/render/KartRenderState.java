package com.miniracer.client.render;

import com.miniracer.config.KartParts;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class KartRenderState extends EntityRenderState {
    public float yRot;
    public float steeringAngle;
    public float wheelSpinDeg;
    public float suspBounce;
    public int primaryColor = 0xE53935;
    public int secondaryColor = 0xFFFFFF;
    public int rimColor = 0x202226;
    public KartParts.BodyworkType bodywork = KartParts.BodyworkType.SPORT_SIDEPODS;
    public KartParts.ExhaustType exhaust = KartParts.ExhaustType.SPORT_PIPE;
    public KartParts.EngineType engine = KartParts.EngineType.TWO_STROKE_125CC_ROTAX;
    public boolean headlightsOn = false;
    public boolean underglowOn = false;
}
