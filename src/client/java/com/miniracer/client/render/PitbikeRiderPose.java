package com.miniracer.client.render;

import com.miniracer.MiniRacerMod;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

public record PitbikeRiderPose(float leanDeg, float wheelieDeg) {
    public static final RenderStateDataKey<PitbikeRiderPose> KEY =
            RenderStateDataKey.create(() -> MiniRacerMod.MOD_ID + ":pitbike_rider_pose");
}
