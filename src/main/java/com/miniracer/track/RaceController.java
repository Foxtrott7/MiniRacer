package com.miniracer.track;

import com.miniracer.block.StartLightGantryBlock;
import com.miniracer.config.VehiclePresets;
import com.miniracer.entity.AbstractRacingVehicleEntity;
import com.miniracer.entity.KartEntity;
import com.miniracer.network.ModNetworking;
import com.miniracer.registry.ModBlocks;
import com.miniracer.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Manages F1-style 5-red-light race starts, sequential sector anti-cheat,
 * live lap/sector timing, and personal/track records.
 */
public final class RaceController {
    private RaceController() {}

    private static final class PlayerSession {
        TrackManager.TrackKind kind;
        boolean raceMode;
        int totalLaps;
        int currentLap = 0;
        int highestSector = 0; // 0 -> 1 -> 2 -> 3
        long lapStartMs = 0L;
        long bestLapMs = 0L;
        long lastLapMs = 0L;
        long deltaMs = 0L;
        int countdownStage = 0; // 1..5 red, 6 GO
        int countdownTick = 0;
        boolean insideStartFinish = false;
        boolean activeHudSent = false;
    }

    private static final Map<UUID, PlayerSession> SESSIONS = new HashMap<>();

    public static void ensureTrackAndTeleport(ServerPlayer player, TrackManager.TrackKind kind, boolean startRace, int laps) {
        ServerLevel level = (ServerLevel) player.level();
        TrackManager tm = TrackManager.get(level);
        TrackManager.TrackDefinition def = tm.getTrack(kind);
        if (def == null) {
            BlockPos origin = kind == TrackManager.TrackKind.INDOOR
                    ? new BlockPos(200, 100, 200)
                    : new BlockPos(500, 100, 200);
            if (kind == TrackManager.TrackKind.INDOOR) {
                IndoorTrackBuilder.build(level, origin, player);
            } else {
                OutdoorTrackBuilder.build(level, origin, player);
            }
            player.sendSystemMessage(Component.literal("§e[MiniRacer] §fStrecke wird gebaut... Teleportiere dich in kuerze automatisch oder benutze nochmal /miniracer track " + kind.id + " tp."));
            BlockPos spawn = kind == TrackManager.TrackKind.INDOOR ? origin.offset(48, 2, 14) : origin.offset(88, 2, 24);
            player.teleportTo(level, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, Set.of(), -90f, 0f, false);
            return;
        }

        if (startRace) {
            startRaceForPlayer(player, def, kind, Math.clamp(laps, 1, 99));
        } else {
            BlockPos sp = def.spawnPos();
            player.teleportTo(level, sp.getX() + 0.5, sp.getY() + 0.2, sp.getZ() + 0.5, Set.of(), def.spawnYaw(), 0f, false);
            player.sendSystemMessage(Component.literal("§a[MiniRacer] §fWillkommen auf §b" + kind.displayName + "§f!"));
        }
    }

    public static void startRaceForPlayer(ServerPlayer player, TrackManager.TrackDefinition def, TrackManager.TrackKind kind, int laps) {
        ServerLevel level = (ServerLevel) player.level();
        BlockPos gridPos = def.gridPositions().isEmpty() ? def.spawnPos() : def.gridPositions().get(0);

        AbstractRacingVehicleEntity vehicle = player.getVehicle() instanceof AbstractRacingVehicleEntity v ? v : null;
        if (vehicle == null) {
            KartEntity kart = ModEntities.KART.create(level, EntitySpawnReason.COMMAND);
            if (kart != null) {
                kart.setVehicleConfig(VehiclePresets.KART_ROTAX_PRO.config());
                kart.snapTo(gridPos.getX() + 0.5, gridPos.getY() + 0.2, gridPos.getZ() + 0.5, def.gridYaw(), 0f);
                level.addFreshEntity(kart);
                player.startRiding(kart);
                vehicle = kart;
            }
        } else {
            vehicle.snapTo(gridPos.getX() + 0.5, gridPos.getY() + 0.2, gridPos.getZ() + 0.5, def.gridYaw(), 0f);
            vehicle.setDeltaMovement(Vec3.ZERO);
        }

        PlayerSession sess = SESSIONS.computeIfAbsent(player.getUUID(), id -> new PlayerSession());
        sess.kind = kind;
        sess.raceMode = true;
        sess.totalLaps = laps;
        sess.currentLap = 1;
        sess.highestSector = 0;
        sess.lapStartMs = 0L;
        sess.lastLapMs = 0L;
        sess.deltaMs = 0L;
        sess.countdownStage = 1;
        sess.countdownTick = 0;
        sess.insideStartFinish = true;

        setGantryStage(level, def, 1);
        ModNetworking.sendToPlayer(player, new ModNetworking.VehicleEventPayload(
                vehicle != null ? vehicle.getId() : -1, ModNetworking.VehicleSoundEventType.START_BEEP, 1.0f));
        player.sendSystemMessage(Component.literal("§6[MiniRacer] §fRennen gestartet auf §b" + kind.displayName + " §7(" + laps + " Runden) - Auf die Startampel achten!"));
    }

