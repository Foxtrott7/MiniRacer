package com.miniracer.track;

import com.miniracer.MiniRacerMod;
import com.miniracer.config.VehicleType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Persistent world data storing built track definitions, checkpoint zones, start gantries,
 * and best-lap leaderboards per track and vehicle type.
 */
public class TrackManager extends SavedData {
    public enum TrackKind {
        INDOOR("indoor", "MiniRacer Indoor Arena"),
        OUTDOOR("outdoor", "MiniRacer Outdoor GP & MX Park");

        public final String id;
        public final String displayName;

        TrackKind(String id, String displayName) {
            this.id = id;
            this.displayName = displayName;
        }
    }

    public record BoxData(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        public static final Codec<BoxData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.DOUBLE.fieldOf("min_x").forGetter(BoxData::minX),
                Codec.DOUBLE.fieldOf("min_y").forGetter(BoxData::minY),
                Codec.DOUBLE.fieldOf("min_z").forGetter(BoxData::minZ),
                Codec.DOUBLE.fieldOf("max_x").forGetter(BoxData::maxX),
                Codec.DOUBLE.fieldOf("max_y").forGetter(BoxData::maxY),
                Codec.DOUBLE.fieldOf("max_z").forGetter(BoxData::maxZ)
        ).apply(inst, BoxData::new));

        public static BoxData fromAABB(AABB box) {
            return new BoxData(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
        }

        public AABB toAABB() {
            return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
        }
    }

    public record TrackDefinition(
            String kindId,
            BlockPos origin,
            BlockPos spawnPos,
            float spawnYaw,
            BoxData bounds,
            BoxData startFinish,
            BoxData sector1,
            BoxData sector2,
            BoxData sector3,
            List<BlockPos> gantryPositions,
            List<BlockPos> gridPositions,
            float gridYaw
    ) {
        public static final Codec<TrackDefinition> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.STRING.fieldOf("kind").forGetter(TrackDefinition::kindId),
                BlockPos.CODEC.fieldOf("origin").forGetter(TrackDefinition::origin),
                BlockPos.CODEC.fieldOf("spawn").forGetter(TrackDefinition::spawnPos),
                Codec.FLOAT.fieldOf("spawn_yaw").forGetter(TrackDefinition::spawnYaw),
                BoxData.CODEC.fieldOf("bounds").forGetter(TrackDefinition::bounds),
                BoxData.CODEC.fieldOf("start_finish").forGetter(TrackDefinition::startFinish),
                BoxData.CODEC.fieldOf("sector1").forGetter(TrackDefinition::sector1),
                BoxData.CODEC.fieldOf("sector2").forGetter(TrackDefinition::sector2),
                BoxData.CODEC.fieldOf("sector3").forGetter(TrackDefinition::sector3),
                BlockPos.CODEC.listOf().fieldOf("gantries").forGetter(TrackDefinition::gantryPositions),
                BlockPos.CODEC.listOf().fieldOf("grid").forGetter(TrackDefinition::gridPositions),
                Codec.FLOAT.fieldOf("grid_yaw").forGetter(TrackDefinition::gridYaw)
        ).apply(inst, TrackDefinition::new));
    }

    public record LapEntry(
            String trackId,
            String vehicleType,
            String playerName,
            String vehicleName,
            long lapMs
    ) {
        public static final Codec<LapEntry> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.STRING.fieldOf("track").forGetter(LapEntry::trackId),
                Codec.STRING.fieldOf("type").forGetter(LapEntry::vehicleType),
                Codec.STRING.fieldOf("player").forGetter(LapEntry::playerName),
                Codec.STRING.fieldOf("vehicle").forGetter(LapEntry::vehicleName),
                Codec.LONG.fieldOf("lap_ms").forGetter(LapEntry::lapMs)
        ).apply(inst, LapEntry::new));
    }

    public static final Codec<TrackManager> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            TrackDefinition.CODEC.listOf().fieldOf("tracks").forGetter(tm -> new ArrayList<>(tm.tracks.values())),
            LapEntry.CODEC.listOf().fieldOf("leaderboard").forGetter(tm -> tm.leaderboard)
    ).apply(inst, (trackList, lb) -> {
        TrackManager tm = new TrackManager();
        for (TrackDefinition def : trackList) {
            tm.tracks.put(def.kindId(), def);
        }
        tm.leaderboard.addAll(lb);
        return tm;
    }));

    public static final SavedDataType<TrackManager> TYPE = new SavedDataType<>(
            MiniRacerMod.id("tracks"),
            TrackManager::new,
            CODEC,
            DataFixTypes.LEVEL
    );

    private final Map<String, TrackDefinition> tracks = new HashMap<>();
    private final List<LapEntry> leaderboard = new ArrayList<>();

    public static TrackManager get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public TrackDefinition getTrack(TrackKind kind) {
        return tracks.get(kind.id);
    }

    public void putTrack(TrackDefinition def) {
        tracks.put(def.kindId(), def);
        setDirty();
    }

    public List<TrackDefinition> allTracks() {
        return List.copyOf(tracks.values());
    }

    public boolean recordLap(TrackKind kind, VehicleType type, String playerName, String vehicleName, long lapMs) {
        if (lapMs < 3000) return false; // anti-glitch sanity minimum (3s)
        long prevBest = getBestLapMs(kind, type);
        leaderboard.add(new LapEntry(kind.id, type.getSerializedName(), playerName, vehicleName, lapMs));
        leaderboard.sort(Comparator.comparingLong(LapEntry::lapMs));
        // Keep top 40 total entries
        while (leaderboard.size() > 40) {
            leaderboard.remove(leaderboard.size() - 1);
        }
        setDirty();
        return prevBest <= 0 || lapMs < prevBest;
    }

    public long getBestLapMs(TrackKind kind, VehicleType type) {
        return leaderboard.stream()
                .filter(e -> e.trackId().equals(kind.id) && e.vehicleType().equals(type.getSerializedName()))
                .mapToLong(LapEntry::lapMs)
                .min()
                .orElse(0L);
    }

    public List<LapEntry> getLeaderboard(TrackKind kind, int limit) {
        return leaderboard.stream()
                .filter(e -> e.trackId().equals(kind.id))
                .sorted(Comparator.comparingLong(LapEntry::lapMs))
                .limit(limit)
                .toList();
    }
}
