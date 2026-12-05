package com.miniracer.config;

/**
 * Modular part definitions for Go-Karts. Every tier meaningfully changes mass,
 * stiffness, engine torque curve, sound profile, grip, braking, aero, or gearing.
 */
public final class KartParts {
    private KartParts() {}

    public enum ChassisType {
        STEEL_STANDARD("steel_standard", "Stahl-Standardrahmen", 42.0f, 1.00f, 1.00f, 0.0f),
        CHROMOLY_LIGHT("chromoly_light", "Chromoly Leichtbau", 33.5f, 1.08f, 1.05f, 0.02f),
        CARBON_PRO("carbon_pro", "Carbon Pro Monocoque", 26.5f, 1.15f, 1.10f, 0.04f),
        DRIFT_SPEC("drift_spec", "Drift-Spec Rohrrahmen", 36.0f, 0.96f, 0.94f, 0.24f);

        public final String id;
        public final String displayName;
        public final float massKg;
        public final float responseMult;
        public final float stabilityMult;
        public final float driftBonus;

        ChassisType(String id, String displayName, float massKg, float responseMult, float stabilityMult, float driftBonus) {
            this.id = id;
            this.displayName = displayName;
            this.massKg = massKg;
            this.responseMult = responseMult;
            this.stabilityMult = stabilityMult;
            this.driftBonus = driftBonus;
        }
    }

    public enum EngineType {
        FOUR_STROKE_200CC("200cc_4t", "200cc 4-Takt (Rental)", 9.0f, 16.5f, 1600f, 6500f, 2600f, false, 14.5f, 0.27f),
        FOUR_STROKE_270CC("270cc_4t", "270cc 4-Takt (Sport)", 13.5f, 23.0f, 1650f, 7000f, 2800f, false, 17.5f, 0.34f),
        TWO_STROKE_125CC_ROTAX("125cc_2t_rotax", "125cc 2-Takt Rotax Max", 30.0f, 21.0f, 3200f, 13800f, 8200f, true, 16.0f, 0.45f),
        TWO_STROKE_125CC_KZ_SHIFTER("125cc_2t_kz", "125cc 2-Takt KZ Shifter", 46.0f, 26.5f, 3400f, 14800f, 9200f, true, 19.5f, 0.56f);

        public final String id;
        public final String displayName;
        public final float peakHp;
        public final float peakTorqueNm;
        public final float idleRpm;
        public final float redlineRpm;
        public final float powerbandStartRpm;
        public final boolean twoStroke;
        public final float massKg;
        public final float baseTopSpeedFactor;

        EngineType(String id, String displayName, float peakHp, float peakTorqueNm, float idleRpm, float redlineRpm,
                   float powerbandStartRpm, boolean twoStroke, float massKg, float baseTopSpeedFactor) {
            this.id = id;
            this.displayName = displayName;
            this.peakHp = peakHp;
            this.peakTorqueNm = peakTorqueNm;
            this.idleRpm = idleRpm;
            this.redlineRpm = redlineRpm;
            this.powerbandStartRpm = powerbandStartRpm;
            this.twoStroke = twoStroke;
            this.massKg = massKg;
            this.baseTopSpeedFactor = baseTopSpeedFactor;
        }
    }

    public enum TireType {
        SLICK_HARD("slick_hard", "Slick Hart (Langlebig)", 1.00f, 0.48f, 0.58f, 0.05f),
        SLICK_MEDIUM("slick_medium", "Slick Medium (Allround)", 1.15f, 0.52f, 0.62f, 0.03f),
        SLICK_SOFT("slick_soft", "Slick Weich (Qualifying)", 1.32f, 0.50f, 0.64f, 0.00f),
        RAIN_WET("rain_wet", "Regenreifen (Allwetter)", 1.06f, 0.78f, 1.28f, 0.04f),
        DRIFT_COMPOUND("drift_compound", "Drift-Compound Hartplastik", 0.78f, 0.55f, 0.65f, 0.34f);

