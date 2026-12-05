package com.miniracer.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Fine-grained live tuning parameters editable in the Configurator or Workbench.
 */
public record VehicleTuning(
        int suspensionStiffness, // 0..100 (soft offroad .. stiff track)
        int brakeBias,           // 0..100 (0 rear .. 100 front)
        int diffDriftBalance,    // 0..100 (0 maximum grip .. 100 loose drift)
        int steeringSensitivity, // 0..100 (calm .. razor-sharp)
        int tirePressurePsi,     // 8..24 PSI
        int sprocketRatio,       // 0..100 (0 short accel .. 100 long top speed)
        int wheelieSensitivity,  // 0..100 (pitbike wheelie eagerness)
        boolean autoShift        // automatic vs manual sequential shifting
) {
    public static final VehicleTuning DEFAULT_KART = new VehicleTuning(65, 35, 30, 62, 14, 50, 20, true);
    public static final VehicleTuning DEFAULT_PITBIKE = new VehicleTuning(50, 58, 25, 58, 16, 48, 60, true);

    public static final Codec<VehicleTuning> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.INT.fieldOf("suspension_stiffness").forGetter(VehicleTuning::suspensionStiffness),
            Codec.INT.fieldOf("brake_bias").forGetter(VehicleTuning::brakeBias),
            Codec.INT.fieldOf("diff_drift_balance").forGetter(VehicleTuning::diffDriftBalance),
            Codec.INT.fieldOf("steering_sensitivity").forGetter(VehicleTuning::steeringSensitivity),
            Codec.INT.fieldOf("tire_pressure_psi").forGetter(VehicleTuning::tirePressurePsi),
            Codec.INT.fieldOf("sprocket_ratio").forGetter(VehicleTuning::sprocketRatio),
            Codec.INT.fieldOf("wheelie_sensitivity").forGetter(VehicleTuning::wheelieSensitivity),
            Codec.BOOL.fieldOf("auto_shift").forGetter(VehicleTuning::autoShift)
    ).apply(inst, VehicleTuning::new));

    public static final StreamCodec<ByteBuf, VehicleTuning> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, VehicleTuning::suspensionStiffness,
            ByteBufCodecs.VAR_INT, VehicleTuning::brakeBias,
            ByteBufCodecs.VAR_INT, VehicleTuning::diffDriftBalance,
            ByteBufCodecs.VAR_INT, VehicleTuning::steeringSensitivity,
            ByteBufCodecs.VAR_INT, VehicleTuning::tirePressurePsi,
            ByteBufCodecs.VAR_INT, VehicleTuning::sprocketRatio,
            ByteBufCodecs.VAR_INT, VehicleTuning::wheelieSensitivity,
            ByteBufCodecs.BOOL, VehicleTuning::autoShift,
            VehicleTuning::new
    );

    public VehicleTuning clamped() {
        return new VehicleTuning(
                Math.clamp(suspensionStiffness, 0, 100),
                Math.clamp(brakeBias, 0, 100),
                Math.clamp(diffDriftBalance, 0, 100),
                Math.clamp(steeringSensitivity, 0, 100),
                Math.clamp(tirePressurePsi, 8, 24),
                Math.clamp(sprocketRatio, 0, 100),
                Math.clamp(wheelieSensitivity, 0, 100),
                autoShift
        );
    }

    public VehicleTuning withSuspensionStiffness(int v) { return new VehicleTuning(v, brakeBias, diffDriftBalance, steeringSensitivity, tirePressurePsi, sprocketRatio, wheelieSensitivity, autoShift).clamped(); }
    public VehicleTuning withBrakeBias(int v) { return new VehicleTuning(suspensionStiffness, v, diffDriftBalance, steeringSensitivity, tirePressurePsi, sprocketRatio, wheelieSensitivity, autoShift).clamped(); }
    public VehicleTuning withDiffDriftBalance(int v) { return new VehicleTuning(suspensionStiffness, brakeBias, v, steeringSensitivity, tirePressurePsi, sprocketRatio, wheelieSensitivity, autoShift).clamped(); }
    public VehicleTuning withSteeringSensitivity(int v) { return new VehicleTuning(suspensionStiffness, brakeBias, diffDriftBalance, v, tirePressurePsi, sprocketRatio, wheelieSensitivity, autoShift).clamped(); }
    public VehicleTuning withTirePressurePsi(int v) { return new VehicleTuning(suspensionStiffness, brakeBias, diffDriftBalance, steeringSensitivity, v, sprocketRatio, wheelieSensitivity, autoShift).clamped(); }
    public VehicleTuning withSprocketRatio(int v) { return new VehicleTuning(suspensionStiffness, brakeBias, diffDriftBalance, steeringSensitivity, tirePressurePsi, v, wheelieSensitivity, autoShift).clamped(); }
    public VehicleTuning withWheelieSensitivity(int v) { return new VehicleTuning(suspensionStiffness, brakeBias, diffDriftBalance, steeringSensitivity, tirePressurePsi, sprocketRatio, v, autoShift).clamped(); }
    public VehicleTuning withAutoShift(boolean v) { return new VehicleTuning(suspensionStiffness, brakeBias, diffDriftBalance, steeringSensitivity, tirePressurePsi, sprocketRatio, wheelieSensitivity, v); }
}
