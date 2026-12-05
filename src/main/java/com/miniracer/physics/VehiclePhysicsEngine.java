package com.miniracer.physics;

import com.miniracer.config.VehicleConfig;
import com.miniracer.config.VehicleStats;
import com.miniracer.config.VehicleType;

/**
 * Pure, deterministic motorsport physics engine for both Karts and Pitbikes.
 * Models:
 *  - Vehicle-frame longitudinal/lateral velocity decomposition & slip angle
 *  - 2-stroke powerband surge vs 4-stroke torque curve & rev-limiter bounce
 *  - Multi-gear sequential / automatic transmission with sprocket scaling
 *  - Tire temperature warming/cooling curve affecting peak cornering grip
 *  - Kart rear-axle drift kickout & kerb rumble
 *  - Pitbike dynamic cornering lean angle, clutch-kick/torque wheelie & front-brake nose dive
 *  - Spring-damper suspension compression on landings & rough surfaces
 */
public final class VehiclePhysicsEngine {
    private VehiclePhysicsEngine() {}

    public static void step(
            VehiclePhysicsState st,
            VehicleInput rawInput,
            VehicleConfig cfg,
            VehicleStats stats,
            SurfaceType surface,
            boolean onGround
    ) {
        VehicleInput in = rawInput.clamped();
        st.revLimiterPop = false;
        st.shiftEvent = false;
        st.hardLandingEvent = false;

        // Heading unit vector (Minecraft yaw: 0 = +Z South, 90 = -X West)
        double rad = Math.toRadians(st.yawDeg);
        double fwdX = -Math.sin(rad);
        double fwdZ = Math.cos(rad);
        double rightX = Math.cos(rad);
        double rightZ = Math.sin(rad);

        double vFwd = st.vx * fwdX + st.vz * fwdZ;
        double vLat = st.vx * rightX + st.vz * rightZ;
        double speedMag = Math.hypot(st.vx, st.vz);

        // Landing suspension shock detection
        if (onGround && !st.wasOnGround && st.lastVerticalSpeed < -0.22) {
            float impact = (float) Math.min(1.0, (-st.lastVerticalSpeed - 0.18) * 1.45 / Math.max(0.65f, stats.suspensionStiffnessFactor()));
            st.frontSuspensionComp = Math.min(1.0f, st.frontSuspensionComp + impact * 0.85f);
            st.rearSuspensionComp = Math.min(1.0f, st.rearSuspensionComp + impact * 0.95f);
            if (impact > 0.35f) {
                st.hardLandingEvent = true;
            }
        }
        st.wasOnGround = onGround;

        // Smooth steering input
        float steerResp = cfg.type() == VehicleType.KART ? 0.36f : 0.24f;
        st.steeringAngle += (in.steer() - st.steeringAngle) * steerResp;

        // Tire thermal model (peaks around 75..95 C)
        float heatInput = (float) (Math.abs(vLat) * 2.2 + in.brake() * 0.35 + (in.throttle() > 0.5f && speedMag > 0.15 ? 0.12 : 0.0));
        float cooling = 0.045f + (float) speedMag * 0.055f + (surface == SurfaceType.PIT_LANE && speedMag < 0.05 ? 0.35f : 0f);
        float targetTemp = surface.wet ? 45f : 30f + heatInput * 45f;
        st.tireTempC = Math.clamp(st.tireTempC + (targetTemp - st.tireTempC) * 0.03f - cooling * 0.05f + heatInput * 0.25f, 20f, 120f);
        float thermalGrip = 1.0f - Math.min(0.18f, Math.abs(st.tireTempC - 82f) * 0.0022f);

        // Combined grip on current surface
        float aeroGrip = 1.0f + (float) (speedMag * speedMag) * stats.aeroDownforce() * 0.55f;
        float combinedGrip = surface.baseFriction * surface.tireGripMultiplier(cfg) * thermalGrip * aeroGrip;

        // Gear management
        int maxGear = Math.max(1, stats.gearCount());
        st.gear = Math.clamp(st.gear, 1, maxGear);
        if (st.shiftCooldownTicks > 0) {
            st.shiftCooldownTicks--;
        }

        if (in.gearShiftDelta() != 0 && st.shiftCooldownTicks == 0) {
            int nextGear = Math.clamp(st.gear + in.gearShiftDelta(), 1, maxGear);
            if (nextGear != st.gear) {
                st.gear = nextGear;
                st.shiftCooldownTicks = 6;
                st.shiftEvent = true;
            }
        } else if (cfg.tuning().autoShift() && maxGear > 1 && st.shiftCooldownTicks == 0) {
            float upshiftRpm = stats.redlineRpm() * 0.90f;
            float downshiftRpm = stats.idleRpm() + (stats.redlineRpm() - stats.idleRpm()) * 0.34f;
            if (st.rpm > upshiftRpm && st.gear < maxGear && in.throttle() > 0.2f && vFwd > 0.08) {
                st.gear++;
                st.shiftCooldownTicks = 7;
                st.shiftEvent = true;
            } else if (st.rpm < downshiftRpm && st.gear > 1) {
                st.gear--;
                st.shiftCooldownTicks = 6;
                st.shiftEvent = true;
            }
        }

        // Gear top speed ratio (logarithmic spread across gears)
        float gearFraction = maxGear == 1 ? 1.0f : (0.30f + 0.70f * ((float) st.gear / maxGear));
        float gearTopSpeed = stats.topSpeedBlocksPerTick() * gearFraction;
        float speedRatioInGear = (float) Math.max(0.0, vFwd / Math.max(0.08, gearTopSpeed));

        // Target wheel-coupled RPM + clutch slip when launching or drifting
        float clutchSlip = in.driftOrWheelie() ? 0.35f : (speedMag < 0.14 ? 0.22f : 0.04f);
        float coupledRpm = stats.idleRpm() + Math.min(1.08f, speedRatioInGear) * (stats.redlineRpm() - stats.idleRpm());
        float freeRevRpm = stats.idleRpm() + in.throttle() * (stats.redlineRpm() - stats.idleRpm());
        float targetRpm = onGround
                ? coupledRpm * (1.0f - clutchSlip) + freeRevRpm * clutchSlip
                : stats.idleRpm() + in.throttle() * (stats.redlineRpm() - stats.idleRpm()) * 0.98f;

        if (in.throttle() > 0.05f && st.shiftCooldownTicks > 4) {
            targetRpm *= 0.86f; // brief ignition cut feel during upshift
        }

        float rpmRiseRate = stats.isTwoStroke() ? 0.28f : 0.21f;
        float rpmFallRate = 0.12f;
        st.rpm += (targetRpm - st.rpm) * (targetRpm > st.rpm ? rpmRiseRate : rpmFallRate);

        // Rev limiter bounce & exhaust pop
        if (st.rpm >= stats.redlineRpm() * 0.992f) {
            st.rpm = stats.redlineRpm() * 0.945f;
            if (in.throttle() > 0.75f) {
                st.revLimiterPop = true;
            }
        }
        st.rpm = Math.clamp(st.rpm, stats.idleRpm(), stats.redlineRpm());

        // Torque curve: 2-stroke surges sharply above powerbandStartRpm; 4-stroke pulls linearly from low RPM
        float normRpm = (st.rpm - stats.idleRpm()) / Math.max(1f, stats.redlineRpm() - stats.idleRpm());
        float torqueMult;
        if (stats.isTwoStroke()) {
            float bandNorm = (st.rpm - stats.powerbandStartRpm()) / Math.max(1f, stats.redlineRpm() - stats.powerbandStartRpm());
            torqueMult = bandNorm < 0f
                    ? 0.42f + 0.28f * Math.max(0f, normRpm * 1.4f)
                    : 0.74f + 0.54f * (float) Math.sin(Math.min(1.0, bandNorm) * Math.PI * 0.72);
        } else {
            torqueMult = 0.68f + 0.44f * (float) Math.sin(normRpm * Math.PI * 0.78);
        }

        if (onGround) {
            // Longitudinal drive & braking
            float gearTorqueBoost = maxGear == 1 ? 1.0f : (1.38f - 0.45f * ((float) (st.gear - 1) / Math.max(1, maxGear - 1)));
            float tractionLimit = Math.min(1.25f, combinedGrip * (surface.offroad ? 0.92f : 1.08f));
            float driveAccel = in.throttle() * stats.accelForce() * 0.044f * torqueMult * gearTorqueBoost * tractionLimit;

            // Realistic wheelie speed trade-off: riding on one wheel loses drive efficiency & increases aero drag
            if (cfg.type() == VehicleType.PITBIKE && st.wheeliePitchDeg > 7.0f) {
                float wheelieNorm = Math.clamp((st.wheeliePitchDeg - 7.0f) / 36.0f, 0f, 1f);
                driveAccel *= (1.0f - 0.44f * wheelieNorm);
                if (st.wheeliePitchDeg > 42.5f) {
                    // Tail-scrape warning: scrubs speed sharply so you must balance the wheelie!
                    driveAccel *= 0.20f;
                    vFwd *= 0.92;
                }
            }

            double effectiveGearTop = (cfg.type() == VehicleType.PITBIKE && st.wheeliePitchDeg > 8.0f)
                    ? gearTopSpeed * (1.0 - 0.14 * Math.min(1.0, (st.wheeliePitchDeg - 8.0) / 28.0))
                    : gearTopSpeed;
            if (vFwd >= effectiveGearTop && in.throttle() > 0f) {
                driveAccel *= Math.max(0f, 1.0f - (float) ((vFwd - effectiveGearTop) * 6.5));
            }
            if (st.shiftCooldownTicks > 4) {
                driveAccel *= 0.25f;
            }

            // Braking / Reverse at low speed
            float brakeDecel = 0.0f;
            if (in.brake() > 0.01f) {
                if (vFwd > 0.025) {
                    brakeDecel = in.brake() * stats.brakingForce() * 0.046f * Math.min(1.2f, combinedGrip);
                } else if (cfg.type() == VehicleType.KART || vFwd > -0.10) {
                    // Karts reverse slowly (electric/push-back feel), pitbikes walk backward slowly
                    float revMax = cfg.type() == VehicleType.KART ? -0.18f : -0.07f;
                    if (vFwd > revMax) {
                        driveAccel -= in.brake() * (cfg.type() == VehicleType.KART ? 0.016f : 0.008f);
                    }
                }
            }

            // Rolling & aerodynamic drag (extra wheelie drag when front end is up in the wind)
            double wheelieDrag = (cfg.type() == VehicleType.PITBIKE && st.wheeliePitchDeg > 7.0f)
                    ? 0.014 * (st.wheeliePitchDeg / 35.0) : 0.0;
            double drag = surface.rollingDrag + wheelieDrag + (vFwd * vFwd) * (0.012 / Math.max(0.75, cfg.type() == VehicleType.KART ? cfg.kartBodywork().aeroEfficiency : cfg.pitbikeBodywork().aeroEfficiency));
            double newVFwd = vFwd + driveAccel - Math.signum(vFwd) * Math.min(Math.abs(vFwd), brakeDecel + drag);
            if (in.throttle() < 0.02f && in.brake() < 0.02f && Math.abs(newVFwd) < 0.01) {
                newVFwd = 0.0;
            }
            // Engine braking when coasting at speed
            if (in.throttle() < 0.05f && newVFwd > 0.05) {
                newVFwd -= 0.0035 * (1.0 + 0.15 * st.gear);
            }

            // Steering & Drift / Cornering physics
            boolean wantDrift = in.driftOrWheelie() && cfg.type() == VehicleType.KART && speedMag > 0.18;
            float driftMultiplier = wantDrift ? (1.0f + stats.driftFactor() * 1.45f) : (1.0f + stats.driftFactor() * 0.35f);
            double speedTurnFactor = Math.min(1.0, speedMag / 0.18) * (1.0 - Math.min(0.32, speedMag / Math.max(0.4, stats.topSpeedBlocksPerTick()) * 0.28));
            float dirSign = newVFwd >= -0.02 ? 1.0f : -1.0f;

            float targetYawRate = st.steeringAngle * stats.steeringRate() * 58.0f * (float) speedTurnFactor * dirSign;
            if (wantDrift) {
                targetYawRate *= 1.24f;
            }
            float yawResponse = cfg.type() == VehicleType.KART ? 0.42f : 0.30f;
            st.yawRateDeg += (targetYawRate - st.yawRateDeg) * yawResponse;
            st.yawDeg = wrapDeg(st.yawDeg + st.yawRateDeg);

            // Compute world velocity after longitudinal drive/brake, then project onto rotated heading frame
            double preTurnWorldVx = fwdX * newVFwd + rightX * vLat;
            double preTurnWorldVz = fwdZ * newVFwd + rightZ * vLat;

            double newRad = Math.toRadians(st.yawDeg);
            double nFwdX = -Math.sin(newRad);
            double nFwdZ = Math.cos(newRad);
            double nRightX = Math.cos(newRad);
            double nRightZ = Math.sin(newRad);

            double fwdInNew = preTurnWorldVx * nFwdX + preTurnWorldVz * nFwdZ;
            double latInNew = preTurnWorldVx * nRightX + preTurnWorldVz * nRightZ;

            // Lateral tire grip absorbs sideways velocity (reduced sharply during drift clutch-kick)
            float lateralGrip = combinedGrip * (wantDrift ? 0.11f : (0.50f - stats.driftFactor() * 0.22f));
            lateralGrip = Math.clamp(lateralGrip, 0.05f, 0.72f);
            double newVLat = latInNew * (1.0 - lateralGrip);
            if (wantDrift) {
                newVLat -= st.steeringAngle * speedMag * 0.032 * driftMultiplier;
            }

            st.lateralSlipRatio = (float) Math.clamp(Math.abs(newVLat) / Math.max(0.12, speedMag), 0.0, 1.5);
            st.drifting = (st.lateralSlipRatio > 0.22f || wantDrift) && speedMag > 0.18;

            st.vx = nFwdX * fwdInNew + nRightX * newVLat;
            st.vz = nFwdZ * fwdInNew + nRightZ * newVLat;
            st.forwardSpeed = (float) fwdInNew;

            // Suspension roughness & brake dive
            float bumpNoise = surface.roughness * (float) Math.min(1.0, speedMag * 1.4) * (0.5f + 0.5f * (float) Math.sin(st.wheelSpinAngleDeg * 0.35));
            float diveTarget = in.brake() * (cfg.tuning().brakeBias() / 100.0f) * 0.42f;
            float squatTarget = in.throttle() * 0.28f;
            st.frontSuspensionComp = Math.clamp(st.frontSuspensionComp * 0.78f + (diveTarget + bumpNoise) * 0.28f, 0f, 1f);
            st.rearSuspensionComp = Math.clamp(st.rearSuspensionComp * 0.78f + (squatTarget + bumpNoise) * 0.28f, 0f, 1f);

            // Pitbike Lean & Controllable Wheelie simulation
            if (cfg.type() == VehicleType.PITBIKE) {
                float targetLean = Math.clamp(-st.yawRateDeg * 4.2f - st.steeringAngle * (float) Math.min(1.0, speedMag * 2.2) * 18f, -38f, 38f);
                st.leanAngleDeg += (targetLean - st.leanAngleDeg) * 0.26f;

                boolean clutchKick = in.driftOrWheelie() && in.throttle() > 0.35f && speedMag > 0.05 && st.gear <= 4;
                boolean sustainThrottle = st.wheeliePitchDeg > 10.0f && in.throttle() > 0.30f;
                // Only lift naturally without Space if in 1st gear with very aggressive wheelie tuning (>78%)
                float lowGearPowerWheelie = (st.gear == 1 && in.throttle() > 0.90f && cfg.tuning().wheelieSensitivity() >= 78
                        && speedMag > 0.10 && speedMag < 0.30) ? 0.65f : 0.0f;

                if (in.brake() > 0.1f) {
                    // Tapping rear brake smoothly drops the front wheel immediately
                    st.wheelieAngVel -= (1.5f + in.brake() * 6.0f);
                } else if (clutchKick) {
                    // Active Space+Gas wheelie lift: smooth target control toward balance point (~30 deg)
                    float balanceTarget = 31.0f + (stats.wheelieTendency() * 6.0f);
                    float liftForce = (balanceTarget - st.wheeliePitchDeg) * 0.13f * Math.max(0.7f, stats.wheelieTendency());
                    st.wheelieAngVel += liftForce;
                } else if (sustainThrottle) {
                    // Feathering throttle holds/balances the wheelie near 24..34 deg; letting off drops gently
                    float holdForce = (in.throttle() - 0.58f) * 3.8f * stats.wheelieTendency();
                    st.wheelieAngVel += holdForce - 0.35f;
                } else if (lowGearPowerWheelie > 0f) {
                    st.wheelieAngVel += lowGearPowerWheelie * stats.wheelieTendency();
                } else {
                    // Gravity restores front wheel gently
                    st.wheelieAngVel -= (st.wheeliePitchDeg * 0.15f + 0.95f);
                }
                st.wheelieAngVel *= 0.80f;
                st.wheeliePitchDeg = Math.clamp(st.wheeliePitchDeg + st.wheelieAngVel, 0f, 46f);
                st.wheelieActive = st.wheeliePitchDeg > 7.5f;
            } else {
                st.leanAngleDeg = 0f;
                st.wheeliePitchDeg = 0f;
                st.wheelieActive = false;
            }
        } else {
            // Airborne: conserve horizontal momentum, gentle drag, stabilize lean/wheelie
            st.vx *= 0.992;
            st.vz *= 0.992;
            st.forwardSpeed = (float) (st.vx * fwdX + st.vz * fwdZ);
            st.drifting = false;
            st.lateralSlipRatio = 0f;
            st.frontSuspensionComp *= 0.85f;
            st.rearSuspensionComp *= 0.85f;
            if (cfg.type() == VehicleType.PITBIKE) {
                st.leanAngleDeg *= 0.92f;
                // Slight air-pitch control with throttle/brake!
                st.wheeliePitchDeg = Math.clamp(st.wheeliePitchDeg + (in.throttle() - in.brake()) * 1.4f, -15f, 35f);
            }
        }

        // Spin wheels visually proportional to forward speed
        st.wheelSpinAngleDeg = wrapDeg(st.wheelSpinAngleDeg + st.forwardSpeed * 115.0f);
    }

    public static float wrapDeg(float deg) {
        float r = deg % 360.0f;
        if (r >= 180.0f) r -= 360.0f;
        if (r < -180.0f) r += 360.0f;
        return r;
    }
}
