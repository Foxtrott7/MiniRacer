package com.miniracer.registry;

import com.miniracer.MiniRacerMod;
import com.miniracer.config.KartParts;
import com.miniracer.config.PitbikeParts;
import com.miniracer.config.VehicleConfig;
import com.miniracer.config.VehicleType;
import com.miniracer.item.HandbookItem;
import com.miniracer.item.RacingWrenchItem;
import com.miniracer.item.TrackToolItem;
import com.miniracer.item.VehicleItem;
import com.miniracer.item.VehiclePartItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class ModItems {
    private ModItems() {}

    public static final List<Item> ALL_ITEMS = new ArrayList<>();
    private static final Item[][] KART_PART_TABLE = new Item[VehicleConfig.SLOT_COUNT][];
    private static final Item[][] PITBIKE_PART_TABLE = new Item[VehicleConfig.SLOT_COUNT][];

    // Vehicles
    public static final VehicleItem KART = register("kart",
            p -> new VehicleItem(VehicleType.KART, p.stacksTo(1)
                    .component(ModDataComponents.VEHICLE_CONFIG, VehicleConfig.defaultFor(VehicleType.KART))));
    public static final VehicleItem PITBIKE = register("pitbike",
            p -> new VehicleItem(VehicleType.PITBIKE, p.stacksTo(1)
                    .component(ModDataComponents.VEHICLE_CONFIG, VehicleConfig.defaultFor(VehicleType.PITBIKE))));

    // Tools
    public static final HandbookItem HANDBOOK = register("handbook",
            p -> new HandbookItem(p.stacksTo(1)));
    public static final RacingWrenchItem RACING_WRENCH = register("racing_wrench",
            p -> new RacingWrenchItem(p.stacksTo(1)));
    public static final TrackToolItem INDOOR_TRACK_TOOL = register("indoor_track_tool",
            p -> new TrackToolItem(true, p.stacksTo(1)));
    public static final TrackToolItem OUTDOOR_TRACK_TOOL = register("outdoor_track_tool",
            p -> new TrackToolItem(false, p.stacksTo(1)));

    // Block Items
    public static final BlockItem VEHICLE_WORKBENCH = registerBlockItem(ModBlocks.VEHICLE_WORKBENCH);
    public static final BlockItem RACING_ASPHALT = registerBlockItem(ModBlocks.RACING_ASPHALT);
    public static final BlockItem INDOOR_EPOXY_FLOOR = registerBlockItem(ModBlocks.INDOOR_EPOXY_FLOOR);
    public static final BlockItem KERB_RED_WHITE = registerBlockItem(ModBlocks.KERB_RED_WHITE);
    public static final BlockItem KERB_BLUE_WHITE = registerBlockItem(ModBlocks.KERB_BLUE_WHITE);
    public static final BlockItem TIRE_BARRIER = registerBlockItem(ModBlocks.TIRE_BARRIER);
    public static final BlockItem START_FINISH_LINE = registerBlockItem(ModBlocks.START_FINISH_LINE);
    public static final BlockItem SECTOR_CHECKPOINT = registerBlockItem(ModBlocks.SECTOR_CHECKPOINT);
    public static final BlockItem START_LIGHT_GANTRY = registerBlockItem(ModBlocks.START_LIGHT_GANTRY);
    public static final BlockItem PIT_LANE_FLOOR = registerBlockItem(ModBlocks.PIT_LANE_FLOOR);
    public static final BlockItem DIRT_TRACK_SURFACE = registerBlockItem(ModBlocks.DIRT_TRACK_SURFACE);

    static {
        // Kart Parts (25 items)
        KART_PART_TABLE[0] = registerPartGroup(VehicleType.KART, 0, "kart_chassis_",
                KartParts.ChassisType.values(), e -> e.id);
        KART_PART_TABLE[1] = registerPartGroup(VehicleType.KART, 1, "kart_engine_",
                KartParts.EngineType.values(), e -> e.id);
        KART_PART_TABLE[2] = registerPartGroup(VehicleType.KART, 2, "kart_tires_",
                KartParts.TireType.values(), e -> e.id);
        KART_PART_TABLE[3] = registerPartGroup(VehicleType.KART, 3, "kart_brakes_",
                KartParts.BrakeType.values(), e -> e.id);
        KART_PART_TABLE[4] = registerPartGroup(VehicleType.KART, 4, "kart_exhaust_",
                KartParts.ExhaustType.values(), e -> e.id);
        KART_PART_TABLE[5] = registerPartGroup(VehicleType.KART, 5, "kart_bodywork_",
                KartParts.BodyworkType.values(), e -> e.id);
        KART_PART_TABLE[6] = registerPartGroup(VehicleType.KART, 6, "kart_drivetrain_",
                KartParts.DrivetrainType.values(), e -> e.id);

        // Pitbike Parts (25 items)
        PITBIKE_PART_TABLE[0] = registerPartGroup(VehicleType.PITBIKE, 0, "pitbike_frame_",
                PitbikeParts.FrameType.values(), e -> e.id);
        PITBIKE_PART_TABLE[1] = registerPartGroup(VehicleType.PITBIKE, 1, "pitbike_engine_",
                PitbikeParts.EngineType.values(), e -> e.id);
        PITBIKE_PART_TABLE[2] = registerPartGroup(VehicleType.PITBIKE, 2, "pitbike_tires_",
                PitbikeParts.TireType.values(), e -> e.id);
        PITBIKE_PART_TABLE[3] = registerPartGroup(VehicleType.PITBIKE, 3, "pitbike_suspension_",
                PitbikeParts.SuspensionType.values(), e -> e.id);
        PITBIKE_PART_TABLE[4] = registerPartGroup(VehicleType.PITBIKE, 4, "pitbike_brakes_",
                PitbikeParts.BrakeType.values(), e -> e.id);
        PITBIKE_PART_TABLE[5] = registerPartGroup(VehicleType.PITBIKE, 5, "pitbike_exhaust_",
                PitbikeParts.ExhaustType.values(), e -> e.id);
        PITBIKE_PART_TABLE[6] = registerPartGroup(VehicleType.PITBIKE, 6, "pitbike_bodywork_",
                PitbikeParts.BodyworkType.values(), e -> e.id);
    }

    private static <E extends Enum<E>> Item[] registerPartGroup(
            VehicleType type, int slot, String prefix, E[] values, Function<E, String> idFn) {
        Item[] items = new Item[values.length];
        for (int i = 0; i < values.length; i++) {
            final int ord = i;
            items[i] = register(prefix + idFn.apply(values[i]),
                    p -> new VehiclePartItem(type, slot, ord, p.stacksTo(16)));
        }
        return items;
    }

    public static Item partItemFor(VehicleType type, int slot, int ordinal) {
        Item[][] table = type == VehicleType.KART ? KART_PART_TABLE : PITBIKE_PART_TABLE;
        Item[] row = table[Math.clamp(slot, 0, VehicleConfig.SLOT_COUNT - 1)];
        return row[Math.clamp(ordinal, 0, row.length - 1)];
    }

    private static BlockItem registerBlockItem(Block block) {
        Identifier id = block.builtInRegistryHolder().key().identifier();
        return register(id.getPath(), p -> new BlockItem(block, p.useBlockDescriptionPrefix()));
    }

    private static <T extends Item> T register(String name, Function<Item.Properties, T> factory) {
        Identifier id = MiniRacerMod.id(name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        T item = factory.apply(new Item.Properties().setId(key));
        Registry.register(BuiltInRegistries.ITEM, id, item);
        ALL_ITEMS.add(item);
        return item;
    }

    public static void init() {}
}
