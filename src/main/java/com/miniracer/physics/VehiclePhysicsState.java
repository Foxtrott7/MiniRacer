package com.miniracer.physics;

/**
 * Mutable per-entity physics state updated deterministically each tick.
 */
public class VehiclePhysicsState {
    public double vx = 0.0;
    public double vy = 0.0;
    public double vz = 0.0;
    public float yawDeg = 0.0f;
    public float yawRateDeg = 0.0f;

    public float rpm = 1600.0f;
    public int gear = 1; // 1..gearCount (0 = Neutral only when stopped if needed)
    public int shiftCooldownTicks = 0;

    public float steeringAngle = 0.0f; // visual/physical front angle (-1..+1)
    public float leanAngleDeg = 0.0f;  // pitbike roll angle (-38..+38)
    public float wheeliePitchDeg = 0.0f; // pitbike front-up angle (0..48)
    public float wheelieAngVel = 0.0f;

    public float frontSuspensionComp = 0.0f; // 0..1
    public float rearSuspensionComp = 0.0f;  // 0..1
    public float tireTempC = 32.0f;          // 20..120
    public float lateralSlipRatio = 0.0f;    // 0..1+
    public float forwardSpeed = 0.0f;        // signed blocks/tick along heading
    public float wheelSpinAngleDeg = 0.0f;

    public boolean drifting = false;
    public boolean wheelieActive = false;
    public boolean revLimiterPop = false;
    public boolean shiftEvent = false;
    public boolean hardLandingEvent = false;
    public float lastVerticalSpeed = 0.0f;
    public boolean wasOnGround = true;

    public void reset(float initialIdleRpm, float yaw) {
        vx = vy = vz = 0.0;
        yawDeg = yaw;
        yawRateDeg = 0.0f;
        rpm = initialIdleRpm;
        gear = 1;
        shiftCooldownTicks = 0;
        steeringAngle = 0.0f;
        leanAngleDeg = 0.0f;
        wheeliePitchDeg = 0.0f;
        wheelieAngVel = 0.0f;
        frontSuspensionComp = 0.0f;
        rearSuspensionComp = 0.0f;
        tireTempC = 35.0f;
        lateralSlipRatio = 0.0f;
        forwardSpeed = 0.0f;
        drifting = false;
        wheelieActive = false;
        revLimiterPop = false;
        shiftEvent = false;
        hardLandingEvent = false;
    }
}
