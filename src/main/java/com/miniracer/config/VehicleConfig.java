package com.miniracer.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;

/**
 * Complete persistent and network-synced modular configuration for a Kart or Pitbike.
 * Slot meanings:
 *  - Kart:    0=Chassis, 1=Engine, 2=Tires, 3=Brakes, 4=Exhaust, 5=Bodywork, 6=Drivetrain
 *  - Pitbike: 0=Frame,   1=Engine, 2=Tires, 3=Suspension, 4=Brakes, 5=Exhaust, 6=Bodywork
 */
public record VehicleConfig(
        VehicleType type,
        int slot0,
        int slot1,
        int slot2,
        int slot3,
        int slot4,
        int slot5,
        int slot6,
        VehicleTuning tuning,
        VehicleAppearance appearance
) {
    public static final int SLOT_COUNT = 7;

    public static final Codec<VehicleConfig> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            VehicleType.CODEC.fieldOf("type").forGetter(VehicleConfig::type),
            Codec.INT.listOf().fieldOf("parts").forGetter(c -> List.of(c.slot0, c.slot1, c.slot2, c.slot3, c.slot4, c.slot5, c.slot6)),
            VehicleTuning.CODEC.fieldOf("tuning").forGetter(VehicleConfig::tuning),
            VehicleAppearance.CODEC.fieldOf("appearance").forGetter(VehicleConfig::appearance)
    ).apply(inst, (type, parts, tuning, appearance) -> new VehicleConfig(
            type,
            parts.size() > 0 ? parts.get(0) : 0,
            parts.size() > 1 ? parts.get(1) : 0,
            parts.size() > 2 ? parts.get(2) : 0,
            parts.size() > 3 ? parts.get(3) : 0,
            parts.size() > 4 ? parts.get(4) : 0,
            parts.size() > 5 ? parts.get(5) : 0,
            parts.size() > 6 ? parts.get(6) : 0,
            tuning,
            appearance
    ).sanitized()));

    public static final StreamCodec<RegistryFriendlyByteBuf, VehicleConfig> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public VehicleConfig decode(RegistryFriendlyByteBuf buf) {
            VehicleType type = VehicleType.STREAM_CODEC.decode(buf);
            int s0 = ByteBufCodecs.VAR_INT.decode(buf);
            int s1 = ByteBufCodecs.VAR_INT.decode(buf);
            int s2 = ByteBufCodecs.VAR_INT.decode(buf);
            int s3 = ByteBufCodecs.VAR_INT.decode(buf);
            int s4 = ByteBufCodecs.VAR_INT.decode(buf);
            int s5 = ByteBufCodecs.VAR_INT.decode(buf);
            int s6 = ByteBufCodecs.VAR_INT.decode(buf);
            VehicleTuning tuning = VehicleTuning.STREAM_CODEC.decode(buf);
            VehicleAppearance appearance = VehicleAppearance.STREAM_CODEC.decode(buf);
            return new VehicleConfig(type, s0, s1, s2, s3, s4, s5, s6, tuning, appearance).sanitized();
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, VehicleConfig c) {
            VehicleType.STREAM_CODEC.encode(buf, c.type);
            ByteBufCodecs.VAR_INT.encode(buf, c.slot0);
            ByteBufCodecs.VAR_INT.encode(buf, c.slot1);
            ByteBufCodecs.VAR_INT.encode(buf, c.slot2);
            ByteBufCodecs.VAR_INT.encode(buf, c.slot3);
            ByteBufCodecs.VAR_INT.encode(buf, c.slot4);
            ByteBufCodecs.VAR_INT.encode(buf, c.slot5);
            ByteBufCodecs.VAR_INT.encode(buf, c.slot6);
            VehicleTuning.STREAM_CODEC.encode(buf, c.tuning);
            VehicleAppearance.STREAM_CODEC.encode(buf, c.appearance);
        }
    };

    public static VehicleConfig defaultFor(VehicleType type) {
        return type == VehicleType.KART ? VehiclePresets.KART_ROTAX_PRO.config() : VehiclePresets.PITBIKE_SUPERMOTO_160.config();
    }

    public int getSlot(int index) {
        return switch (index) {
            case 0 -> slot0;
            case 1 -> slot1;
            case 2 -> slot2;
            case 3 -> slot3;
            case 4 -> slot4;
            case 5 -> slot5;
            case 6 -> slot6;
            default -> 0;
        };
    }

    public VehicleConfig withSlot(int index, int value) {
        return switch (index) {
            case 0 -> new VehicleConfig(type, value, slot1, slot2, slot3, slot4, slot5, slot6, tuning, appearance).sanitized();
            case 1 -> new VehicleConfig(type, slot0, value, slot2, slot3, slot4, slot5, slot6, tuning, appearance).sanitized();
            case 2 -> new VehicleConfig(type, slot0, slot1, value, slot3, slot4, slot5, slot6, tuning, appearance).sanitized();
            case 3 -> new VehicleConfig(type, slot0, slot1, slot2, value, slot4, slot5, slot6, tuning, appearance).sanitized();
            case 4 -> new VehicleConfig(type, slot0, slot1, slot2, slot3, value, slot5, slot6, tuning, appearance).sanitized();
            case 5 -> new VehicleConfig(type, slot0, slot1, slot2, slot3, slot4, value, slot6, tuning, appearance).sanitized();
            case 6 -> new VehicleConfig(type, slot0, slot1, slot2, slot3, slot4, slot5, value, tuning, appearance).sanitized();
            default -> this;
        };
    }

    public VehicleConfig withTuning(VehicleTuning newTuning) {
        return new VehicleConfig(type, slot0, slot1, slot2, slot3, slot4, slot5, slot6, newTuning.clamped(), appearance);
    }

    public VehicleConfig withAppearance(VehicleAppearance newAppearance) {
        return new VehicleConfig(type, slot0, slot1, slot2, slot3, slot4, slot5, slot6, tuning, newAppearance.clamped());
    }

    public VehicleConfig sanitized() {
        return new VehicleConfig(
                type,
                Math.clamp(slot0, 0, maxIndex(type, 0)),
                Math.clamp(slot1, 0, maxIndex(type, 1)),
                Math.clamp(slot2, 0, maxIndex(type, 2)),
                Math.clamp(slot3, 0, maxIndex(type, 3)),
                Math.clamp(slot4, 0, maxIndex(type, 4)),
                Math.clamp(slot5, 0, maxIndex(type, 5)),
                Math.clamp(slot6, 0, maxIndex(type, 6)),
                tuning.clamped(),
                appearance.clamped()
        );
    }

    public static int optionCount(VehicleType type, int slot) {
        if (type == VehicleType.KART) {
            return switch (slot) {
                case 0 -> KartParts.ChassisType.values().length;
                case 1 -> KartParts.EngineType.values().length;
                case 2 -> KartParts.TireType.values().length;
                case 3 -> KartParts.BrakeType.values().length;
                case 4 -> KartParts.ExhaustType.values().length;
                case 5 -> KartParts.BodyworkType.values().length;
                case 6 -> KartParts.DrivetrainType.values().length;
                default -> 1;
            };
        } else {
            return switch (slot) {
                case 0 -> PitbikeParts.FrameType.values().length;
                case 1 -> PitbikeParts.EngineType.values().length;
                case 2 -> PitbikeParts.TireType.values().length;
                case 3 -> PitbikeParts.SuspensionType.values().length;
                case 4 -> PitbikeParts.BrakeType.values().length;
                case 5 -> PitbikeParts.ExhaustType.values().length;
                case 6 -> PitbikeParts.BodyworkType.values().length;
                default -> 1;
            };
        }
    }

    public static int maxIndex(VehicleType type, int slot) {
        return optionCount(type, slot) - 1;
    }

    // Typed Kart accessors
    public KartParts.ChassisType kartChassis() { return KartParts.ChassisType.values()[Math.clamp(slot0, 0, KartParts.ChassisType.values().length - 1)]; }
    public KartParts.EngineType kartEngine() { return KartParts.EngineType.values()[Math.clamp(slot1, 0, KartParts.EngineType.values().length - 1)]; }
    public KartParts.TireType kartTires() { return KartParts.TireType.values()[Math.clamp(slot2, 0, KartParts.TireType.values().length - 1)]; }
    public KartParts.BrakeType kartBrakes() { return KartParts.BrakeType.values()[Math.clamp(slot3, 0, KartParts.BrakeType.values().length - 1)]; }
    public KartParts.ExhaustType kartExhaust() { return KartParts.ExhaustType.values()[Math.clamp(slot4, 0, KartParts.ExhaustType.values().length - 1)]; }
    public KartParts.BodyworkType kartBodywork() { return KartParts.BodyworkType.values()[Math.clamp(slot5, 0, KartParts.BodyworkType.values().length - 1)]; }
    public KartParts.DrivetrainType kartDrivetrain() { return KartParts.DrivetrainType.values()[Math.clamp(slot6, 0, KartParts.DrivetrainType.values().length - 1)]; }

    // Typed Pitbike accessors
    public PitbikeParts.FrameType pitbikeFrame() { return PitbikeParts.FrameType.values()[Math.clamp(slot0, 0, PitbikeParts.FrameType.values().length - 1)]; }
    public PitbikeParts.EngineType pitbikeEngine() { return PitbikeParts.EngineType.values()[Math.clamp(slot1, 0, PitbikeParts.EngineType.values().length - 1)]; }
    public PitbikeParts.TireType pitbikeTires() { return PitbikeParts.TireType.values()[Math.clamp(slot2, 0, PitbikeParts.TireType.values().length - 1)]; }
    public PitbikeParts.SuspensionType pitbikeSuspension() { return PitbikeParts.SuspensionType.values()[Math.clamp(slot3, 0, PitbikeParts.SuspensionType.values().length - 1)]; }
    public PitbikeParts.BrakeType pitbikeBrakes() { return PitbikeParts.BrakeType.values()[Math.clamp(slot4, 0, PitbikeParts.BrakeType.values().length - 1)]; }
    public PitbikeParts.ExhaustType pitbikeExhaust() { return PitbikeParts.ExhaustType.values()[Math.clamp(slot5, 0, PitbikeParts.ExhaustType.values().length - 1)]; }
    public PitbikeParts.BodyworkType pitbikeBodywork() { return PitbikeParts.BodyworkType.values()[Math.clamp(slot6, 0, PitbikeParts.BodyworkType.values().length - 1)]; }

    public static String slotLabel(VehicleType type, int slot) {
        if (type == VehicleType.KART) {
            return switch (slot) {
                case 0 -> "Chassis";
                case 1 -> "Motor";
                case 2 -> "Reifen";
                case 3 -> "Bremsen";
                case 4 -> "Auspuff";
                case 5 -> "Verkleidung / Aero";
                case 6 -> "Antrieb / Getriebe";
                default -> "";
            };
        } else {
            return switch (slot) {
                case 0 -> "Rahmen";
                case 1 -> "Motor";
                case 2 -> "Reifen";
                case 3 -> "Fahrwerk";
                case 4 -> "Bremsen";
                case 5 -> "Auspuff";
                case 6 -> "Plastics / Kit";
                default -> "";
            };
        }
    }

    public static String partDisplayName(VehicleType type, int slot, int index) {
        int clamped = Math.clamp(index, 0, maxIndex(type, slot));
        if (type == VehicleType.KART) {
            return switch (slot) {
                case 0 -> KartParts.ChassisType.values()[clamped].displayName;
                case 1 -> KartParts.EngineType.values()[clamped].displayName;
                case 2 -> KartParts.TireType.values()[clamped].displayName;
                case 3 -> KartParts.BrakeType.values()[clamped].displayName;
                case 4 -> KartParts.ExhaustType.values()[clamped].displayName;
                case 5 -> KartParts.BodyworkType.values()[clamped].displayName;
                case 6 -> KartParts.DrivetrainType.values()[clamped].displayName;
                default -> "";
            };
        } else {
            return switch (slot) {
                case 0 -> PitbikeParts.FrameType.values()[clamped].displayName;
                case 1 -> PitbikeParts.EngineType.values()[clamped].displayName;
                case 2 -> PitbikeParts.TireType.values()[clamped].displayName;
                case 3 -> PitbikeParts.SuspensionType.values()[clamped].displayName;
                case 4 -> PitbikeParts.BrakeType.values()[clamped].displayName;
                case 5 -> PitbikeParts.ExhaustType.values()[clamped].displayName;
                case 6 -> PitbikeParts.BodyworkType.values()[clamped].displayName;
                default -> "";
            };
        }
    }
}
