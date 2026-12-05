package com.miniracer.entity;

import com.google.gson.JsonParser;
import com.miniracer.config.VehicleConfig;
import com.miniracer.config.VehicleStats;
import com.miniracer.config.VehicleType;
import com.miniracer.item.RacingWrenchItem;
import com.miniracer.network.ModNetworking;
import com.miniracer.physics.SurfaceType;
import com.miniracer.physics.VehicleInput;
import com.miniracer.physics.VehiclePhysicsEngine;
import com.miniracer.physics.VehiclePhysicsState;
import com.miniracer.registry.ModBlocks;
import com.miniracer.registry.ModDataComponents;
import com.miniracer.registry.ModItems;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Base entity for Kart and Pitbike handling modular config sync, realistic physics,
 * smooth interpolation, particles, sound events, and wrench/pickup interactions.
 */
public abstract class AbstractRacingVehicleEntity extends Entity {
    private static final EntityDataAccessor<String> DATA_CONFIG = SynchedEntityData.defineId(AbstractRacingVehicleEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> DATA_RPM = SynchedEntityData.defineId(AbstractRacingVehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_GEAR = SynchedEntityData.defineId(AbstractRacingVehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SPEED_KMH = SynchedEntityData.defineId(AbstractRacingVehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_STEER = SynchedEntityData.defineId(AbstractRacingVehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LEAN = SynchedEntityData.defineId(AbstractRacingVehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_WHEELIE = SynchedEntityData.defineId(AbstractRacingVehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_FRONT_SUSP = SynchedEntityData.defineId(AbstractRacingVehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_REAR_SUSP = SynchedEntityData.defineId(AbstractRacingVehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_TIRE_TEMP = SynchedEntityData.defineId(AbstractRacingVehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_SLIP = SynchedEntityData.defineId(AbstractRacingVehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_SURFACE = SynchedEntityData.defineId(AbstractRacingVehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FLAGS = SynchedEntityData.defineId(AbstractRacingVehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_WHEEL_SPIN = SynchedEntityData.defineId(AbstractRacingVehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_FORWARD_SPEED = SynchedEntityData.defineId(AbstractRacingVehicleEntity.class, EntityDataSerializers.FLOAT);

    private VehicleConfig cachedConfig;
    private String lastConfigString = "";
    private VehicleStats cachedStats;

    protected final VehiclePhysicsState physics = new VehiclePhysicsState();
    private VehicleInput pendingInput = VehicleInput.IDLE;
    private int inputTimeoutTicks = 0;
    private int damageAccumulator = 0;
    private int hornCooldown = 0;
    private int starterSoundCooldown = 0;

    @FunctionalInterface
    public interface TelemetrySyncCallback {
        void send(ModNetworking.VehicleTelemetrySyncPayload payload);
    }

    public static TelemetrySyncCallback clientTelemetryHook = null;

    // Client-side smoothed telemetry for renderers
    public float prevLeanDeg = 0f;
    public float prevWheelieDeg = 0f;
    public float prevSteer = 0f;
    public float prevWheelSpinDeg = 0f;
    public float prevFrontSusp = 0f;
    public float prevRearSusp = 0f;

    protected AbstractRacingVehicleEntity(EntityType<?> type, Level level, VehicleType vehicleType) {
        super(type, level);
        this.blocksBuilding = true;
        this.cachedConfig = VehicleConfig.defaultFor(vehicleType);
        this.cachedStats = VehicleStats.compute(this.cachedConfig);
        this.physics.reset(this.cachedStats.idleRpm(), this.getYRot());
    }

    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return LinearInterpolationHandler.create(this, 2);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        VehicleConfig def = VehicleConfig.defaultFor(defaultVehicleType());
        String encoded = encodeConfig(def);
        builder.define(DATA_CONFIG, encoded);
        builder.define(DATA_RPM, 1600f);
        builder.define(DATA_GEAR, 1);
        builder.define(DATA_SPEED_KMH, 0f);
        builder.define(DATA_STEER, 0f);
        builder.define(DATA_LEAN, 0f);
        builder.define(DATA_WHEELIE, 0f);
        builder.define(DATA_FRONT_SUSP, 0f);
        builder.define(DATA_REAR_SUSP, 0f);
        builder.define(DATA_TIRE_TEMP, 35f);
        builder.define(DATA_SLIP, 0f);
        builder.define(DATA_SURFACE, SurfaceType.DEFAULT.ordinal());
        builder.define(DATA_FLAGS, 0);
        builder.define(DATA_WHEEL_SPIN, 0f);
        builder.define(DATA_FORWARD_SPEED, 0f);
    }

    protected abstract VehicleType defaultVehicleType();

    public VehicleConfig getVehicleConfig() {
        String raw = this.entityData.get(DATA_CONFIG);
        if (!raw.equals(lastConfigString)) {
            lastConfigString = raw;
            cachedConfig = decodeConfig(raw, defaultVehicleType());
            cachedStats = VehicleStats.compute(cachedConfig);
        }
        return cachedConfig;
    }

    public VehicleStats getVehicleStats() {
        getVehicleConfig();
        return cachedStats;
    }

    public void setVehicleConfig(VehicleConfig cfg) {
        VehicleConfig clean = cfg.sanitized();
        this.cachedConfig = clean;
        this.cachedStats = VehicleStats.compute(clean);
        String encoded = encodeConfig(clean);
        this.lastConfigString = encoded;
        this.entityData.set(DATA_CONFIG, encoded);
        this.setCustomName(Component.literal(clean.appearance().customName()));
        this.setCustomNameVisible(false);
    }

    private static String encodeConfig(VehicleConfig cfg) {
        return VehicleConfig.CODEC.encodeStart(JsonOps.INSTANCE, cfg)
                .result()
                .map(Object::toString)
                .orElse("{}");
    }

    private static VehicleConfig decodeConfig(String json, VehicleType fallbackType) {
        if (json == null || json.isBlank()) return VehicleConfig.defaultFor(fallbackType);
        try {
            return VehicleConfig.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json))
                    .result()
                    .orElseGet(() -> VehicleConfig.defaultFor(fallbackType))
                    .sanitized();
        } catch (Exception e) {
            return VehicleConfig.defaultFor(fallbackType);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        input.getString("vehicle_config").ifPresent(json -> setVehicleConfig(decodeConfig(json, defaultVehicleType())));
        this.physics.yawDeg = this.getYRot();
        this.physics.tireTempC = input.getFloatOr("tire_temp", 35f);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putString("vehicle_config", encodeConfig(getVehicleConfig()));
        output.putFloat("tire_temp", this.physics.tireTempC);
    }

    public void applyClientInput(VehicleInput input) {
        this.pendingInput = input.clamped();
        this.inputTimeoutTicks = 6;
    }

    @Override
    public void tick() {
        super.tick();
        if (hornCooldown > 0) hornCooldown--;
        if (starterSoundCooldown > 0) starterSoundCooldown--;
        if (damageAccumulator > 0 && tickCount % 40 == 0) damageAccumulator--;

        prevLeanDeg = getLeanAngleDeg();
        prevWheelieDeg = getWheelieAngleDeg();
        prevSteer = getSteeringAngle();
        prevWheelSpinDeg = getWheelSpinAngleDeg();
        prevFrontSusp = getFrontSuspensionComp();
        prevRearSusp = getRearSuspensionComp();

        if (this.isLocalInstanceAuthoritative()) {
            tickAuthoritativePhysics();
        } else if (this.level().isClientSide()) {
            this.getInterpolation().interpolate();
        }

        if (this.level().isClientSide()) {
            spawnClientParticles();
        }
    }

    private void tickAuthoritativePhysics() {
        VehicleConfig cfg = getVehicleConfig();
        VehicleStats stats = getVehicleStats();

        LivingEntity driver = getControllingPassenger();
        VehicleInput activeInput;
        if (driver != null && inputTimeoutTicks > 0) {
            activeInput = pendingInput;
            inputTimeoutTicks--;
            // One-shot shift pulses consumed immediately so a single key press shifts once
            if (pendingInput.gearShiftDelta() != 0) {
                pendingInput = new VehicleInput(
                        pendingInput.throttle(),
                        pendingInput.brake(),
                        pendingInput.steer(),
                        pendingInput.driftOrWheelie(),
                        0,
                        pendingInput.hornOrStarter()
                );
            }
        } else {
            activeInput = VehicleInput.IDLE;
        }

        int eventMask = 0;
        if (driver != null && activeInput.hornOrStarter() && hornCooldown == 0) {
            hornCooldown = 14;
            eventMask |= 16;
            if (!this.level().isClientSide()) {
                broadcastSoundEvent(ModNetworking.VehicleSoundEventType.ENGINE_START, 1.0f);
            }
        }

        BlockPos belowPos = BlockPos.containing(getX(), getY() - 0.12, getZ());
        BlockState belowState = this.level().getBlockState(belowPos);
        if (belowState.isAir()) {
            belowState = this.level().getBlockState(belowPos.below());
        }
        SurfaceType surface = SurfaceType.fromBlockState(belowState);

        // Pit lane cools tires slightly faster
        if (surface == SurfaceType.PIT_LANE) {
            physics.tireTempC = Math.max(32f, physics.tireTempC - 0.35f);
        }

        // Apply gravity
        if (this.isInWater()) {
            physics.vy -= 0.025;
            physics.vx *= 0.78;
            physics.vz *= 0.78;
        } else if (!this.onGround()) {
            physics.vy = Math.max(-1.6, physics.vy - 0.068);
        } else if (physics.vy < 0) {
            physics.vy = 0.0;
        }

        physics.lastVerticalSpeed = (float) physics.vy;
        physics.yawDeg = this.getYRot();

        double preSpeed = Math.hypot(physics.vx, physics.vz);
        VehiclePhysicsEngine.step(physics, activeInput, cfg, stats, surface, this.onGround());

        Vec3 motion = new Vec3(physics.vx, physics.vy, physics.vz);
        this.move(MoverType.SELF, motion);

        Vec3 actualDelta = this.getDeltaMovement();
        if (this.verticalCollision) {
            physics.vy = 0.0;
        } else {
            physics.vy = actualDelta.y;
        }

        // Collision response with walls / tire barriers
        if (this.horizontalCollision) {
            boolean hitTireBarrier = isNearTireBarrier();
            double bounce = hitTireBarrier ? 0.42 : 0.16;
            physics.vx = -physics.vx * bounce;
            physics.vz = -physics.vz * bounce;
            if (preSpeed > 0.24) {
                eventMask |= 8;
                if (!this.level().isClientSide()) {
                    broadcastSoundEvent(ModNetworking.VehicleSoundEventType.CRASH_THUD,
                            (float) Math.min(1.0, (preSpeed - 0.20) * (hitTireBarrier ? 0.9 : 1.6)));
                }
            }
        }

        this.setYRot(physics.yawDeg);
        this.setYHeadRot(physics.yawDeg);
        this.setDeltaMovement(physics.vx, physics.vy, physics.vz);

        // Audio events from physics step
        if (physics.revLimiterPop) {
            eventMask |= 1;
            if (!this.level().isClientSide()) broadcastSoundEvent(ModNetworking.VehicleSoundEventType.EXHAUST_POP, stats.exhaustVolumeMult());
        }
        if (physics.shiftEvent) {
            eventMask |= 2;
            if (!this.level().isClientSide()) broadcastSoundEvent(ModNetworking.VehicleSoundEventType.GEAR_SHIFT, 0.9f);
        }
        if (physics.hardLandingEvent) {
            eventMask |= 4;
            if (!this.level().isClientSide()) broadcastSoundEvent(ModNetworking.VehicleSoundEventType.SUSPENSION_LAND, 1.0f);
        }

        // Update local / synced telemetry
        float speedKmh = (float) (Math.hypot(physics.vx, physics.vz) * VehicleStats.BLOCKS_PER_TICK_TO_KMH);
        int flags = 0;
        if (physics.drifting) flags |= 1;
        if (physics.wheelieActive) flags |= 2;
        if (driver != null) flags |= 4;
        if (cfg.appearance().headlightsEnabled() && driver != null) flags |= 8;

        applyTelemetryValues(
                physics.rpm, physics.gear, speedKmh, physics.steeringAngle,
                physics.leanAngleDeg, physics.wheeliePitchDeg,
                physics.frontSuspensionComp, physics.rearSuspensionComp,
                physics.tireTempC, physics.lateralSlipRatio, surface.ordinal(),
                flags, physics.wheelSpinAngleDeg, physics.forwardSpeed
        );

        if (this.level().isClientSide() && clientTelemetryHook != null) {
            clientTelemetryHook.send(new ModNetworking.VehicleTelemetrySyncPayload(
                    this.getId(),
                    physics.rpm, physics.gear, speedKmh, physics.steeringAngle,
                    physics.leanAngleDeg, physics.wheeliePitchDeg,
                    physics.frontSuspensionComp, physics.rearSuspensionComp,
                    physics.tireTempC, physics.lateralSlipRatio, surface.ordinal(),
                    flags, physics.wheelSpinAngleDeg, physics.forwardSpeed, eventMask
            ));
        }
    }

    public void applyTelemetryFromClient(ModNetworking.VehicleTelemetrySyncPayload p) {
        applyTelemetryValues(
                p.rpm(), p.gear(), p.speedKmh(), p.steer(), p.leanDeg(), p.wheelieDeg(),
                p.frontSusp(), p.rearSusp(), p.tireTemp(), p.slip(), p.surfaceOrd(),
                p.flags(), p.wheelSpin(), p.forwardSpeed()
        );
    }

    private void applyTelemetryValues(
            float rpm, int gear, float speedKmh, float steer, float leanDeg, float wheelieDeg,
            float frontSusp, float rearSusp, float tireTemp, float slip, int surfaceOrd,
            int flags, float wheelSpin, float forwardSpeed) {
        this.entityData.set(DATA_RPM, rpm);
        this.entityData.set(DATA_GEAR, gear);
        this.entityData.set(DATA_SPEED_KMH, speedKmh);
        this.entityData.set(DATA_STEER, steer);
        this.entityData.set(DATA_LEAN, leanDeg);
        this.entityData.set(DATA_WHEELIE, wheelieDeg);
        this.entityData.set(DATA_FRONT_SUSP, frontSusp);
        this.entityData.set(DATA_REAR_SUSP, rearSusp);
        this.entityData.set(DATA_TIRE_TEMP, tireTemp);
        this.entityData.set(DATA_SLIP, slip);
        this.entityData.set(DATA_SURFACE, surfaceOrd);
        this.entityData.set(DATA_FLAGS, flags);
        this.entityData.set(DATA_WHEEL_SPIN, wheelSpin);
        this.entityData.set(DATA_FORWARD_SPEED, forwardSpeed);
    }

    private boolean isNearTireBarrier() {
        AABB box = this.getBoundingBox().inflate(0.35, 0.1, 0.35);
        int minX = Mth.floor(box.minX), maxX = Mth.floor(box.maxX);
        int minY = Mth.floor(box.minY), maxY = Mth.floor(box.maxY);
        int minZ = Mth.floor(box.minZ), maxZ = Mth.floor(box.maxZ);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    pos.set(x, y, z);
                    if (this.level().getBlockState(pos).is(ModBlocks.TIRE_BARRIER)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void spawnClientParticles() {
        boolean running = isEngineRunning();
        if (!running && getSpeedKmh() < 2f) return;

        double rad = Math.toRadians(this.getYRot());
        double fwdX = -Math.sin(rad);
        double fwdZ = Math.cos(rad);
        double rightX = Math.cos(rad);
        double rightZ = Math.sin(rad);

        VehicleStats stats = getVehicleStats();
        // Exhaust puffs (stronger & smokier on 2-strokes)
        if (running && (tickCount % (stats.isTwoStroke() ? 2 : 4) == 0)) {
            double exOff = defaultVehicleType() == VehicleType.KART ? -0.78 : -0.72;
            double exSide = defaultVehicleType() == VehicleType.KART ? 0.28 : 0.14;
            double exY = defaultVehicleType() == VehicleType.KART ? 0.34 : 0.54;
            double px = getX() + fwdX * exOff + rightX * exSide;
            double py = getY() + exY;
            double pz = getZ() + fwdZ * exOff + rightZ * exSide;
            this.level().addParticle(stats.isTwoStroke() ? ParticleTypes.WHITE_SMOKE : ParticleTypes.SMOKE,
                    px, py, pz, -fwdX * 0.03, 0.02, -fwdZ * 0.03);
        }

        // Tire drift smoke or dirt roost
        SurfaceType surf = getSurfaceType();
        if (onGround() && (isDrifting() || (surf.offroad && getSpeedKmh() > 22f))) {
            double rearX = getX() - fwdX * 0.65;
            double rearZ = getZ() - fwdZ * 0.65;
            if (surf.offroad) {
                BlockState below = this.level().getBlockState(BlockPos.containing(getX(), getY() - 0.15, getZ()));
                this.level().addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, below),
                        rearX + (random.nextDouble() - 0.5) * 0.4, getY() + 0.12, rearZ + (random.nextDouble() - 0.5) * 0.4,
                        -fwdX * 0.12, 0.08 + random.nextDouble() * 0.06, -fwdZ * 0.12);
            } else {
                this.level().addParticle(ParticleTypes.CLOUD,
                        rearX + (random.nextDouble() - 0.5) * 0.5, getY() + 0.08, rearZ + (random.nextDouble() - 0.5) * 0.5,
                        0, 0.02, 0);
            }
        }
    }

    public void broadcastSoundEvent(ModNetworking.VehicleSoundEventType type, float intensity) {
        if (this.level() instanceof ServerLevel serverLevel) {
            var payload = new ModNetworking.VehicleEventPayload(this.getId(), type, intensity);
            for (ServerPlayer p : PlayerLookup.tracking(this)) {
                ModNetworking.sendToPlayer(p, payload);
            }
            if (getControllingPassenger() instanceof ServerPlayer driver && !PlayerLookup.tracking(this).contains(driver)) {
                ModNetworking.sendToPlayer(driver, payload);
            }
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() instanceof RacingWrenchItem) {
            if (!this.level().isClientSide()) {
                if (player.isShiftKeyDown()) {
                    pickUpToPlayer(player);
                } else if (player instanceof ServerPlayer serverPlayer) {
                    ModNetworking.sendToPlayer(serverPlayer, new ModNetworking.OpenVehicleConfigPayload(this.getId(), getVehicleConfig()));
                }
            }
            return InteractionResult.SUCCESS;
        }

        if (!player.isSecondaryUseActive() && canAddPassenger(player)) {
            if (!this.level().isClientSide()) {
                boolean mounted = player.startRiding(this);
                if (mounted && starterSoundCooldown == 0) {
                    starterSoundCooldown = 12;
                    broadcastSoundEvent(ModNetworking.VehicleSoundEventType.ENGINE_START, 1.0f);
                }
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    public void pickUpToPlayer(Player player) {
        if (!(this.level() instanceof ServerLevel serverLevel)) return;
        ItemStack item = createVehicleItemStack();
        if (!player.getInventory().add(item)) {
            this.spawnAtLocation(serverLevel, item);
        }
        broadcastSoundEvent(ModNetworking.VehicleSoundEventType.WRENCH_TUNE, 1.0f);
        this.ejectPassengers();
        this.discard();
    }

    public ItemStack createVehicleItemStack() {
        VehicleConfig cfg = getVehicleConfig();
        ItemStack stack = new ItemStack(cfg.type() == VehicleType.KART ? ModItems.KART : ModItems.PITBIKE);
        stack.set(ModDataComponents.VEHICLE_CONFIG, cfg);
        return stack;
    }

    @Override
    public boolean hurtClient(DamageSource source) {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (this.isRemoved()) return false;
        if (source.getEntity() instanceof Player player && player.getAbilities().instabuild) {
            this.ejectPassengers();
            this.discard();
            return true;
        }
        damageAccumulator += Math.max(8, Math.round(amount * 5));
        if (damageAccumulator >= 28) {
            this.ejectPassengers();
            this.spawnAtLocation(level, createVehicleItemStack());
            this.discard();
        }
        return true;
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean canBeCollidedWith(Entity other) {
        return true;
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        Entity first = getFirstPassenger();
        return first instanceof LivingEntity living ? living : null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty() && passenger instanceof Player;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 dir = getCollisionHorizontalEscapeVector(this.getBbWidth() * Mth.SQRT_OF_TWO, passenger.getBbWidth(), this.getYRot());
        Vec3 pos = new Vec3(this.getX() + dir.x, this.getY() + 0.5, this.getZ() + dir.z);
        if (DismountHelper.canDismountTo(this.level(), pos, passenger, Pose.STANDING)) {
            return pos;
        }
        return new Vec3(this.getX(), this.getY() + 1.1, this.getZ());
    }

    // Telemetry getters for HUD, Sounds, and Renderers
    public float getRpm() { return this.entityData.get(DATA_RPM); }
    public int getGear() { return this.entityData.get(DATA_GEAR); }
    public float getSpeedKmh() { return this.entityData.get(DATA_SPEED_KMH); }
    public float getSteeringAngle() { return this.entityData.get(DATA_STEER); }
    public float getLeanAngleDeg() { return this.entityData.get(DATA_LEAN); }
    public float getWheelieAngleDeg() { return this.entityData.get(DATA_WHEELIE); }
    public float getFrontSuspensionComp() { return this.entityData.get(DATA_FRONT_SUSP); }
    public float getRearSuspensionComp() { return this.entityData.get(DATA_REAR_SUSP); }
    public float getTireTempC() { return this.entityData.get(DATA_TIRE_TEMP); }
    public float getSlipRatio() { return this.entityData.get(DATA_SLIP); }
    public float getWheelSpinAngleDeg() { return this.entityData.get(DATA_WHEEL_SPIN); }
    public float getForwardSpeed() { return this.entityData.get(DATA_FORWARD_SPEED); }

    public SurfaceType getSurfaceType() {
        int ord = this.entityData.get(DATA_SURFACE);
        SurfaceType[] vals = SurfaceType.values();
        return vals[Math.clamp(ord, 0, vals.length - 1)];
    }

    public boolean isDrifting() { return (this.entityData.get(DATA_FLAGS) & 1) != 0; }
    public boolean isWheelieActive() { return (this.entityData.get(DATA_FLAGS) & 2) != 0; }
    public boolean isEngineRunning() { return (this.entityData.get(DATA_FLAGS) & 4) != 0; }
    public boolean areHeadlightsActive() { return (this.entityData.get(DATA_FLAGS) & 8) != 0; }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return super.getDimensions(pose);
    }
}