        public final String id;
        public final String displayName;
        public final float dryGripMult;
        public final float offroadGripMult;
        public final float wetGripMult;
        public final float driftSlipBias;

        TireType(String id, String displayName, float dryGripMult, float offroadGripMult, float wetGripMult, float driftSlipBias) {
            this.id = id;
            this.displayName = displayName;
            this.dryGripMult = dryGripMult;
            this.offroadGripMult = offroadGripMult;
            this.wetGripMult = wetGripMult;
            this.driftSlipBias = driftSlipBias;
        }
    }

    public enum BrakeType {
        MECHANICAL_REAR("mech_rear", "Mechanische Hinterradbremse", 0.78f, 1.8f),
        HYDRAULIC_VENTED("hyd_vented", "Hydraulische Innenbelueftet", 1.05f, 2.4f),
        DUAL_RACE_DISC("dual_race", "Dual-Rennscheiben Keramik", 1.30f, 2.9f);

        public final String id;
        public final String displayName;
        public final float brakingMult;
        public final float massKg;

        BrakeType(String id, String displayName, float brakingMult, float massKg) {
            this.id = id;
            this.displayName = displayName;
            this.brakingMult = brakingMult;
            this.massKg = massKg;
        }
    }

    public enum ExhaustType {
        STOCK_MUFFLER("stock", "Serien-Schalldaempfer", 1.00f, 0.85f, 3.5f),
        SPORT_PIPE("sport", "Sport-Resonanzrohr", 1.07f, 1.15f, 2.8f),
        RACE_EXPANSION("race_expansion", "Titan Renn-Expansionskammer", 1.14f, 1.42f, 2.1f);

        public final String id;
        public final String displayName;
        public final float powerMult;
        public final float volumeMult;
        public final float massKg;

        ExhaustType(String id, String displayName, float powerMult, float volumeMult, float massKg) {
            this.id = id;
            this.displayName = displayName;
            this.powerMult = powerMult;
            this.volumeMult = volumeMult;
            this.massKg = massKg;
        }
    }

    public enum BodyworkType {
        CLASSIC_NAKED("naked", "Klassik Ohne Seitenkaesten", 0.02f, 1.00f, 3.0f),
        SPORT_SIDEPODS("sidepods", "Sport Seitenkaesten + Nassau", 0.09f, 1.04f, 6.2f),
        PRO_AERO_WING("pro_aero", "Pro Aero-Bodykit + Heckfluegel", 0.22f, 1.09f, 7.8f);

        public final String id;
        public final String displayName;
        public final float downforce;
        public final float aeroEfficiency;
        public final float massKg;

        BodyworkType(String id, String displayName, float downforce, float aeroEfficiency, float massKg) {
            this.id = id;
            this.displayName = displayName;
            this.downforce = downforce;
            this.aeroEfficiency = aeroEfficiency;
            this.massKg = massKg;
        }
    }

    public enum DrivetrainType {
        RATIO_SHORT("short", "Kurze Uebersetzung (Sprint)", 1, 1.18f, 0.90f),
        RATIO_BALANCED("balanced", "Ausgewogene Uebersetzung", 1, 1.00f, 1.00f),
        RATIO_LONG("long", "Lange Uebersetzung (Topspeed)", 1, 0.88f, 1.12f),
        SEQUENTIAL_6SPEED("seq_6speed", "6-Gang Sequentiell (Schaltkart)", 6, 1.12f, 1.16f);

        public final String id;
        public final String displayName;
        public final int gearCount;
        public final float accelMult;
        public final float topSpeedMult;

        DrivetrainType(String id, String displayName, int gearCount, float accelMult, float topSpeedMult) {
            this.id = id;
            this.displayName = displayName;
            this.gearCount = gearCount;
            this.accelMult = accelMult;
            this.topSpeedMult = topSpeedMult;
        }
    }
}
