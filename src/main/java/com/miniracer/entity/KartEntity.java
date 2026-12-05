package com.miniracer.entity;

import com.miniracer.config.VehicleType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Go-Kart vehicle entity with low center of gravity, wide footprint, and smooth ramp traversal.
 */
public class KartEntity extends AbstractRacingVehicleEntity {
    public KartEntity(EntityType<? extends KartEntity> type, Level level) {
        super(type, level, VehicleType.KART);
    }

    @Override
    protected VehicleType defaultVehicleType() {
        return VehicleType.KART;
    }

    @Override
    public float maxUpStep() {
        return 0.65f;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dims, float scale) {
        return new Vec3(0.0, 0.16, -0.06);
    }
}
