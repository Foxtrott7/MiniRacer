package com.miniracer.config;

/**
 * Derived physics and UI statistics computed deterministically from a VehicleConfig.
 */
public record VehicleStats(
        float massKg,
        float peakPowerHp,
        float peakTorqueNm,
        float idleRpm,
        float redlineRpm,
        float powerbandStartRpm,
        boolean isTwoStroke,
        int gearCount,
        float topSpeedBlocksPerTick, // 1 block/tick = 20 m/s = 72 km/h (scale tuned for Minecraft track scale)
        float topSpeedKmh,
        float accelForce,
        float baseGrip,
        float offroadGrip,
        float wetGrip,
        float brakingForce,
        float aeroDownforce,
        float steeringRate,
        float suspensionTravel,
        float suspensionStiffnessFactor,
        float exhaustVolumeMult,
        float driftFactor,
        float wheelieTendency,
        int speedRating,
        int accelRating,
        int gripRating,
        int brakingRating,
        int handlingRating,
        int offroadRating
) {
    // 1 block = 1 meter at 20 TPS -> 1 b/t = 72 km/h. We use a 1.85x motorsport sensation scale for km/h display
    // so Minecraft tracks feel authentic (270cc kart ~85 km/h, KZ shifter ~135 km/h, 190cc pitbike ~118 km/h).
    public static final float BLOCKS_PER_TICK_TO_KMH = 72.0f * 1.42f;

    public static VehicleStats compute(VehicleConfig cfg) {
        VehicleTuning t = cfg.tuning();
        float sprocketFactor = (t.sprocketRatio() - 50.0f) / 50.0f; // -1..+1
        float psiGripDelta = 1.0f - Math.abs(t.tirePressurePsi() - 15.0f) * 0.012f;
        float stiffNorm = t.suspensionStiffness() / 100.0f;
        float driftNorm = t.diffDriftBalance() / 100.0f;
        float steerNorm = t.steeringSensitivity() / 100.0f;

        if (cfg.type() == VehicleType.KART) {
            var ch = cfg.kartChassis();
            var en = cfg.kartEngine();
            var ti = cfg.kartTires();
            var br = cfg.kartBrakes();
            var ex = cfg.kartExhaust();
            var bo = cfg.kartBodywork();
            var dr = cfg.kartDrivetrain();

            float mass = ch.massKg + en.massKg + br.massKg + ex.massKg + bo.massKg + 8.5f;
            float hp = en.peakHp * ex.powerMult;
            float torque = en.peakTorqueNm * (0.95f + 0.08f * ex.powerMult);
            int gears = dr.gearCount;
            if (en == KartParts.EngineType.TWO_STROKE_125CC_KZ_SHIFTER && gears < 6) {
                gears = 6; // KZ shifter always has 6-speed gearbox
            }

            float topSpeedBt = en.baseTopSpeedFactor * dr.topSpeedMult * bo.aeroEfficiency
                    * (1.0f + 0.14f * sprocketFactor) * (0.97f + 0.04f * ex.powerMult);
            // Weight penalty/bonus on acceleration
            float weightFactor = 74.0f / Math.max(45.0f, mass);
            float accel = (hp / 22.0f) * dr.accelMult * weightFactor * (1.0f - 0.16f * sprocketFactor);

            float grip = ti.dryGripMult * ch.stabilityMult * psiGripDelta * (1.0f - 0.22f * driftNorm);
            float offroad = ti.offroadGripMult * 0.85f;
            float wet = ti.wetGripMult * ch.stabilityMult;
            float braking = br.brakingMult * (0.85f + 0.25f * ti.dryGripMult) * (75.0f / Math.max(50.0f, mass));
            float steering = (0.068f + 0.038f * steerNorm) * ch.responseMult;
            float drift = Math.clamp(ch.driftBonus + ti.driftSlipBias + driftNorm * 0.42f, 0.0f, 1.0f);

            float kmh = topSpeedBt * BLOCKS_PER_TICK_TO_KMH;
            return new VehicleStats(
                    mass, hp, torque, en.idleRpm, en.redlineRpm, en.powerbandStartRpm,
                    en.twoStroke, gears, topSpeedBt, kmh, accel,
                    grip, offroad, wet, braking, bo.downforce, steering,
                    0.04f, 0.7f + 0.6f * stiffNorm, ex.volumeMult, drift, 0.0f,
                    rating(kmh, 45f, 145f),
                    rating(accel, 0.35f, 2.35f),
                    rating(grip, 0.60f, 1.45f),
                    rating(braking, 0.65f, 1.75f),
                    rating(steering * ch.responseMult, 0.06f, 0.125f),
                    rating(offroad, 0.30f, 1.25f)
            );
        } else {
            var fr = cfg.pitbikeFrame();
            var en = cfg.pitbikeEngine();
            var ti = cfg.pitbikeTires();
            var su = cfg.pitbikeSuspension();
            var br = cfg.pitbikeBrakes();
            var ex = cfg.pitbikeExhaust();
            var bo = cfg.pitbikeBodywork();

            float mass = fr.massKg + en.massKg + su.massKg + br.massKg + ex.massKg + bo.massKg + 9.0f;
            float hp = en.peakHp * ex.powerMult;
            float torque = en.peakTorqueNm * (0.95f + 0.08f * ex.powerMult);
            float topSpeedBt = en.baseTopSpeedFactor * bo.aeroEfficiency
                    * (1.0f + 0.15f * sprocketFactor) * (0.96f + 0.05f * ex.powerMult);
            float weightFactor = 60.0f / Math.max(38.0f, mass);
            float accel = (hp / 18.5f) * weightFactor * (1.0f - 0.18f * sprocketFactor);

            float grip = ti.dryGripMult * fr.stabilityMult * psiGripDelta * (1.0f - 0.15f * driftNorm);
            float offroad = ti.offroadGripMult * (0.85f + 0.25f * su.dampingQuality) * (1.12f - 0.18f * stiffNorm);
            float wet = ti.wetGripMult * fr.stabilityMult;
            float braking = br.brakingMult * (0.88f + 0.22f * ti.dryGripMult) * (62.0f / Math.max(40.0f, mass));
            float steering = (0.060f + 0.036f * steerNorm) * fr.agilityMult;
            float drift = Math.clamp(0.10f + driftNorm * 0.35f + (ti.knobbyVisual ? 0.12f : 0.0f), 0.0f, 1.0f);
            float wheelie = (0.4f + (t.wheelieSensitivity() / 100.0f) * 0.9f) * (torque / 16.0f) * (1.0f - 0.22f * sprocketFactor);

            float kmh = topSpeedBt * BLOCKS_PER_TICK_TO_KMH;
            return new VehicleStats(
                    mass, hp, torque, en.idleRpm, en.redlineRpm, en.powerbandStartRpm,
                    en.twoStroke, en.gearCount, topSpeedBt, kmh, accel,
                    grip, offroad, wet, braking, bo.downforce, steering,
                    su.travelBlocks, 0.55f + 0.85f * stiffNorm, ex.volumeMult, drift, wheelie,
                    rating(kmh, 40f, 138f),
                    rating(accel, 0.35f, 2.15f),
                    rating(grip, 0.65f, 1.45f),
                    rating(braking, 0.70f, 1.75f),
                    rating(steering * fr.agilityMult, 0.055f, 0.115f),
                    rating(offroad, 0.45f, 1.55f)
            );
        }
    }

    private static int rating(float val, float min, float max) {
        return Math.clamp(Math.round(((val - min) / (max - min)) * 100.0f), 5, 100);
    }
}
