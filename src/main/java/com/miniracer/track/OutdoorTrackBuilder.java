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
import java.util.List;
import java.util.Map;

/**
 * Builds the complete MiniRacer Outdoor Grand Prix & Pitbike MX Park (172 x 142 blocks):
 *  - Main 10-11 block wide GP Asphalt Circuit with 4.5-block elevation hill, gravel traps, kerbs & tire walls
 *  - Integrated Pitbike Dirt / MX Track in the infield with banked turns, tabletop jump & whoops
 *  - Covered Tiered Grandstand, Race Control Tower, 6-Bay Paddock Pit Building with Workbenches,
 *    Winners' Podium, Overhead Sponsor Arch, Stadium Floodlight Towers & Perimeter Pines
 *  - Auto-spawns 3 Karts and 3 Pitbikes in the Paddock Bays
 */
public final class OutdoorTrackBuilder {
    private OutdoorTrackBuilder() {}

    public static final int WIDTH = 172;
    public static final int DEPTH = 142;

    public static List<TrackGeometry.ControlPoint> gpControlPoints() {
        return List.of(
                new TrackGeometry.ControlPoint(44, 0.0, 24, 5.2, false),  // 0: Start straight west
                new TrackGeometry.ControlPoint(92, 0.0, 24, 5.2, false),  // 1: Start/Finish gantry
                new TrackGeometry.ControlPoint(132, 0.0, 25, 5.2, true),  // 2: Turn 1 braking zone
                new TrackGeometry.ControlPoint(152, 0.0, 38, 5.0, true),  // 3: Turn 1 apex
                new TrackGeometry.ControlPoint(150, 1.5, 62, 5.0, true),  // 4: Esses climb
                new TrackGeometry.ControlPoint(155, 4.0, 86, 5.0, true),  // 5: Hill crest sweeper
                new TrackGeometry.ControlPoint(144, 4.5, 112, 5.0, true), // 6: High ridge corner
                new TrackGeometry.ControlPoint(116, 2.0, 122, 5.0, true), // 7: Downhill straight (under sponsor arch)
                new TrackGeometry.ControlPoint(82, 0.0, 125, 5.2, true),  // 8: Stadium hairpin
                new TrackGeometry.ControlPoint(44, 0.0, 120, 5.0, true),  // 9: West sweeper
                new TrackGeometry.ControlPoint(22, 0.0, 98, 5.0, true),   // 10: West chicane
                new TrackGeometry.ControlPoint(26, 0.0, 68, 5.0, true),   // 11: Back infield curve
                new TrackGeometry.ControlPoint(20, 0.0, 42, 5.0, true),   // 12: Final hairpin
                new TrackGeometry.ControlPoint(24, 0.0, 27, 5.0, true)    // 13: Rejoin main straight
        );
    }

    public static List<TrackGeometry.ControlPoint> mxControlPoints() {
        return List.of(
                new TrackGeometry.ControlPoint(56, 0.0, 54, 3.4, false),  // MX Start gate
                new TrackGeometry.ControlPoint(76, 0.0, 54, 3.4, false),  // Approach to tabletop
                new TrackGeometry.ControlPoint(86, 2.5, 54, 3.4, false),  // Tabletop crest!
                new TrackGeometry.ControlPoint(96, 0.0, 54, 3.4, false),  // Tabletop landing
                new TrackGeometry.ControlPoint(118, 0.0, 60, 3.6, true),  // Berm Turn 1
                new TrackGeometry.ControlPoint(118, 0.0, 86, 3.6, true),  // Berm Turn 2
                new TrackGeometry.ControlPoint(98, 1.0, 94, 3.4, false),  // Whoops roller 1
                new TrackGeometry.ControlPoint(86, 0.0, 94, 3.4, false),  // Whoops valley
                new TrackGeometry.ControlPoint(74, 1.0, 94, 3.4, false),  // Whoops roller 2
                new TrackGeometry.ControlPoint(54, 0.0, 90, 3.6, true),   // West dirt berm
                new TrackGeometry.ControlPoint(48, 0.0, 72, 3.4, true)    // Return to start
        );
    }

