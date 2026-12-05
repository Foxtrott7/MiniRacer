package com.miniracer.client.render;

import com.miniracer.config.PitbikeParts;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class PitbikeRenderState extends EntityRenderState {
    public float yRot;
    public float leanAngleDeg;
    public float wheeliePitchDeg;
    public float steeringAngle;
    public float wheelSpinDeg;
    public float frontSuspComp;
    public float rearSuspComp;
    public int primaryColor = 0xFF6D00;
    public int secondaryColor = 0x1A1D24;
    public int rimColor = 0xC8CED6;
    public PitbikeParts.BodyworkType bodywork = PitbikeParts.BodyworkType.SUPERMOTO_KIT;
    public PitbikeParts.SuspensionType suspension = PitbikeParts.SuspensionType.USD_NITRO_SHOCK;
    public PitbikeParts.TireType tires = PitbikeParts.TireType.SUPERMOTO_SLICK;
    public PitbikeParts.ExhaustType exhaust = PitbikeParts.ExhaustType.BIG_BORE_SHORTY;
    public boolean headlightsOn = false;
}
