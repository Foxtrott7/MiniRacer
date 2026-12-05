package com.miniracer.client.audio;

import com.miniracer.config.VehicleStats;
import com.miniracer.config.VehicleType;
import com.miniracer.entity.AbstractRacingVehicleEntity;
import com.miniracer.network.ModNetworking;
import com.miniracer.physics.SurfaceType;
import com.miniracer.registry.ModSounds;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Multi-layer procedural motorsport audio controller:
 *  - 3 crossfading RPM engine loops (Idle / Mid / High) per engine architecture (Kart 4T, Kart 2T, Pitbike 4T, Pitbike 2T)
 *  - Continuous tire screech / dirt skid loop scaled to real lateral slip ratio
 *  - Spatial one-shot events (exhaust pops, gear shifts, starter crank, landings, impacts, race start lights)
 */
public final class VehicleSoundController {
    private VehicleSoundController() {}

    private static final class ActiveLoops {
        final EngineLayerLoop idle;
        final EngineLayerLoop mid;
        final EngineLayerLoop high;
        final TireSlipLoop asphaltSlip;
        final TireSlipLoop dirtSlip;

        ActiveLoops(AbstractRacingVehicleEntity v) {
            boolean twoStroke = v.getVehicleStats().isTwoStroke();
            boolean kart = v.getVehicleConfig().type() == VehicleType.KART;
            SoundEvent sIdle = kart ? (twoStroke ? ModSounds.KART_2T_IDLE : ModSounds.KART_4T_IDLE)
                    : (twoStroke ? ModSounds.PITBIKE_2T_IDLE : ModSounds.PITBIKE_4T_IDLE);
            SoundEvent sMid = kart ? (twoStroke ? ModSounds.KART_2T_MID : ModSounds.KART_4T_MID)
                    : (twoStroke ? ModSounds.PITBIKE_2T_MID : ModSounds.PITBIKE_4T_MID);
            SoundEvent sHigh = kart ? (twoStroke ? ModSounds.KART_2T_HIGH : ModSounds.KART_4T_HIGH)
                    : (twoStroke ? ModSounds.PITBIKE_2T_HIGH : ModSounds.PITBIKE_4T_HIGH);

            this.idle = new EngineLayerLoop(v, sIdle, LayerKind.IDLE);
            this.mid = new EngineLayerLoop(v, sMid, LayerKind.MID);
            this.high = new EngineLayerLoop(v, sHigh, LayerKind.HIGH);
            this.asphaltSlip = new TireSlipLoop(v, ModSounds.TIRE_SCREECH, false);
            this.dirtSlip = new TireSlipLoop(v, ModSounds.DIRT_SKID, true);
        }

        void startAll(Minecraft mc) {
            mc.getSoundManager().play(idle);
            mc.getSoundManager().play(mid);
            mc.getSoundManager().play(high);
            mc.getSoundManager().play(asphaltSlip);
            mc.getSoundManager().play(dirtSlip);
        }

        boolean allStopped() {
            return idle.isStopped() && mid.isStopped() && high.isStopped();
        }
    }

    private enum LayerKind { IDLE, MID, HIGH }

