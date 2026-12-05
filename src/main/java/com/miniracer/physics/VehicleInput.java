package com.miniracer.physics;

/**
 * Snapshot of rider control inputs for a simulation tick.
 */
public record VehicleInput(
        float throttle,      // 0..1
        float brake,         // 0..1
        float steer,         // -1 (right) .. +1 (left)
        boolean driftOrWheelie, // Space key: Kart drift clutch / Pitbike wheelie clutch kick
        int gearShiftDelta,  // -1 down, 0 none, +1 up
        boolean hornOrStarter
) {
    public static final VehicleInput IDLE = new VehicleInput(0f, 0f, 0f, false, 0, false);

    public VehicleInput clamped() {
        return new VehicleInput(
                Math.clamp(throttle, 0f, 1f),
                Math.clamp(brake, 0f, 1f),
                Math.clamp(steer, -1f, 1f),
                driftOrWheelie,
                Math.clamp(gearShiftDelta, -1, 1),
                hornOrStarter
        );
    }
}
