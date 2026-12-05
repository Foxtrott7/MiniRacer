package com.miniracer.registry;

import com.miniracer.MiniRacerMod;
import com.miniracer.block.VehicleWorkbenchBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
    private ModBlockEntities() {}

    public static final BlockEntityType<VehicleWorkbenchBlockEntity> VEHICLE_WORKBENCH = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            MiniRacerMod.id("vehicle_workbench"),
            FabricBlockEntityTypeBuilder.create(VehicleWorkbenchBlockEntity::new, ModBlocks.VEHICLE_WORKBENCH).build()
    );

    public static void init() {}
}
