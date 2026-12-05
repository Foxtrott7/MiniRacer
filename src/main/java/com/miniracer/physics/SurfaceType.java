package com.miniracer.physics;

import com.miniracer.config.VehicleConfig;
import com.miniracer.config.VehicleType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Physical surface properties for every track and natural Minecraft block type.
 */
public enum SurfaceType {
    ASPHALT("Asphalt", 1.05f, 0.004f, 0.01f, false, false),
    INDOOR_EPOXY("Indoor Epoxy", 1.12f, 0.003f, 0.005f, false, false),
    KERB("Curb / Kerb", 0.94f, 0.006f, 0.08f, false, false),
    PIT_LANE("Pit Lane", 1.00f, 0.005f, 0.01f, false, false),
    DIRT_TRACK("Dirt Track", 0.72f, 0.014f, 0.09f, true, false),
    GRASS_OFFROAD("Wiese / Offroad", 0.56f, 0.024f, 0.12f, true, false),
    GRAVEL_TRAP("Kiesbett", 0.44f, 0.055f, 0.16f, true, false),
    WET_ICE("Nass / Eis", 0.40f, 0.003f, 0.02f, false, true),
    DEFAULT("Standard", 0.85f, 0.009f, 0.03f, false, false);

    public final String displayName;
    public final float baseFriction;
    public final float rollingDrag;
    public final float roughness;
    public final boolean offroad;
    public final boolean wet;

    SurfaceType(String displayName, float baseFriction, float rollingDrag, float roughness, boolean offroad, boolean wet) {
        this.displayName = displayName;
        this.baseFriction = baseFriction;
        this.rollingDrag = rollingDrag;
        this.roughness = roughness;
        this.offroad = offroad;
        this.wet = wet;
    }

    public float tireGripMultiplier(VehicleConfig cfg) {
        if (cfg.type() == VehicleType.KART) {
            var tires = cfg.kartTires();
            if (wet) return tires.wetGripMult;
            if (offroad) return tires.offroadGripMult;
            return tires.dryGripMult;
        } else {
            var tires = cfg.pitbikeTires();
            if (wet) return tires.wetGripMult;
            if (offroad) return tires.offroadGripMult;
            return tires.dryGripMult;
        }
    }

    public static SurfaceType fromBlockState(BlockState state) {
        Block block = state.getBlock();
        String id = block.builtInRegistryHolder().key().identifier().getPath();
        if (id.contains("racing_asphalt") || id.contains("start_finish_line") || id.contains("sector_checkpoint")) {
            return ASPHALT;
        }
        if (id.contains("indoor_epoxy")) {
            return INDOOR_EPOXY;
        }
        if (id.contains("kerb")) {
            return KERB;
        }
        if (id.contains("pit_lane")) {
            return PIT_LANE;
        }
        if (id.contains("dirt_track")) {
            return DIRT_TRACK;
        }
        if (block == Blocks.GRAVEL || block == Blocks.SAND || block == Blocks.RED_SAND || block == Blocks.SUSPICIOUS_GRAVEL) {
            return GRAVEL_TRAP;
        }
        if (block == Blocks.ICE || block == Blocks.PACKED_ICE || block == Blocks.BLUE_ICE || block == Blocks.FROSTED_ICE || block == Blocks.SNOW_BLOCK || block == Blocks.SNOW) {
            return WET_ICE;
        }
        if (block == Blocks.GRASS_BLOCK || block == Blocks.MOSS_BLOCK || block == Blocks.PODZOL || block == Blocks.MYCELIUM || block == Blocks.MUD) {
            return GRASS_OFFROAD;
        }
        if (block == Blocks.DIRT || block == Blocks.COARSE_DIRT || block == Blocks.DIRT_PATH || block == Blocks.ROOTED_DIRT) {
            return DIRT_TRACK;
        }
        if (block == Blocks.CONCRETE.black() || block == Blocks.CONCRETE.gray() || block == Blocks.DYED_TERRACOTTA.cyan()
                || block == Blocks.CONCRETE_SLAB.black() || block == Blocks.CONCRETE_SLAB.gray()) {
            return ASPHALT;
        }
        if (block == Blocks.SMOOTH_STONE || block == Blocks.STONE_BRICKS || block == Blocks.POLISHED_DEEPSLATE) {
            return INDOOR_EPOXY;
        }
        return DEFAULT;
    }
}
