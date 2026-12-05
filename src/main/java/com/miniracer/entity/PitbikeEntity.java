package com.miniracer.entity;

import com.miniracer.config.VehicleType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Pitbike vehicle entity with higher ground clearance, jump capability, dynamic lean & wheelie.
 */
public class PitbikeEntity extends AbstractRacingVehicleEntity {
    public PitbikeEntity(EntityType<? extends PitbikeEntity> type, Level level) {
        super(type, level, VehicleType.PITBIKE);
    }

    @Override
    protected VehicleType defaultVehicleType() {
        return VehicleType.PITBIKE;
    }

    @Override
    public float maxUpStep() {
        return 1.05f;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dims, float scale) {
        double leanRad = Math.toRadians(getLeanAngleDeg());
        double leanX = Math.sin(leanRad) * 0.34;
        float wheelieLift = (float) Math.sin(Math.toRadians(getWheelieAngleDeg())) * 0.24f;
        float suspDrop = (getFrontSuspensionComp() + getRearSuspensionComp()) * 0.08f;
        return new Vec3(leanX, 0.62 - suspDrop + wheelieLift - Math.abs(leanX) * 0.14, -0.08);
    }
}