    public static void tick(MinecraftServer server) {
        long now = System.currentTimeMillis();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerLevel level = (ServerLevel) player.level();
            TrackManager tm = TrackManager.get(level);
            AbstractRacingVehicleEntity vehicle = player.getVehicle() instanceof AbstractRacingVehicleEntity v ? v : null;

            PlayerSession sess = SESSIONS.get(player.getUUID());
            if (vehicle == null) {
                if (sess != null && sess.activeHudSent) {
                    sess.activeHudSent = false;
                    ModNetworking.sendToPlayer(player, new ModNetworking.RaceHudSyncPayload(
                            false, "", 0, 0, 0, 0, 0, 0, 0, 0));
                }
                continue;
            }

            // Detect which track the vehicle is inside
            TrackManager.TrackKind activeKind = null;
            TrackManager.TrackDefinition activeDef = null;
            Vec3 pos = vehicle.position();
            for (TrackManager.TrackKind k : TrackManager.TrackKind.values()) {
                TrackManager.TrackDefinition d = tm.getTrack(k);
                if (d != null && d.bounds().toAABB().contains(pos)) {
                    activeKind = k;
                    activeDef = d;
                    break;
                }
            }

            if (activeDef == null) {
                if (sess != null && sess.activeHudSent) {
                    sess.activeHudSent = false;
                    ModNetworking.sendToPlayer(player, new ModNetworking.RaceHudSyncPayload(
                            false, "", 0, 0, 0, 0, 0, 0, 0, 0));
                }
                continue;
            }

            if (sess == null || sess.kind != activeKind) {
                sess = new PlayerSession();
                sess.kind = activeKind;
                sess.raceMode = false;
                sess.totalLaps = 0;
                sess.bestLapMs = tm.getBestLapMs(activeKind, vehicle.getVehicleConfig().type());
                SESSIONS.put(player.getUUID(), sess);
            }

            // Countdown progression
            if (sess.countdownStage >= 1 && sess.countdownStage <= 5) {
                sess.countdownTick++;
                // Hold vehicle on grid during red lights
                vehicle.setDeltaMovement(Vec3.ZERO);
                if (sess.countdownTick >= 20) {
                    sess.countdownTick = 0;
                    sess.countdownStage++;
                    setGantryStage(level, activeDef, sess.countdownStage);
                    if (sess.countdownStage <= 5) {
                        ModNetworking.sendToPlayer(player, new ModNetworking.VehicleEventPayload(
                                vehicle.getId(), ModNetworking.VehicleSoundEventType.START_BEEP, 1.0f));
                    } else {
                        // GREEN LIGHTS -> GO!
                        sess.lapStartMs = now;
                        ModNetworking.sendToPlayer(player, new ModNetworking.VehicleEventPayload(
                                vehicle.getId(), ModNetworking.VehicleSoundEventType.START_GO, 1.0f));
                        player.sendSystemMessage(Component.literal("§a§lGO! §r§fGute Fahrt!"));
                    }
                }
            } else if (sess.countdownStage == 6) {
                sess.countdownTick++;
                if (sess.countdownTick > 40) {
                    sess.countdownStage = 0;
                    setGantryStage(level, activeDef, 0);
                }
            }

            // Checkpoint detection
            if (activeDef.sector1().toAABB().contains(pos) && sess.highestSector == 0 && sess.lapStartMs > 0) {
                sess.highestSector = 1;
            } else if (activeDef.sector2().toAABB().contains(pos) && sess.highestSector == 1) {
                sess.highestSector = 2;
            } else if (activeDef.sector3().toAABB().contains(pos) && sess.highestSector == 2) {
                sess.highestSector = 3;
            }

            boolean inStart = activeDef.startFinish().toAABB().contains(pos);
            if (inStart && !sess.insideStartFinish && sess.countdownStage == 0) {
                if (sess.lapStartMs == 0L) {
                    // Start first timed lap
                    sess.lapStartMs = now;
                    sess.currentLap = Math.max(1, sess.currentLap);
                    sess.highestSector = 0;
                } else if (sess.highestSector == 3) {
                    long lapTime = now - sess.lapStartMs;
                    sess.lastLapMs = lapTime;
                    if (sess.bestLapMs == 0 || lapTime < sess.bestLapMs) {
                        sess.deltaMs = sess.bestLapMs == 0 ? 0 : (lapTime - sess.bestLapMs);
                        sess.bestLapMs = lapTime;
                    } else {
                        sess.deltaMs = lapTime - sess.bestLapMs;
                    }
                    boolean newTrackRecord = tm.recordLap(
                            activeKind,
                            vehicle.getVehicleConfig().type(),
                            player.getName().getString(),
                            vehicle.getVehicleConfig().appearance().customName(),
                            lapTime
                    );

                    ModNetworking.sendToPlayer(player, new ModNetworking.VehicleEventPayload(
                            vehicle.getId(),
                            newTrackRecord ? ModNetworking.VehicleSoundEventType.BEST_LAP : ModNetworking.VehicleSoundEventType.LAP_COMPLETE,
                            1.0f));

                    String formatted = formatMs(lapTime);
                    player.sendSystemMessage(Component.literal(
                            (newTrackRecord ? "§d[STRECKENREKORD!] " : "§a[Runde " + sess.currentLap + "] ")
                                    + "§fZeit: §e" + formatted));

                    sess.lapStartMs = now;
                    sess.highestSector = 0;
                    if (sess.raceMode && sess.currentLap >= sess.totalLaps) {
                        sess.raceMode = false;
                        player.sendSystemMessage(Component.literal("§6§lZIEL! §r§fRennen abgeschlossen! Beste Runde: §e" + formatMs(sess.bestLapMs)));
                        sess.currentLap = 0;
                        sess.lapStartMs = 0L;
                    } else {
                        sess.currentLap++;
                    }
                }
            }
            sess.insideStartFinish = inStart;

            if (player.tickCount % 2 == 0) {
                long curMs = sess.lapStartMs > 0 ? (now - sess.lapStartMs) : 0L;
                sess.activeHudSent = true;
                ModNetworking.sendToPlayer(player, new ModNetworking.RaceHudSyncPayload(
                        true,
                        activeKind.displayName,
                        sess.countdownStage,
                        sess.currentLap,
                        sess.totalLaps,
                        sess.highestSector,
                        curMs,
                        sess.bestLapMs,
                        sess.lastLapMs,
                        sess.deltaMs
                ));
            }
        }
    }

    private static void setGantryStage(ServerLevel level, TrackManager.TrackDefinition def, int stage) {
        int clamped = Math.clamp(stage, 0, 6);
        for (BlockPos pos : def.gantryPositions()) {
            if (level.getBlockState(pos).is(ModBlocks.START_LIGHT_GANTRY)) {
                level.setBlock(pos, ModBlocks.START_LIGHT_GANTRY.defaultBlockState().setValue(StartLightGantryBlock.STAGE, clamped), 3);
            }
        }
    }

    public static String formatMs(long ms) {
        if (ms <= 0) return "--:--.---";
        long mins = ms / 60000;
        long secs = (ms / 1000) % 60;
        long millis = ms % 1000;
        return String.format("%02d:%02d.%03d", mins, secs, millis);
    }
}