    private static final Map<Integer, ActiveLoops> ACTIVE = new HashMap<>();

    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            ACTIVE.clear();
            return;
        }

        Iterator<Map.Entry<Integer, ActiveLoops>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, ActiveLoops> entry = it.next();
            Entity e = mc.level.getEntity(entry.getKey());
            if (!(e instanceof AbstractRacingVehicleEntity v) || v.isRemoved() || !v.isEngineRunning() || entry.getValue().allStopped()) {
                it.remove();
            }
        }

        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof AbstractRacingVehicleEntity v && v.isEngineRunning()) {
                if (v.distanceToSqr(mc.player) < 48 * 48 && !ACTIVE.containsKey(v.getId())) {
                    ActiveLoops loops = new ActiveLoops(v);
                    ACTIVE.put(v.getId(), loops);
                    loops.startAll(mc);
                }
            }
        }
    }

    public static void handleEvent(Minecraft mc, ModNetworking.VehicleEventPayload payload) {
        if (mc.level == null) return;
        Entity entity = payload.entityId() >= 0 ? mc.level.getEntity(payload.entityId()) : null;
        double sx = entity != null ? entity.getX() : (mc.player != null ? mc.player.getX() : 0);
        double sy = entity != null ? entity.getY() : (mc.player != null ? mc.player.getY() : 0);
        double sz = entity != null ? entity.getZ() : (mc.player != null ? mc.player.getZ() : 0);

        SoundEvent ev = switch (payload.eventType()) {
            case ENGINE_START -> ModSounds.ENGINE_START;
            case EXHAUST_POP -> ModSounds.EXHAUST_POP;
            case GEAR_SHIFT -> ModSounds.GEAR_SHIFT;
            case BRAKE_SQUEAL -> ModSounds.BRAKE_SQUEAL;
            case SUSPENSION_LAND -> ModSounds.SUSPENSION_LAND;
            case CRASH_THUD -> ModSounds.CRASH_THUD;
            case WRENCH_TUNE -> ModSounds.WRENCH_TUNE;
            case START_BEEP -> ModSounds.START_BEEP;
            case START_GO -> ModSounds.START_GO;
            case LAP_COMPLETE -> ModSounds.LAP_COMPLETE;
            case BEST_LAP -> ModSounds.BEST_LAP;
        };

        boolean uiFeedback = payload.eventType() == ModNetworking.VehicleSoundEventType.START_BEEP
                || payload.eventType() == ModNetworking.VehicleSoundEventType.START_GO
                || payload.eventType() == ModNetworking.VehicleSoundEventType.LAP_COMPLETE
                || payload.eventType() == ModNetworking.VehicleSoundEventType.BEST_LAP;

        if (uiFeedback) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ev, 1.0f, Math.clamp(payload.intensity(), 0.25f, 1.0f)));
        } else {
            float pitch = 0.92f + mc.level.getRandom().nextFloat() * 0.16f;
            float vol = Math.clamp(payload.intensity(), 0.15f, 1.4f);
            mc.getSoundManager().play(new SimpleSoundInstance(
                    ev, SoundSource.NEUTRAL, vol, pitch, SoundInstance.createUnseededRandom(), sx, sy, sz));
        }
    }

    private static final class EngineLayerLoop extends AbstractTickableSoundInstance {
        private final AbstractRacingVehicleEntity vehicle;
        private final LayerKind kind;
        private final boolean initialTwoStroke;

        EngineLayerLoop(AbstractRacingVehicleEntity vehicle, SoundEvent sound, LayerKind kind) {
            super(sound, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
            this.vehicle = vehicle;
            this.kind = kind;
            this.initialTwoStroke = vehicle.getVehicleStats().isTwoStroke();
            this.looping = true;
            this.delay = 0;
            this.volume = 0.01f;
            this.pitch = 1.0f;
            this.x = vehicle.getX();
            this.y = vehicle.getY();
            this.z = vehicle.getZ();
        }

        @Override
        public void tick() {
            if (vehicle.isRemoved() || !vehicle.isEngineRunning() || vehicle.getVehicleStats().isTwoStroke() != initialTwoStroke) {
                this.stop();
                return;
            }
            this.x = vehicle.getX();
            this.y = vehicle.getY();
            this.z = vehicle.getZ();

            VehicleStats stats = vehicle.getVehicleStats();
            float normRpm = Mth.clamp((vehicle.getRpm() - stats.idleRpm()) / Math.max(1f, stats.redlineRpm() - stats.idleRpm()), 0f, 1f);
            float baseVol = 0.42f * stats.exhaustVolumeMult();

            switch (kind) {
                case IDLE -> {
                    float w = Mth.clamp(1.0f - normRpm * 2.2f, 0.02f, 1.0f);
                    this.volume = baseVol * w;
                    this.pitch = 0.85f + normRpm * 0.65f;
                }
                case MID -> {
                    float w = 1.0f - Math.abs(normRpm - 0.48f) * 2.1f;
                    this.volume = baseVol * Mth.clamp(w, 0.02f, 1.0f);
                    this.pitch = 0.68f + normRpm * 0.82f;
                }
                case HIGH -> {
                    float w = Mth.clamp((normRpm - 0.36f) * 1.65f, 0.02f, 1.0f);
                    this.volume = baseVol * w * 1.12f;
                    this.pitch = 0.62f + normRpm * 0.96f;
                }
            }
        }
    }

    private static final class TireSlipLoop extends AbstractTickableSoundInstance {
        private final AbstractRacingVehicleEntity vehicle;
        private final boolean offroadLoop;

        TireSlipLoop(AbstractRacingVehicleEntity vehicle, SoundEvent sound, boolean offroadLoop) {
            super(sound, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
            this.vehicle = vehicle;
            this.offroadLoop = offroadLoop;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.001f;
            this.pitch = 1.0f;
        }

        @Override
        public void tick() {
            if (vehicle.isRemoved() || !vehicle.isEngineRunning()) {
                this.stop();
                return;
            }
            this.x = vehicle.getX();
            this.y = vehicle.getY();
            this.z = vehicle.getZ();

            SurfaceType surf = vehicle.getSurfaceType();
            boolean matchesSurface = (surf.offroad == offroadLoop);
            float slip = vehicle.getSlipRatio();
            float speed = vehicle.getSpeedKmh();

            if (!vehicle.onGround() || !matchesSurface || speed < 14f || (slip < 0.16f && !offroadLoop)) {
                this.volume = 0.001f;
            } else {
                float intensity = offroadLoop
                        ? Mth.clamp((speed - 15f) / 70f + slip * 0.6f, 0.05f, 0.75f)
                        : Mth.clamp((slip - 0.14f) * 1.35f * (speed / 70f), 0.04f, 0.85f);
                this.volume = intensity;
                this.pitch = 0.88f + Mth.clamp(speed / 130f, 0f, 0.35f);
            }
        }
    }
}
