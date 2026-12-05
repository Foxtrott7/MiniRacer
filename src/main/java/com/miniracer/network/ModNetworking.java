package com.miniracer.network;

import com.miniracer.MiniRacerMod;
import com.miniracer.config.VehicleConfig;
import com.miniracer.entity.AbstractRacingVehicleEntity;
import com.miniracer.menu.VehicleWorkbenchMenu;
import com.miniracer.physics.VehicleInput;
import com.miniracer.registry.ModSounds;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

public final class ModNetworking {
    private ModNetworking() {}

    // ---------- C2S Payloads ----------

    public record VehicleInputPayload(
            int entityId,
            float throttle,
            float brake,
            float steer,
            boolean driftOrWheelie,
            int gearShiftDelta,
            boolean hornOrStarter
    ) implements CustomPacketPayload {
        public static final Type<VehicleInputPayload> TYPE = new Type<>(MiniRacerMod.id("vehicle_input"));
        public static final StreamCodec<ByteBuf, VehicleInputPayload> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public VehicleInputPayload decode(ByteBuf buf) {
                return new VehicleInputPayload(
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.BOOL.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.BOOL.decode(buf)
                );
            }

            @Override
            public void encode(ByteBuf buf, VehicleInputPayload p) {
                ByteBufCodecs.VAR_INT.encode(buf, p.entityId);
                ByteBufCodecs.FLOAT.encode(buf, p.throttle);
                ByteBufCodecs.FLOAT.encode(buf, p.brake);
                ByteBufCodecs.FLOAT.encode(buf, p.steer);
                ByteBufCodecs.BOOL.encode(buf, p.driftOrWheelie);
                ByteBufCodecs.VAR_INT.encode(buf, p.gearShiftDelta);
                ByteBufCodecs.BOOL.encode(buf, p.hornOrStarter);
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record VehicleTelemetrySyncPayload(
            int entityId,
            float rpm,
            int gear,
            float speedKmh,
            float steer,
            float leanDeg,
            float wheelieDeg,
            float frontSusp,
            float rearSusp,
            float tireTemp,
            float slip,
            int surfaceOrd,
            int flags,
            float wheelSpin,
            float forwardSpeed,
            int eventMask
    ) implements CustomPacketPayload {
        public static final Type<VehicleTelemetrySyncPayload> TYPE = new Type<>(MiniRacerMod.id("vehicle_telemetry_sync"));
        public static final StreamCodec<ByteBuf, VehicleTelemetrySyncPayload> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public VehicleTelemetrySyncPayload decode(ByteBuf buf) {
                return new VehicleTelemetrySyncPayload(
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf)
                );
            }

            @Override
            public void encode(ByteBuf buf, VehicleTelemetrySyncPayload p) {
                ByteBufCodecs.VAR_INT.encode(buf, p.entityId);
                ByteBufCodecs.FLOAT.encode(buf, p.rpm);
                ByteBufCodecs.VAR_INT.encode(buf, p.gear);
                ByteBufCodecs.FLOAT.encode(buf, p.speedKmh);
                ByteBufCodecs.FLOAT.encode(buf, p.steer);
                ByteBufCodecs.FLOAT.encode(buf, p.leanDeg);
                ByteBufCodecs.FLOAT.encode(buf, p.wheelieDeg);
                ByteBufCodecs.FLOAT.encode(buf, p.frontSusp);
                ByteBufCodecs.FLOAT.encode(buf, p.rearSusp);
                ByteBufCodecs.FLOAT.encode(buf, p.tireTemp);
                ByteBufCodecs.FLOAT.encode(buf, p.slip);
                ByteBufCodecs.VAR_INT.encode(buf, p.surfaceOrd);
                ByteBufCodecs.VAR_INT.encode(buf, p.flags);
                ByteBufCodecs.FLOAT.encode(buf, p.wheelSpin);
                ByteBufCodecs.FLOAT.encode(buf, p.forwardSpeed);
                ByteBufCodecs.VAR_INT.encode(buf, p.eventMask);
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record UpdateVehicleConfigPayload(int entityId, VehicleConfig config) implements CustomPacketPayload {
        public static final Type<UpdateVehicleConfigPayload> TYPE = new Type<>(MiniRacerMod.id("update_vehicle_config"));
        public static final StreamCodec<RegistryFriendlyByteBuf, UpdateVehicleConfigPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, UpdateVehicleConfigPayload::entityId,
                VehicleConfig.STREAM_CODEC, UpdateVehicleConfigPayload::config,
                UpdateVehicleConfigPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public enum WorkbenchAction {
        ASSEMBLE,
        DISASSEMBLE,
        UPDATE_TEMPLATE,
        QUICK_BUILD
    }

    public record WorkbenchActionPayload(WorkbenchAction action, VehicleConfig template) implements CustomPacketPayload {
        public static final Type<WorkbenchActionPayload> TYPE = new Type<>(MiniRacerMod.id("workbench_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, WorkbenchActionPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.idMapper(i -> WorkbenchAction.values()[Math.clamp(i, 0, WorkbenchAction.values().length - 1)], WorkbenchAction::ordinal),
                WorkbenchActionPayload::action,
                VehicleConfig.STREAM_CODEC, WorkbenchActionPayload::template,
                WorkbenchActionPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ---------- S2C Payloads ----------

    public record OpenVehicleConfigPayload(int entityId, VehicleConfig config) implements CustomPacketPayload {
        public static final Type<OpenVehicleConfigPayload> TYPE = new Type<>(MiniRacerMod.id("open_vehicle_config"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenVehicleConfigPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, OpenVehicleConfigPayload::entityId,
                VehicleConfig.STREAM_CODEC, OpenVehicleConfigPayload::config,
                OpenVehicleConfigPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record RaceHudSyncPayload(
            boolean active,
            String trackName,
            int countdownStage, // 0=idle, 1..5=red lights, 6=GO!
            int currentLap,
            int totalLaps,
            int currentSector,
            long currentLapMs,
            long bestLapMs,
            long lastLapMs,
            long deltaMs
    ) implements CustomPacketPayload {
        public static final Type<RaceHudSyncPayload> TYPE = new Type<>(MiniRacerMod.id("race_hud_sync"));
        public static final StreamCodec<ByteBuf, RaceHudSyncPayload> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public RaceHudSyncPayload decode(ByteBuf buf) {
                return new RaceHudSyncPayload(
                        ByteBufCodecs.BOOL.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_LONG.decode(buf),
                        ByteBufCodecs.VAR_LONG.decode(buf),
                        ByteBufCodecs.VAR_LONG.decode(buf),
                        ByteBufCodecs.VAR_LONG.decode(buf)
                );
            }

            @Override
            public void encode(ByteBuf buf, RaceHudSyncPayload p) {
                ByteBufCodecs.BOOL.encode(buf, p.active);
                ByteBufCodecs.STRING_UTF8.encode(buf, p.trackName);
                ByteBufCodecs.VAR_INT.encode(buf, p.countdownStage);
                ByteBufCodecs.VAR_INT.encode(buf, p.currentLap);
                ByteBufCodecs.VAR_INT.encode(buf, p.totalLaps);
                ByteBufCodecs.VAR_INT.encode(buf, p.currentSector);
                ByteBufCodecs.VAR_LONG.encode(buf, p.currentLapMs);
                ByteBufCodecs.VAR_LONG.encode(buf, p.bestLapMs);
                ByteBufCodecs.VAR_LONG.encode(buf, p.lastLapMs);
                ByteBufCodecs.VAR_LONG.encode(buf, p.deltaMs);
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public enum VehicleSoundEventType {
        ENGINE_START,
        EXHAUST_POP,
        GEAR_SHIFT,
        BRAKE_SQUEAL,
        SUSPENSION_LAND,
        CRASH_THUD,
        WRENCH_TUNE,
        START_BEEP,
        START_GO,
        LAP_COMPLETE,
        BEST_LAP
    }

    public record VehicleEventPayload(int entityId, VehicleSoundEventType eventType, float intensity) implements CustomPacketPayload {
        public static final Type<VehicleEventPayload> TYPE = new Type<>(MiniRacerMod.id("vehicle_event"));
        public static final StreamCodec<ByteBuf, VehicleEventPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, VehicleEventPayload::entityId,
                ByteBufCodecs.idMapper(i -> VehicleSoundEventType.values()[Math.clamp(i, 0, VehicleSoundEventType.values().length - 1)], VehicleSoundEventType::ordinal),
                VehicleEventPayload::eventType,
                ByteBufCodecs.FLOAT, VehicleEventPayload::intensity,
                VehicleEventPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void initCommon() {
        PayloadTypeRegistry.serverboundPlay().register(VehicleInputPayload.TYPE, VehicleInputPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(VehicleTelemetrySyncPayload.TYPE, VehicleTelemetrySyncPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(UpdateVehicleConfigPayload.TYPE, UpdateVehicleConfigPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(WorkbenchActionPayload.TYPE, WorkbenchActionPayload.STREAM_CODEC);

        PayloadTypeRegistry.clientboundPlay().register(OpenVehicleConfigPayload.TYPE, OpenVehicleConfigPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(RaceHudSyncPayload.TYPE, RaceHudSyncPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(VehicleEventPayload.TYPE, VehicleEventPayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(VehicleInputPayload.TYPE, (payload, ctx) -> {
            ServerPlayer player = ctx.player();
            Entity entity = player.level().getEntity(payload.entityId());
            if (entity instanceof AbstractRacingVehicleEntity vehicle && vehicle.getControllingPassenger() == player) {
                vehicle.applyClientInput(new VehicleInput(
                        payload.throttle(),
                        payload.brake(),
                        payload.steer(),
                        payload.driftOrWheelie(),
                        payload.gearShiftDelta(),
                        payload.hornOrStarter()
                ));
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(VehicleTelemetrySyncPayload.TYPE, (payload, ctx) -> {
            ServerPlayer player = ctx.player();
            Entity entity = player.level().getEntity(payload.entityId());
            if (entity instanceof AbstractRacingVehicleEntity vehicle && vehicle.getControllingPassenger() == player) {
                vehicle.applyTelemetryFromClient(payload);
                int mask = payload.eventMask();
                if (mask != 0) {
                    if ((mask & 1) != 0) broadcastSound(vehicle, player, VehicleSoundEventType.EXHAUST_POP, vehicle.getVehicleStats().exhaustVolumeMult());
                    if ((mask & 2) != 0) broadcastSound(vehicle, player, VehicleSoundEventType.GEAR_SHIFT, 0.9f);
                    if ((mask & 4) != 0) broadcastSound(vehicle, player, VehicleSoundEventType.SUSPENSION_LAND, 1.0f);
                    if ((mask & 8) != 0) broadcastSound(vehicle, player, VehicleSoundEventType.CRASH_THUD, 0.9f);
                    if ((mask & 16) != 0) broadcastSound(vehicle, player, VehicleSoundEventType.ENGINE_START, 1.0f);
                }
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(UpdateVehicleConfigPayload.TYPE, (payload, ctx) -> {
            ServerPlayer player = ctx.player();
            Entity entity = player.level().getEntity(payload.entityId());
            if (entity instanceof AbstractRacingVehicleEntity vehicle && player.distanceToSqr(vehicle) < 64.0) {
                if (vehicle.getVehicleConfig().type() == payload.config().type()) {
                    vehicle.setVehicleConfig(payload.config().sanitized());
                    player.level().playSound(null, vehicle.blockPosition(), ModSounds.WRENCH_TUNE, SoundSource.PLAYERS, 0.8f, 1.05f);
                }
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(WorkbenchActionPayload.TYPE, (payload, ctx) -> {
            ServerPlayer player = ctx.player();
            if (player.containerMenu instanceof VehicleWorkbenchMenu menu) {
                menu.handleAction(player, payload.action(), payload.template().sanitized());
            }
        });
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    private static void broadcastSound(AbstractRacingVehicleEntity vehicle, ServerPlayer driver, VehicleSoundEventType type, float intensity) {
        var ev = new VehicleEventPayload(vehicle.getId(), type, intensity);
        for (ServerPlayer p : PlayerLookup.tracking(vehicle)) {
            sendToPlayer(p, ev);
        }
        if (!PlayerLookup.tracking(vehicle).contains(driver)) {
            sendToPlayer(driver, ev);
        }
    }
}