    public static void build(ServerLevel level, BlockPos origin, ServerPlayer notifyPlayer) {
        List<TrackGeometry.SplineSample> gpSamples = TrackGeometry.sampleClosedSpline(gpControlPoints(), 30);
        Map<Long, TrackGeometry.TrackCell> gpRoad = TrackGeometry.rasterizeRoad(gpSamples, 0, gpSamples.size(), true);

        List<TrackGeometry.SplineSample> mxSamples = TrackGeometry.sampleClosedSpline(mxControlPoints(), 22);
        Map<Long, TrackGeometry.TrackCell> mxRoad = TrackGeometry.rasterizeRoad(mxSamples, 0, mxSamples.size(), false);

        List<BatchedBlockPlacer.Placement> list = new ArrayList<>(WIDTH * DEPTH * 3);

        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState dirtSub = Blocks.DIRT.defaultBlockState();
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockState gravel = Blocks.GRAVEL.defaultBlockState();
        BlockState stoneBase = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState asphalt = ModBlocks.RACING_ASPHALT.defaultBlockState();
        BlockState dirtTrack = ModBlocks.DIRT_TRACK_SURFACE.defaultBlockState();
        BlockState pitFloor = ModBlocks.PIT_LANE_FLOOR.defaultBlockState();
        BlockState startFinish = ModBlocks.START_FINISH_LINE.defaultBlockState();
        BlockState tireBarrier = ModBlocks.TIRE_BARRIER.defaultBlockState();
        BlockState gantry = ModBlocks.START_LIGHT_GANTRY.defaultBlockState().setValue(StartLightGantryBlock.STAGE, 0);
        BlockState asphaltSlab = Blocks.CONCRETE_SLAB.black().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState dirtSlab = Blocks.COARSE_DIRT.defaultBlockState(); // dirt jumps use smooth step ramps via slab/full
        BlockState woodSlab = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState wallGray = Blocks.CONCRETE.gray().defaultBlockState();
        BlockState wallWhite = Blocks.CONCRETE.white().defaultBlockState();
        BlockState wallRed = Blocks.CONCRETE.red().defaultBlockState();
        BlockState wallBlue = Blocks.CONCRETE.blue().defaultBlockState();
        BlockState ironBlock = Blocks.IRON_BLOCK.defaultBlockState();
        BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();

        // 1. Level terrain + clear air above arena
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(x, -2, z), dirtSub));
                list.add(new BatchedBlockPlacer.Placement(origin.offset(x, -1, z), dirtSub));
                list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 0, z), grass));
                for (int y = 1; y <= 18; y++) {
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(x, y, z), air));
                }
                // Perimeter catch fencing
                if (x == 2 || x == WIDTH - 3 || z == 2 || z == DEPTH - 3) {
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 1, z), Blocks.IRON_BARS.defaultBlockState()));
                    if (x % 8 == 0 || z % 8 == 0) {
                        list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 2, z), Blocks.IRON_BARS.defaultBlockState()));
                    }
                }
            }
        }

        // 2. Gravel Run-Off Traps at heavy braking corners (Turn 1 & Stadium Hairpin)
        for (int x = 148; x <= 165; x++) {
            for (int z = 18; z <= 36; z++) {
                if (!gpRoad.containsKey(TrackGeometry.key(x, z))) {
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 0, z), gravel));
                }
            }
        }
        for (int x = 66; x <= 96; x++) {
            for (int z = 126; z <= 137; z++) {
                if (!gpRoad.containsKey(TrackGeometry.key(x, z))) {
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 0, z), gravel));
                }
            }
        }

        // 3. Pit Lane (z=13..17, x=44..122) & 6 Paddock Pit Garage Bays (z=4..11)
        for (int x = 44; x <= 122; x++) {
            for (int z = 13; z <= 17; z++) {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 0, z), pitFloor));
            }
        }
        int[] paddockBays = {50, 62, 74, 86, 98, 110};
        for (int cx : paddockBays) {
            for (int dx = -5; dx <= 5; dx++) {
                for (int z = 4; z <= 11; z++) {
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(cx + dx, 0, z), stoneBase));
                    if (dx == -5 || dx == 5 || z == 4) {
                        for (int y = 1; y <= 4; y++) {
                            list.add(new BatchedBlockPlacer.Placement(origin.offset(cx + dx, y, z), y == 3 ? wallRed : wallGray));
                        }
                    }
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(cx + dx, 5, z), wallWhite));
                }
            }
            list.add(new BatchedBlockPlacer.Placement(origin.offset(cx, 4, 8), lantern));
            list.add(new BatchedBlockPlacer.Placement(origin.offset(cx - 2, 1, 6),
                    ModBlocks.VEHICLE_WORKBENCH.defaultBlockState().setValue(VehicleWorkbenchBlock.FACING, Direction.SOUTH)));
        }

        // 4. Covered Tiered Grandstand (Haupttribüne) at z=32..41, x=60..112
        for (int x = 60; x <= 112; x++) {
            for (int tier = 0; tier < 6; tier++) {
                int z = 33 + tier;
                for (int y = 0; y <= tier; y++) {
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(x, y, z), stoneBase));
                }
                BlockState seat = (x % 3 == 0) ? Blocks.CONCRETE_STAIRS.red().defaultBlockState()
                        : ((x % 3 == 1) ? Blocks.CONCRETE_STAIRS.white().defaultBlockState() : Blocks.CONCRETE_STAIRS.blue().defaultBlockState());
                list.add(new BatchedBlockPlacer.Placement(origin.offset(x, tier + 1, z), seat.setValue(StairBlock.FACING, Direction.NORTH)));
            }
            // Canopy roof
            for (int z = 33; z <= 40; z++) {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 9, z), wallWhite));
            }
            if (x % 10 == 0) {
                for (int y = 1; y <= 9; y++) {
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(x, y, 39), ironBlock));
                }
                list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 8, 34), lantern));
            }
        }

        // 5. Race Control Tower (x=115..122, z=33..39)
        for (int x = 115; x <= 122; x++) {
            for (int z = 33; z <= 39; z++) {
                for (int y = 0; y <= 11; y++) {
                    boolean edge = (x == 115 || x == 122 || z == 33 || z == 39);
                    BlockState bs = (y >= 6 && y <= 9 && edge) ? Blocks.GLASS.defaultBlockState()
                            : ((y == 0 || y == 5 || y == 10 || y == 11 || edge) ? wallGray : air);
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(x, y, z), bs));
                }
                list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 10, z), lantern));
            }
        }

        // 6. Winners' Podium (Siegerehrung) at x=46..54, z=34..37
        for (int x = 46; x <= 54; x++) {
            for (int z = 34; z <= 37; z++) {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 0, z), stoneBase));
            }
        }
        list.add(new BatchedBlockPlacer.Placement(origin.offset(50, 1, 35), Blocks.GOLD_BLOCK.defaultBlockState()));
        list.add(new BatchedBlockPlacer.Placement(origin.offset(50, 2, 35), Blocks.GOLD_BLOCK.defaultBlockState()));
        list.add(new BatchedBlockPlacer.Placement(origin.offset(48, 1, 35), Blocks.IRON_BLOCK.defaultBlockState()));
        list.add(new BatchedBlockPlacer.Placement(origin.offset(52, 1, 35), Blocks.RAW_COPPER_BLOCK.defaultBlockState()));

        // 7. Main GP Asphalt Circuit (with smooth 0.5-block slab elevation hill!)
        for (TrackGeometry.TrackCell cell : gpRoad.values()) {
            int baseY = (int) Math.floor(cell.y);
            boolean half = (cell.y - baseY) >= 0.25;

            if (cell.isKerb) {
                BlockState kerb = ((cell.x + cell.z) & 1) == 0
                        ? ModBlocks.KERB_RED_WHITE.defaultBlockState().setValue(KerbBlock.FACING, Direction.NORTH)
                        : ModBlocks.KERB_BLUE_WHITE.defaultBlockState().setValue(KerbBlock.FACING, Direction.NORTH);
                list.add(new BatchedBlockPlacer.Placement(origin.offset(cell.x, baseY, cell.z), kerb));
            } else if (half) {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(cell.x, baseY, cell.z), asphalt));
                list.add(new BatchedBlockPlacer.Placement(origin.offset(cell.x, baseY + 1, cell.z), asphaltSlab));
            } else {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(cell.x, baseY, cell.z), asphalt));
            }

            if (baseY > 0) {
                for (int sy = 0; sy < baseY; sy++) {
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(cell.x, sy, cell.z), stoneBase));
                }
            }

            if (cell.distFromCenter >= cell.halfWidth - 0.6 && cell.allowKerb) {
                int[][] dirs = {{1,0},{-1,0},{0,1},{0,-1}};
                for (int[] d : dirs) {
                    int nx = cell.x + d[0];
                    int nz = cell.z + d[1];
                    if (!gpRoad.containsKey(TrackGeometry.key(nx, nz)) && nx > 3 && nx < WIDTH - 4 && nz > 18 && nz < DEPTH - 4) {
                        list.add(new BatchedBlockPlacer.Placement(origin.offset(nx, baseY + 1, nz), tireBarrier));
                    }
                }
            }
        }

        // 8. Pitbike Dirt / MX Park inside infield (smooth tabletop jump + whoops!)
        for (TrackGeometry.TrackCell cell : mxRoad.values()) {
            int baseY = (int) Math.floor(cell.y);
            boolean half = (cell.y - baseY) >= 0.25;
            if (half) {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(cell.x, baseY, cell.z), dirtTrack));
                list.add(new BatchedBlockPlacer.Placement(origin.offset(cell.x, baseY + 1, cell.z), woodSlab));
            } else {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(cell.x, baseY, cell.z), dirtTrack));
            }
            for (int sy = 0; sy < baseY; sy++) {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(cell.x, sy, cell.z), dirtSub));
            }
        }
        // Wooden MX Start Gate at x=56, z=50..58
        for (int y = 1; y <= 4; y++) {
            list.add(new BatchedBlockPlacer.Placement(origin.offset(56, y, 50), Blocks.SPRUCE_LOG.defaultBlockState()));
            list.add(new BatchedBlockPlacer.Placement(origin.offset(56, y, 58), Blocks.SPRUCE_LOG.defaultBlockState()));
        }
        for (int z = 50; z <= 58; z++) {
            list.add(new BatchedBlockPlacer.Placement(origin.offset(56, 4, z), Blocks.SPRUCE_PLANKS.defaultBlockState()));
        }
        // Connector dirt path from Paddock to MX Park
        for (int z = 30; z <= 50; z++) {
            for (int x = 54; x <= 57; x++) {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 0, z), dirtTrack));
            }
        }

        // 9. Overhead Sponsor Arch Bridge over Downhill Straight (x=116, z=114..130)
        for (int y = 1; y <= 6; y++) {
            list.add(new BatchedBlockPlacer.Placement(origin.offset(116, y, 114), ironBlock));
            list.add(new BatchedBlockPlacer.Placement(origin.offset(116, y, 130), ironBlock));
        }
        for (int z = 114; z <= 130; z++) {
            list.add(new BatchedBlockPlacer.Placement(origin.offset(116, 6, z), wallRed));
            list.add(new BatchedBlockPlacer.Placement(origin.offset(116, 7, z), wallWhite));
        }

        // 10. Stadium Floodlight Towers + Perimeter Spruce Trees
        int[][] lightTowers = {{36, 36}, {136, 42}, {138, 126}, {36, 128}};
        for (int[] lt : lightTowers) {
            for (int y = 1; y <= 14; y++) {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(lt[0], y, lt[1]), ironBlock));
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    list.add(new BatchedBlockPlacer.Placement(origin.offset(lt[0] + dx, 14, lt[1] + dz), lantern));
                }
            }
        }
        int[][] trees = {{8, 10}, {16, 12}, {136, 10}, {160, 12}, {164, 65}, {164, 125}, {14, 132}, {10, 75}};
        for (int[] tr : trees) {
            for (int y = 1; y <= 5; y++) {
                list.add(new BatchedBlockPlacer.Placement(origin.offset(tr[0], y, tr[1]), Blocks.SPRUCE_LOG.defaultBlockState()));
            }
            for (int y = 3; y <= 7; y++) {
                int r = (7 - y) / 2 + 1;
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.abs(dx) + Math.abs(dz) <= r + 1 && (dx != 0 || dz != 0 || y > 5)) {
                            list.add(new BatchedBlockPlacer.Placement(origin.offset(tr[0] + dx, y, tr[1] + dz), Blocks.SPRUCE_LEAVES.defaultBlockState()));
                        }
                    }
                }
            }
        }

        // 11. Start/Finish Line, Grid, Gantry & Sectors
        for (int z = 19; z <= 29; z++) {
            list.add(new BatchedBlockPlacer.Placement(origin.offset(96, 0, z), startFinish));
            list.add(new BatchedBlockPlacer.Placement(origin.offset(97, 0, z), startFinish));
        }
        List<BlockPos> gantryPositions = new ArrayList<>();
        for (int y = 1; y <= 6; y++) {
            list.add(new BatchedBlockPlacer.Placement(origin.offset(96, y, 18), ironBlock));
            list.add(new BatchedBlockPlacer.Placement(origin.offset(96, y, 30), ironBlock));
        }
        for (int z = 19; z <= 29; z++) {
            BlockPos gp = origin.offset(96, 6, z);
            if (z >= 22 && z <= 26) {
                list.add(new BatchedBlockPlacer.Placement(gp, gantry));
                gantryPositions.add(gp);
            } else {
                list.add(new BatchedBlockPlacer.Placement(gp, wallGray));
            }
        }

        // Embedded Sector Checkpoints
        for (int x = 148; x <= 160; x++) {
            list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 4, 86),
                    ModBlocks.SECTOR_CHECKPOINT.defaultBlockState().setValue(SectorCheckpointBlock.SECTOR, 1)));
        }
        for (int z = 118; z <= 130; z++) {
            list.add(new BatchedBlockPlacer.Placement(origin.offset(82, 0, z),
                    ModBlocks.SECTOR_CHECKPOINT.defaultBlockState().setValue(SectorCheckpointBlock.SECTOR, 2)));
        }
        for (int x = 20; x <= 32; x++) {
            list.add(new BatchedBlockPlacer.Placement(origin.offset(x, 0, 68),
                    ModBlocks.SECTOR_CHECKPOINT.defaultBlockState().setValue(SectorCheckpointBlock.SECTOR, 3)));
        }

        List<BlockPos> gridPositions = List.of(
                origin.offset(92, 1, 21), origin.offset(90, 1, 26),
                origin.offset(86, 1, 21), origin.offset(84, 1, 26),
                origin.offset(80, 1, 21), origin.offset(78, 1, 26),
                origin.offset(74, 1, 21), origin.offset(72, 1, 26)
        );

        TrackManager.TrackDefinition def = new TrackManager.TrackDefinition(
                TrackManager.TrackKind.OUTDOOR.id,
                origin,
                origin.offset(88, 1, 24),
                -90.0f,
                new TrackManager.BoxData(origin.getX() - 4, origin.getY() - 4, origin.getZ() - 4,
                        origin.getX() + WIDTH + 4, origin.getY() + 24, origin.getZ() + DEPTH + 4),
                TrackManager.BoxData.fromAABB(new AABB(origin.getX() + 95, origin.getY(), origin.getZ() + 18,
                        origin.getX() + 98, origin.getY() + 6, origin.getZ() + 30)),
                TrackManager.BoxData.fromAABB(new AABB(origin.getX() + 146, origin.getY() + 2, origin.getZ() + 82,
                        origin.getX() + 162, origin.getY() + 9, origin.getZ() + 92)),
                TrackManager.BoxData.fromAABB(new AABB(origin.getX() + 76, origin.getY(), origin.getZ() + 117,
                        origin.getX() + 88, origin.getY() + 6, origin.getZ() + 132)),
                TrackManager.BoxData.fromAABB(new AABB(origin.getX() + 18, origin.getY(), origin.getZ() + 63,
                        origin.getX() + 34, origin.getY() + 6, origin.getZ() + 73)),
                gantryPositions,
                gridPositions,
                -90.0f
        );

        if (notifyPlayer != null) {
            notifyPlayer.sendSystemMessage(Component.literal("§6[MiniRacer] §fStarte Bau des §aMiniRacer Outdoor GP & MX Parks §f(" + list.size() + " Bloecke)..."));
        }

        BatchedBlockPlacer.enqueue(level, list, notifyPlayer, "Outdoor GP & MX Park", () -> {
            TrackManager.get(level).putTrack(def);
            spawnPaddockVehicles(level, origin, paddockBays);
            if (notifyPlayer != null) {
                notifyPlayer.sendSystemMessage(Component.literal("§a[MiniRacer] §fOutdoor GP & MX Park komplett fertiggestellt! 3 Karts & 3 Pitbikes stehen in den Paddock-Boxen."));
            }
        });
    }

    private static void spawnPaddockVehicles(ServerLevel level, BlockPos origin, int[] bays) {
        VehiclePresets.Preset[] karts = {VehiclePresets.KART_ROTAX_PRO, VehiclePresets.KART_KZ_SHIFTER, VehiclePresets.KART_DRIFT_SPEC};
        for (int i = 0; i < 3; i++) {
            KartEntity k = ModEntities.KART.create(level, EntitySpawnReason.COMMAND);
            if (k != null) {
                k.snapTo(origin.getX() + bays[i] + 0.5, origin.getY() + 1.0, origin.getZ() + 8.5, 0f, 0f);
                k.setVehicleConfig(karts[i].config());
                level.addFreshEntity(k);
            }
        }
        VehiclePresets.Preset[] bikes = {VehiclePresets.PITBIKE_SUPERMOTO_160, VehiclePresets.PITBIKE_190_RACE, VehiclePresets.PITBIKE_85_MX_DIRT};
        for (int i = 0; i < 3; i++) {
            PitbikeEntity p = ModEntities.PITBIKE.create(level, EntitySpawnReason.COMMAND);
            if (p != null) {
                p.snapTo(origin.getX() + bays[i + 3] + 0.5, origin.getY() + 1.0, origin.getZ() + 8.5, 0f, 0f);
                p.setVehicleConfig(bikes[i].config());
                level.addFreshEntity(p);
            }
        }
    }
}
