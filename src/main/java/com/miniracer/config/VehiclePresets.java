package com.miniracer.config;

import java.util.List;

/**
 * Curated ready-to-race Kart and Pitbike presets.
 */
public final class VehiclePresets {
    private VehiclePresets() {}

    public record Preset(String id, String displayName, String description, VehicleConfig config) {}

    public static final Preset KART_RENTAL_200 = new Preset(
            "kart_rental_200",
            "Rental 200cc Indoor",
            "Gutmuetiges Indoor-Leihkart mit 4-Takt-Motor und Allround-Slicks.",
            new VehicleConfig(
                    VehicleType.KART,
                    KartParts.ChassisType.STEEL_STANDARD.ordinal(),
                    KartParts.EngineType.FOUR_STROKE_200CC.ordinal(),
                    KartParts.TireType.SLICK_HARD.ordinal(),
                    KartParts.BrakeType.MECHANICAL_REAR.ordinal(),
                    KartParts.ExhaustType.STOCK_MUFFLER.ordinal(),
                    KartParts.BodyworkType.SPORT_SIDEPODS.ordinal(),
                    KartParts.DrivetrainType.RATIO_BALANCED.ordinal(),
                    new VehicleTuning(60, 30, 22, 55, 15, 45, 0, true),
                    new VehicleAppearance(0x1E88E5, 0xFFFFFF, 0x26292E, 12, true, false, "Rental 200cc")
            )
    );

    public static final Preset KART_ROTAX_PRO = new Preset(
            "kart_rotax_pro",
            "Rotax Max 125cc Pro",
            "Biegefreudiges 2-Takt-Rennkart mit direkter Lenkung und hoher Kurvengeschwindigkeit.",
            new VehicleConfig(
                    VehicleType.KART,
                    KartParts.ChassisType.CHROMOLY_LIGHT.ordinal(),
                    KartParts.EngineType.TWO_STROKE_125CC_ROTAX.ordinal(),
                    KartParts.TireType.SLICK_MEDIUM.ordinal(),
                    KartParts.BrakeType.HYDRAULIC_VENTED.ordinal(),
                    KartParts.ExhaustType.SPORT_PIPE.ordinal(),
                    KartParts.BodyworkType.SPORT_SIDEPODS.ordinal(),
                    KartParts.DrivetrainType.RATIO_BALANCED.ordinal(),
                    new VehicleTuning(72, 38, 25, 68, 14, 52, 0, true),
                    new VehicleAppearance(0xE53935, 0xF5F5F5, 0x1F2227, 7, true, false, "Rotax 125 Pro")
            )
    );

    public static final Preset KART_KZ_SHIFTER = new Preset(
            "kart_kz_shifter",
            "KZ2 125cc 6-Gang Shifter",
            "Brutales 46-PS Schaltkart mit 6-Gang-Getriebe, Keramikbremsen und Aero-Heckfluegel.",
            new VehicleConfig(
                    VehicleType.KART,
                    KartParts.ChassisType.CARBON_PRO.ordinal(),
                    KartParts.EngineType.TWO_STROKE_125CC_KZ_SHIFTER.ordinal(),
                    KartParts.TireType.SLICK_SOFT.ordinal(),
                    KartParts.BrakeType.DUAL_RACE_DISC.ordinal(),
                    KartParts.ExhaustType.RACE_EXPANSION.ordinal(),
                    KartParts.BodyworkType.PRO_AERO_WING.ordinal(),
                    KartParts.DrivetrainType.SEQUENTIAL_6SPEED.ordinal(),
                    new VehicleTuning(86, 48, 18, 76, 13, 62, 0, false),
                    new VehicleAppearance(0x111317, 0x00E676, 0xD4AF37, 1, true, true, "KZ2 Shifter")
            )
    );

    public static final Preset KART_DRIFT_SPEC = new Preset(
            "kart_drift_spec",
            "Drift-Spec 270cc",
            "Abgestimmt auf lange, kontrollierte Querfahrten mit Hartplastik-Driftreifen.",
            new VehicleConfig(
                    VehicleType.KART,
                    KartParts.ChassisType.DRIFT_SPEC.ordinal(),
                    KartParts.EngineType.FOUR_STROKE_270CC.ordinal(),
                    KartParts.TireType.DRIFT_COMPOUND.ordinal(),
                    KartParts.BrakeType.HYDRAULIC_VENTED.ordinal(),
                    KartParts.ExhaustType.SPORT_PIPE.ordinal(),
                    KartParts.BodyworkType.CLASSIC_NAKED.ordinal(),
                    KartParts.DrivetrainType.RATIO_SHORT.ordinal(),
                    new VehicleTuning(55, 18, 86, 78, 20, 38, 0, true),
                    new VehicleAppearance(0xAA00FF, 0x00E5FF, 0xFFFFFF, 88, true, true, "Drift Kart 270")
            )
    );

