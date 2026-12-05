package com.miniracer.registry;

import com.miniracer.MiniRacerMod;
import com.miniracer.config.VehicleConfig;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ModDataComponents {
    private ModDataComponents() {}

    public static final DataComponentType<VehicleConfig> VEHICLE_CONFIG = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE,
            MiniRacerMod.id("vehicle_config"),
            DataComponentType.<VehicleConfig>builder()
                    .persistent(VehicleConfig.CODEC)
                    .networkSynchronized(VehicleConfig.STREAM_CODEC)
                    .build()
    );

    public static void init() {}
}
