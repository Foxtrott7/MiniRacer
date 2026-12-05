package com.miniracer.track;

import com.miniracer.block.KerbBlock;
import com.miniracer.block.SectorCheckpointBlock;
import com.miniracer.block.StartLightGantryBlock;
import com.miniracer.block.VehicleWorkbenchBlock;
import com.miniracer.config.VehiclePresets;
import com.miniracer.entity.KartEntity;
import com.miniracer.entity.PitbikeEntity;
import com.miniracer.registry.ModBlocks;
import com.miniracer.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the complete MiniRacer Indoor Arena (114 x 86 x 17 blocks):
 *  - Enclosed architectural hall with truss roof, skylights, LED lighting & spectator gallery
 *  - 8-9 block wide glossy epoxy circuit with smooth 0.5-block slab overpass bridge & underpass
 *  - 4 pit garage bays with Vehicle Workbenches, pit lane, timing tower, 6-slot grid & start gantry
 *  - Auto-spawns 2 Karts and 2 Pitbikes ready to race
 */
public final class IndoorTrackBuilder {
    private IndoorTrackBuilder() {}

    public static final int WIDTH = 114;
    public static final int DEPTH = 86;
    public static final int HALL_HEIGHT = 16;

    public static List<TrackGeometry.ControlPoint> controlPoints() {
        return List.of(
                new TrackGeometry.ControlPoint(32, 0.0, 14, 4.2, false), // 0: Start straight west
                new TrackGeometry.ControlPoint(56, 0.0, 14, 4.2, false), // 1: Start/Finish gantry
                new TrackGeometry.ControlPoint(84, 0.0, 15, 4.2, true),  // 2: End of straight
                new TrackGeometry.ControlPoint(101, 0.0, 27, 4.2, true), // 3: Turn 1
                new TrackGeometry.ControlPoint(100, 0.0, 52, 4.2, true), // 4: East sweeper
                new TrackGeometry.ControlPoint(85, 0.0, 70, 4.2, true),  // 5: NE hairpin
                new TrackGeometry.ControlPoint(60, 0.0, 73, 4.2, true),  // 6: North straight
                new TrackGeometry.ControlPoint(34, 0.0, 73, 4.2, true),  // 7: NW corner
                new TrackGeometry.ControlPoint(16, 0.0, 61, 4.0, true),  // 8: West chicane entry
                new TrackGeometry.ControlPoint(18, 0.0, 44, 4.0, true),  // 9: Chicane exit
                new TrackGeometry.ControlPoint(38, 0.0, 44, 3.8, false), // 10: Underpass west
                new TrackGeometry.ControlPoint(56, 0.0, 44, 3.8, false), // 11: Underpass center (under bridge)
                new TrackGeometry.ControlPoint(75, 0.0, 44, 3.8, true),  // 12: Underpass east exit
                new TrackGeometry.ControlPoint(82, 0.5, 56, 3.8, true),  // 13: Climb start
                new TrackGeometry.ControlPoint(71, 2.0, 59, 3.8, false), // 14: Climb mid
                new TrackGeometry.ControlPoint(56, 4.0, 54, 3.8, false), // 15: Bridge north
                new TrackGeometry.ControlPoint(56, 4.0, 44, 3.8, false), // 16: Bridge center (over underpass!)
                new TrackGeometry.ControlPoint(56, 4.0, 34, 3.8, false), // 17: Bridge south
                new TrackGeometry.ControlPoint(44, 2.0, 27, 3.8, false), // 18: Descent mid
                new TrackGeometry.ControlPoint(24, 0.5, 27, 4.0, true),  // 19: Descent bottom
                new TrackGeometry.ControlPoint(15, 0.0, 20, 4.0, true)   // 20: Final hairpin onto straight
        );
    }