    public static final Preset PITBIKE_125_STOCK = new Preset(
            "pitbike_125_stock",
            "125cc Pitbike Classic",
            "Leichtes Einsteiger-Pitbike mit gutmuetiger 4-Takt-Leistungsentfaltung.",
            new VehicleConfig(
                    VehicleType.PITBIKE,
                    PitbikeParts.FrameType.STEEL_CRADLE.ordinal(),
                    PitbikeParts.EngineType.FOUR_STROKE_125CC.ordinal(),
                    PitbikeParts.TireType.DUAL_SPORT.ordinal(),
                    PitbikeParts.SuspensionType.STANDARD_FORK.ordinal(),
                    PitbikeParts.BrakeType.STANDARD_DISC.ordinal(),
                    PitbikeParts.ExhaustType.STOCK_SILENCER.ordinal(),
                    PitbikeParts.BodyworkType.CRF50_CLASSIC.ordinal(),
                    new VehicleTuning(46, 54, 24, 54, 16, 46, 45, true),
                    new VehicleAppearance(0xD32F2F, 0xFFFFFF, 0xA0A5AD, 24, true, false, "Pitbike 125")
            )
    );

    public static final Preset PITBIKE_SUPERMOTO_160 = new Preset(
            "pitbike_supermoto_160",
            "160cc Supermoto Racer",
            "Scharfes Asphalt- & Indoor-Pitbike mit 4-Ventil-Motor, Slicks und USD-Gabel.",
            new VehicleConfig(
                    VehicleType.PITBIKE,
                    PitbikeParts.FrameType.ALU_TWIN_SPAR.ordinal(),
                    PitbikeParts.EngineType.FOUR_STROKE_160CC_4V.ordinal(),
                    PitbikeParts.TireType.SUPERMOTO_SLICK.ordinal(),
                    PitbikeParts.SuspensionType.USD_NITRO_SHOCK.ordinal(),
                    PitbikeParts.BrakeType.WAVE_OVERSIZED.ordinal(),
                    PitbikeParts.ExhaustType.BIG_BORE_SHORTY.ordinal(),
                    PitbikeParts.BodyworkType.SUPERMOTO_KIT.ordinal(),
                    new VehicleTuning(72, 64, 20, 66, 15, 52, 65, true),
                    new VehicleAppearance(0xFF6D00, 0x1A1D24, 0x1A1D24, 46, true, false, "Supermoto 160")
            )
    );

    public static final Preset PITBIKE_190_RACE = new Preset(
            "pitbike_190_race",
            "190cc Daytona Factory SM",
            "Maximale 4-Takt-Power mit CNC-Rahmen, Ohlins-Fahrwerk und Radial-Bremse.",
            new VehicleConfig(
                    VehicleType.PITBIKE,
                    PitbikeParts.FrameType.CNC_PRO_RACE.ordinal(),
                    PitbikeParts.EngineType.FOUR_STROKE_190CC_RACE.ordinal(),
                    PitbikeParts.TireType.SUPERMOTO_SLICK.ordinal(),
                    PitbikeParts.SuspensionType.PRO_RACE_SUSPENSION.ordinal(),
                    PitbikeParts.BrakeType.RADIAL_RACE.ordinal(),
                    PitbikeParts.ExhaustType.TITANIUM_RACE.ordinal(),
                    PitbikeParts.BodyworkType.SUPERMOTO_KIT.ordinal(),
                    new VehicleTuning(78, 68, 22, 72, 14, 60, 75, false),
                    new VehicleAppearance(0x00B0FF, 0x101318, 0xFFD600, 99, true, true, "Daytona 190")
            )
    );

    public static final Preset PITBIKE_85_MX_DIRT = new Preset(
            "pitbike_85_mx",
            "85cc 2-Takt MX Dirt",
            "Bissiger 2-Takt-Crosser fuer die Outdoor-Dirt-Strecke mit Spruengen und Whoops.",
            new VehicleConfig(
                    VehicleType.PITBIKE,
                    PitbikeParts.FrameType.ALU_TWIN_SPAR.ordinal(),
                    PitbikeParts.EngineType.TWO_STROKE_85CC_MX.ordinal(),
                    PitbikeParts.TireType.MX_KNOBBY.ordinal(),
                    PitbikeParts.SuspensionType.PRO_RACE_SUSPENSION.ordinal(),
                    PitbikeParts.BrakeType.WAVE_OVERSIZED.ordinal(),
                    PitbikeParts.ExhaustType.TITANIUM_RACE.ordinal(),
                    PitbikeParts.BodyworkType.MODERN_MX.ordinal(),
                    new VehicleTuning(32, 50, 38, 62, 12, 40, 82, true),
                    new VehicleAppearance(0x00E676, 0x181A1F, 0x181A1F, 85, true, false, "MX 85cc 2T")
            )
    );

    public static final List<Preset> KART_PRESETS = List.of(
            KART_RENTAL_200, KART_ROTAX_PRO, KART_KZ_SHIFTER, KART_DRIFT_SPEC
    );

    public static final List<Preset> PITBIKE_PRESETS = List.of(
            PITBIKE_125_STOCK, PITBIKE_SUPERMOTO_160, PITBIKE_190_RACE, PITBIKE_85_MX_DIRT
    );

    public static List<Preset> presetsFor(VehicleType type) {
        return type == VehicleType.KART ? KART_PRESETS : PITBIKE_PRESETS;
    }

    public static Preset byId(String id) {
        for (Preset p : KART_PRESETS) if (p.id().equalsIgnoreCase(id)) return p;
        for (Preset p : PITBIKE_PRESETS) if (p.id().equalsIgnoreCase(id)) return p;
        return null;
    }
}
