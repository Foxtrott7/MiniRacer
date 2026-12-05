package com.miniracer.registry;

import com.miniracer.MiniRacerMod;
import com.miniracer.block.KerbBlock;
import com.miniracer.block.SectorCheckpointBlock;
import com.miniracer.block.StartLightGantryBlock;
import com.miniracer.block.TireBarrierBlock;
import com.miniracer.block.VehicleWorkbenchBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class ModBlocks {
    private ModBlocks() {}

    public static final List<Block> ALL_BLOCKS = new ArrayList<>();

    public static final Block VEHICLE_WORKBENCH = register("vehicle_workbench",
            p -> new VehicleWorkbenchBlock(p.strength(2.5f).sound(SoundType.METAL).noOcclusion()));

    public static final Block RACING_ASPHALT = register("racing_asphalt",
            p -> new Block(p.strength(2.0f, 6.0f).sound(SoundType.STONE)));

    public static final Block INDOOR_EPOXY_FLOOR = register("indoor_epoxy_floor",
            p -> new Block(p.strength(2.0f, 6.0f).sound(SoundType.GLASS)));

    public static final Block KERB_RED_WHITE = register("kerb_red_white",
            p -> new KerbBlock(p.strength(2.0f, 6.0f).sound(SoundType.STONE)));

    public static final Block KERB_BLUE_WHITE = register("kerb_blue_white",
            p -> new KerbBlock(p.strength(2.0f, 6.0f).sound(SoundType.STONE)));

    public static final Block TIRE_BARRIER = register("tire_barrier",
            p -> new TireBarrierBlock(p.strength(1.2f, 4.0f).sound(SoundType.WOOL).noOcclusion()));

    public static final Block START_FINISH_LINE = register("start_finish_line",
            p -> new Block(p.strength(2.0f, 6.0f).sound(SoundType.STONE)));

    public static final Block SECTOR_CHECKPOINT = register("sector_checkpoint",
            p -> new SectorCheckpointBlock(p.strength(2.0f, 6.0f).sound(SoundType.STONE)));

    public static final Block START_LIGHT_GANTRY = register("start_light_gantry",
            p -> new StartLightGantryBlock(p.strength(2.5f).sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(StartLightGantryBlock.STAGE) > 0 ? 12 : 0)));

    public static final Block PIT_LANE_FLOOR = register("pit_lane_floor",
            p -> new Block(p.strength(2.0f, 6.0f).sound(SoundType.STONE)));

    public static final Block DIRT_TRACK_SURFACE = register("dirt_track_surface",
            p -> new Block(p.strength(0.8f, 2.0f).sound(SoundType.GRAVEL)));

    private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory) {
        Identifier id = MiniRacerMod.id(name);
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
        Block block = factory.apply(BlockBehaviour.Properties.of().setId(key));
        Registry.register(BuiltInRegistries.BLOCK, id, block);
        ALL_BLOCKS.add(block);
        return block;
    }

    public static void init() {}
}