    public static void build(ServerLevel level, BlockPos origin, ServerPlayer notifyPlayer) {
        List<TrackGeometry.ControlPoint> pts = controlPoints();
        List<TrackGeometry.SplineSample> samples = TrackGeometry.sampleClosedSpline(pts, 28);

        // Split lower road vs bridge road (bridge is around control points 14..18)
        int bridgeStartSample = 14 * 28;
        int bridgeEndSample = 19 * 28;
        Map<Long, TrackGeometry.TrackCell> lowerRoad = TrackGeometry.rasterizeRoad(samples, 0, bridgeStartSample, true);
        Map<Long, TrackGeometry.TrackCell> tailRoad = TrackGeometry.rasterizeRoad(samples, bridgeEndSample, samples.size(), true);
        lowerRoad.putAll(tailRoad);
        Map<Long, TrackGeometry.TrackCell> bridgeRoad = TrackGeometry.rasterizeRoad(samples, bridgeStartSample, bridgeEndSample, false);

        Map<Long, BatchedBlockPlacer.Placement> placed = new HashMap<>();
        List<BatchedBlockPlacer.Placement> list = new ArrayList<>(WIDTH * DEPTH * 5);

        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState subFloor = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState hallFloor = Blocks.CONCRETE.lightGray().defaultBlockState();
        BlockState wallDark = Blocks.CONCRETE.gray().defaultBlockState();
        BlockState wallLight = Blocks.CONCRETE.white().defaultBlockState();
        BlockState stripeRed = Blocks.CONCRETE.red().defaultBlockState();
        BlockState stripeBlue = Blocks.CONCRETE.blue().defaultBlockState();
        BlockState roofDeck = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState trussIron = Blocks.IRON_BLOCK.defaultBlockState();
        BlockState skylight = Blocks.GLASS.defaultBlockState();
        BlockState lightBlock = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState glassPane = Blocks.STAINED_GLASS_PANE.lightBlue().defaultBlockState();

        BlockState epoxy = ModBlocks.INDOOR_EPOXY_FLOOR.defaultBlockState();
        BlockState pitFloor = ModBlocks.PIT_LANE_FLOOR.defaultBlockState();
        BlockState startFinish = ModBlocks.START_FINISH_LINE.defaultBlockState();
        BlockState tireBarrier = ModBlocks.TIRE_BARRIER.defaultBlockState();
        BlockState gantry = ModBlocks.START_LIGHT_GANTRY.defaultBlockState().setValue(StartLightGantryBlock.STAGE, 0);
        BlockState concreteSlab = Blocks.CONCRETE_SLAB.gray().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);

        // 1. Clear hall volume + lay floor & ceiling
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                boolean isOuterWall = (x == 0 || x == WIDTH - 1 || z == 0 || z == DEPTH - 1);
                // Foundation
                list.add(new BatchedBlockPlacer.Placement(origin.offset(x, -2, z), subFloor));
                list.add(new BatchedBlockPlacer.Placement(origin.offset(x, -1, z), subFloor));

                if (isOuterWall) {
                    for (int y = 0; y <= HALL_HEIGHT; y++) {
                        BlockState ws = wallLight;
                        if (y <= 1 || y >= HALL_HEIGHT - 1) ws = wallDark;
                        else if (y == 3) ws = stripeRed;
                        else if (y == 4) ws = stripeBlue;
                        else if (y >= 8 && y <= 11 && (x % 8 >= 2 && x % 8 <= 5 || z % 8 >= 2 && z % 8 <= 5)) ws = skylight;
                        list.add(new BatchedBlockPlacer.Placement(origin.offset(x, y, z), ws));
                    }
                } else {
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 0, z), hallFloor));
                    for (int y = 1; y < HALL_HEIGHT; y++) {
                        list.add(new BatchedBlockPlacer.Placement(origin.offset(x, y, z), air));
                    }
                    // Roof with steel trusses, skylights & LED floodlight rows
                    boolean isTruss = (x % 14 == 0);
                    boolean isSkylight = !isTruss && (x % 14 >= 5 && x % 14 <= 9) && (z % 16 >= 4 && z % 16 <= 11);
                    boolean isLight = !isTruss && ((x % 14 == 7) && (z % 12 == 6));
                    BlockState ceiling = isTruss ? trussIron : (isSkylight ? skylight : roofDeck);
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(x, HALL_HEIGHT, z), ceiling));
                    if (isTruss && z % 10 == 0) {
                        list.add(new BatchedBlockPlacer.Placement(origin.offset(x, HALL_HEIGHT - 1, z), trussIron));
                    }
                    if (isLight) {
                        list.add(new BatchedBlockPlacer.Placement(origin.offset(x, HALL_HEIGHT - 1, z), lightBlock));
                    }
                }
            }
        }

        // 2. Pit Lane parallel south of Start Straight (z=6..9, x=26..78) & 4 Garage Bays (z=1..5)
        for (int x = 26; x <= 78; x++) {
            for (int z = 6; z <= 9; z++) {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 0, z), pitFloor));
            }
        }
        // 4 Garage Bays along z=1..5
        int[] bayCenters = {32, 44, 56, 68};
        for (int b = 0; b < bayCenters.length; b++) {
            int cx = bayCenters[b];
            for (int dx = -5; dx <= 5; dx++) {
                for (int z = 1; z <= 5; z++) {
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(cx + dx, 0, z), subFloor));
                    if (dx == -5 || dx == 5) {
                        for (int y = 1; y <= 4; y++) {
                            list.add(new BatchedBlockPlacer.Placement(origin.offset(cx + dx, y, z), wallDark));
                        }
                    }
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(cx + dx, 5, z), roofDeck));
                }
            }
            list.add(new BatchedBlockPlacer.Placement(origin.offset(cx, 4, 3), lightBlock));
            list.add(new BatchedBlockPlacer.Placement(origin.offset(cx - 2, 1, 2),
                    ModBlocks.VEHICLE_WORKBENCH.defaultBlockState().setValue(VehicleWorkbenchBlock.FACING, Direction.SOUTH)));
        }

        // Upper Spectator Gallery above Pit Garages (z=1..6, y=5..9, x=25..77)
        for (int x = 25; x <= 77; x++) {
            for (int z = 1; z <= 6; z++) {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 5, z), wallLight));
                if (z == 6) {
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 6, z), glassPane));
                }
            }
            if (x % 3 == 0) {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 6, 3),
                        Blocks.CONCRETE_STAIRS.blue().defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH)));
            }
        }
        // Access stairs to gallery on west end
        for (int i = 0; i < 5; i++) {
            list.add(new BatchedBlockPlacer.Placement(origin.offset(20 + i, 1 + i, 3),
                    Blocks.CONCRETE_STAIRS.gray().defaultBlockState().setValue(StairBlock.FACING, Direction.EAST)));
        }

        // 3. Lower Circuit Rasterization
        for (TrackGeometry.TrackCell cell : lowerRoad.values()) {
            placeRoadCell(origin, list, cell, epoxy, concreteSlab, tireBarrier, lowerRoad, false);
        }

        // 4. Mezzanine Bridge & Ramps (elevated over underpass cleanly)
        for (TrackGeometry.TrackCell cell : bridgeRoad.values()) {
            placeRoadCell(origin, list, cell, epoxy, concreteSlab, tireBarrier, bridgeRoad, true);
        }

        // 5. Start/Finish Line, Grid, Gantry & Sectors
        for (int z = 10; z <= 18; z++) {
            list.add(new BatchedBlockPlacer.Placement(origin.offset(56, 0, z), startFinish));
            list.add(new BatchedBlockPlacer.Placement(origin.offset(57, 0, z), startFinish));
        }
        // Overhead 5-light Gantry at x=56
        List<BlockPos> gantryPositions = new ArrayList<>();
        for (int y = 1; y <= 5; y++) {
            list.add(new BatchedBlockPlacer.Placement(origin.offset(56, y, 9), trussIron));
            list.add(new BatchedBlockPlacer.Placement(origin.offset(56, y, 19), trussIron));
        }
        for (int z = 10; z <= 18; z++) {
            BlockPos gp = origin.offset(56, 5, z);
            if (z >= 12 && z <= 16) {
                list.add(new BatchedBlockPlacer.Placement(gp, gantry));
                gantryPositions.add(gp);
            } else {
                list.add(new BatchedBlockPlacer.Placement(gp, wallDark));
            }
        }

        // Sector checkpoints embedded in floor
        for (int x = 96; x <= 105; x++) {
            list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 0, 52),
                    ModBlocks.SECTOR_CHECKPOINT.defaultBlockState().setValue(SectorCheckpointBlock.SECTOR, 1)));
        }
        for (int z = 40; z <= 48; z++) {
            list.add(new BatchedBlockPlacer.Placement(origin.offset(38, 0, z),
                    ModBlocks.SECTOR_CHECKPOINT.defaultBlockState().setValue(SectorCheckpointBlock.SECTOR, 2)));
        }
        for (int x = 52; x <= 60; x++) {
            list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 4, 44),
                    ModBlocks.SECTOR_CHECKPOINT.defaultBlockState().setValue(SectorCheckpointBlock.SECTOR, 3)));
        }

        // Timing Tower overlooking Turn 1 / Straight
        for (int x = 62; x <= 67; x++) {
            for (int z = 20; z <= 24; z++) {
                for (int y = 0; y <= 8; y++) {
                    boolean edge = (x == 62 || x == 67 || z == 20 || z == 24);
                    BlockState bs = (y >= 4 && y <= 6 && edge) ? Blocks.GLASS.defaultBlockState()
                            : (y == 0 || y == 3 || y == 7 || y == 8 || edge ? wallDark : air);
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(x, y, z), bs));
                }
                list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 7, z), lightBlock));
            }
        }

        // Grid slots (facing East yaw = -90)
        List<BlockPos> gridPositions = List.of(
                origin.offset(52, 1, 12),
                origin.offset(50, 1, 16),
                origin.offset(47, 1, 12),
                origin.offset(45, 1, 16),
                origin.offset(42, 1, 12),
                origin.offset(40, 1, 16)
        );

        TrackManager.TrackDefinition def = new TrackManager.TrackDefinition(
                TrackManager.TrackKind.INDOOR.id,
                origin,
                origin.offset(48, 1, 14),
                -90.0f,
                new TrackManager.BoxData(origin.getX() - 4, origin.getY() - 4, origin.getZ() - 4,
                        origin.getX() + WIDTH + 4, origin.getY() + HALL_HEIGHT + 4, origin.getZ() + DEPTH + 4),
                TrackManager.BoxData.fromAABB(new AABB(origin.getX() + 55, origin.getY(), origin.getZ() + 10,
                        origin.getX() + 58, origin.getY() + 5, origin.getZ() + 19)),
                TrackManager.BoxData.fromAABB(new AABB(origin.getX() + 94, origin.getY(), origin.getZ() + 49,
                        origin.getX() + 106, origin.getY() + 5, origin.getZ() + 55)),
                TrackManager.BoxData.fromAABB(new AABB(origin.getX() + 34, origin.getY(), origin.getZ() + 39,
                        origin.getX() + 42, origin.getY() + 3.5, origin.getZ() + 49)),
                TrackManager.BoxData.fromAABB(new AABB(origin.getX() + 51, origin.getY() + 3, origin.getZ() + 41,
                        origin.getX() + 61, origin.getY() + 8, origin.getZ() + 47)),
                gantryPositions,
                gridPositions,
                -90.0f
        );

        if (notifyPlayer != null) {
            notifyPlayer.sendSystemMessage(Component.literal("§6[MiniRacer] §fStarte Bau der §bMiniRacer Indoor Arena §f(" + list.size() + " Bloecke)..."));
        }

        BatchedBlockPlacer.enqueue(level, list, notifyPlayer, "Indoor Arena", () -> {
            TrackManager.get(level).putTrack(def);
            spawnPitVehicles(level, origin, bayCenters);
            if (notifyPlayer != null) {
                notifyPlayer.sendSystemMessage(Component.literal("§a[MiniRacer] §fIndoor Arena komplett fertiggestellt! 2 Karts & 2 Pitbikes stehen in den Boxen bereit."));
            }
        });
    }

    private static void placeRoadCell(
            BlockPos origin,
            List<BatchedBlockPlacer.Placement> list,
            TrackGeometry.TrackCell cell,
            BlockState roadBlock,
            BlockState slabBlock,
            BlockState tireBarrier,
            Map<Long, TrackGeometry.TrackCell> allCells,
            boolean isBridge
    ) {
        int baseY = (int) Math.floor(cell.y);
        boolean half = (cell.y - baseY) >= 0.25;

        if (cell.isKerb) {
            BlockState kerb = ((cell.x + cell.z) & 1) == 0
                    ? ModBlocks.KERB_RED_WHITE.defaultBlockState().setValue(KerbBlock.FACING, Direction.NORTH)
                    : ModBlocks.KERB_BLUE_WHITE.defaultBlockState().setValue(KerbBlock.FACING, Direction.NORTH);
            list.add(new BatchedBlockPlacer.Placement(origin.offset(cell.x, baseY, cell.z), kerb));
        } else {
            if (half) {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(cell.x, baseY, cell.z), roadBlock));
                list.add(new BatchedBlockPlacer.Placement(origin.offset(cell.x, baseY + 1, cell.z), slabBlock));
            } else {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(cell.x, baseY, cell.z), roadBlock));
            }
        }

        // Supporting structure for ramps and bridge deck (keeping clear space below bridge at z=40..48!)
        if (baseY > 0) {
            boolean underpassClearance = isBridge && cell.z >= 39 && cell.z <= 49 && cell.x >= 50 && cell.x <= 62;
            if (underpassClearance) {
                // Bridge deck thickness only (pillars on outer edges)
                if (cell.distFromCenter >= cell.halfWidth - 0.8) {
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(cell.x, baseY - 1, cell.z), Blocks.IRON_BLOCK.defaultBlockState()));
                }
            } else {
                for (int sy = 0; sy < baseY; sy++) {
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(cell.x, sy, cell.z), Blocks.POLISHED_DEEPSLATE.defaultBlockState()));
                }
            }
        }

        // Guardrail / Tire barrier on outer perimeter of road cells
        if (cell.distFromCenter >= cell.halfWidth - 0.6 && cell.allowKerb) {
            int[][] dirs = {{1,0},{-1,0},{0,1},{0,-1}};
            for (int[] d : dirs) {
                int nx = cell.x + d[0];
                int nz = cell.z + d[1];
                if (!allCells.containsKey(TrackGeometry.key(nx, nz)) && nx > 1 && nx < WIDTH - 2 && nz > 10 && nz < DEPTH - 2) {
                    if (!isBridge && (Math.abs(nx - 56) > 6 || Math.abs(nz - 44) > 6)) {
                        list.add(new BatchedBlockPlacer.Placement(origin.offset(nx, baseY + 1, nz), tireBarrier));
                    }
                }
            }
        }
        if (isBridge && cell.distFromCenter >= cell.halfWidth - 0.6) {
            int[][] dirs = {{1,0},{-1,0},{0,1},{0,-1}};
            for (int[] d : dirs) {
                int nx = cell.x + d[0];
                int nz = cell.z + d[1];
                if (!allCells.containsKey(TrackGeometry.key(nx, nz))) {
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(nx, baseY + (half ? 2 : 1), nz), Blocks.IRON_BARS.defaultBlockState()));
                }
            }
        }
    }

    private static void spawnPitVehicles(ServerLevel level, BlockPos origin, int[] bayCenters) {
        KartEntity k1 = ModEntities.KART.create(level, EntitySpawnReason.COMMAND);
        if (k1 != null) {
            k1.snapTo(origin.getX() + bayCenters[0] + 0.5, origin.getY() + 1.0, origin.getZ() + 3.5, 0f, 0f);
            k1.setVehicleConfig(VehiclePresets.KART_RENTAL_200.config());
            level.addFreshEntity(k1);
        }
        KartEntity k2 = ModEntities.KART.create(level, EntitySpawnReason.COMMAND);
        if (k2 != null) {
            k2.snapTo(origin.getX() + bayCenters[1] + 0.5, origin.getY() + 1.0, origin.getZ() + 3.5, 0f, 0f);
            k2.setVehicleConfig(VehiclePresets.KART_ROTAX_PRO.config());
            level.addFreshEntity(k2);
        }
        PitbikeEntity p1 = ModEntities.PITBIKE.create(level, EntitySpawnReason.COMMAND);
        if (p1 != null) {
            p1.snapTo(origin.getX() + bayCenters[2] + 0.5, origin.getY() + 1.0, origin.getZ() + 3.5, 0f, 0f);
            p1.setVehicleConfig(VehiclePresets.PITBIKE_SUPERMOTO_160.config());
            level.addFreshEntity(p1);
        }
        PitbikeEntity p2 = ModEntities.PITBIKE.create(level, EntitySpawnReason.COMMAND);
        if (p2 != null) {
            p2.snapTo(origin.getX() + bayCenters[3] + 0.5, origin.getY() + 1.0, origin.getZ() + 3.5, 0f, 0f);
            p2.setVehicleConfig(VehiclePresets.PITBIKE_125_STOCK.config());
            level.addFreshEntity(p2);
        }
    }
}
