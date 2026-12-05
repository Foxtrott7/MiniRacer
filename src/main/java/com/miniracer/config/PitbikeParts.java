package com.miniracer.config;

/**
 * Modular part definitions for Pitbikes (Supermoto & MX Dirt).
 */
public final class PitbikeParts {
    private PitbikeParts() {}

    public enum FrameType {
        STEEL_CRADLE("steel_cradle", "Stahl-Rohrrahmen", 24.0f, 1.00f, 1.00f),
        ALU_TWIN_SPAR("alu_twin_spar", "Alu Twin-Spar Rahmen", 18.5f, 1.10f, 1.08f),
        CNC_PRO_RACE("cnc_pro_race", "CNC Werks-Rennrahmen", 15.2f, 1.18f, 1.14f);

        public final String id;
        public final String displayName;
        public final float massKg;
        public final float agilityMult;
        public final float stabilityMult;

        FrameType(String id, String displayName, float massKg, float agilityMult, float stabilityMult) {
            this.id = id;
            this.displayName = displayName;
            this.massKg = massKg;
            this.agilityMult = agilityMult;
            this.stabilityMult = stabilityMult;
        }
    }

    public enum EngineType {
        FOUR_STROKE_110CC("110cc_4t", "110cc 4-Takt (Einsteiger)", 8.5f, 9.5f, 1450f, 8800f, 3400f, false, 4, 17.0f, 0.25f),
        FOUR_STROKE_125CC("125cc_4t", "125cc 4-Takt (Standard)", 11.5f, 12.2f, 1500f, 9400f, 3800f, false, 4, 18.5f, 0.30f),
        FOUR_STROKE_140CC_OIL("140cc_4t_oil", "140cc Oelgekuehlt (YX)", 14.5f, 15.0f, 1550f, 9800f, 4100f, false, 4, 19.5f, 0.35f),
        FOUR_STROKE_160CC_4V("160cc_4t_4v", "160cc 4-Ventil (Daytona)", 19.5f, 18.5f, 1650f, 10800f, 4600f, false, 4, 21.0f, 0.42f),
        FOUR_STROKE_190CC_RACE("190cc_4t_race", "190cc 5-Gang Daytona Race", 25.5f, 22.8f, 1750f, 11400f, 5000f, false, 5, 22.5f, 0.49f),
        TWO_STROKE_85CC_MX("85cc_2t_mx", "85cc 2-Takt MX-Factory", 29.0f, 17.5f, 2600f, 13400f, 7800f, true, 6, 15.0f, 0.52f);

        public final String id;
        public final String displayName;
        public final float peakHp;
        public final float peakTorqueNm;
        public final float idleRpm;
        public final float redlineRpm;
        public final float powerbandStartRpm;
        public final boolean twoStroke;
        public final int gearCount;
        public final float massKg;
        public final float baseTopSpeedFactor;

        EngineType(String id, String displayName, float peakHp, float peakTorqueNm, float idleRpm, float redlineRpm,
                   float powerbandStartRpm, boolean twoStroke, int gearCount, float massKg, float baseTopSpeedFactor) {
            this.id = id;
            this.displayName = displayName;
            this.peakHp = peakHp;
            this.peakTorqueNm = peakTorqueNm;
            this.idleRpm = idleRpm;
            this.redlineRpm = redlineRpm;
            this.powerbandStartRpm = powerbandStartRpm;
            this.twoStroke = twoStroke;
            this.gearCount = gearCount;
            this.massKg = massKg;
            this.baseTopSpeedFactor = baseTopSpeedFactor;
        }
    }

    public enum TireType {
        SUPERMOTO_SLICK("supermoto_slick", "Supermoto Slick (Asphalt)", 1.24f, 0.52f, 0.62f, false),
        MX_KNOBBY("mx_knobby", "MX Stollenreifen (Dirt/Offroad)", 0.84f, 1.32f, 1.05f, true),
        DUAL_SPORT("dual_sport", "Dual-Sport Mischprofil", 1.03f, 1.02f, 0.94f, false),
        RAIN_SUPERMOTO("rain_supermoto", "Supermoto Regenreifen", 1.08f, 0.80f, 1.30f, false);

        public final String id;
        public final String displayName;
        public final float dryGripMult;
        public final float offroadGripMult;
        public final float wetGripMult;
        public final boolean knobbyVisual;

        TireType(String id, String displayName, float dryGripMult, float offroadGripMult, float wetGripMult, boolean knobbyVisual) {
            this.id = id;
            this.displayName = displayName;
            this.dryGripMult = dryGripMult;
            this.offroadGripMult = offroadGripMult;
            this.wetGripMult = wetGripMult;
            this.knobbyVisual = knobbyVisual;
        }
    }

    public enum SuspensionType {
        STANDARD_FORK("standard_fork", "Standard Telegabel + Federbein", 0.22f, 0.92f, 5.5f),
        USD_NITRO_SHOCK("usd_nitro", "USD Upside-Down + DNM Nitro", 0.34f, 1.08f, 6.2f),
        PRO_RACE_SUSPENSION("pro_race", "Marzocchi / Ohlins Pro Fahrwerk", 0.44f, 1.24f, 5.8f);

        public final String id;
        public final String displayName;
        public final float travelBlocks;
        public final float dampingQuality;
        public final float massKg;

        SuspensionType(String id, String displayName, float travelBlocks, float dampingQuality, float massKg) {
            this.id = id;
            this.displayName = displayName;
            this.travelBlocks = travelBlocks;
            this.dampingQuality = dampingQuality;
            this.massKg = massKg;
        }
    }

    public enum BrakeType {
        STANDARD_DISC("standard_disc", "Standard 190mm Bremsscheibe", 0.86f, 2.0f),
        WAVE_OVERSIZED("wave_oversized", "220mm Wave Floating Disc", 1.08f, 2.2f),
        RADIAL_RACE("radial_race", "4-Kolben Radial Rennbremse", 1.28f, 2.4f);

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
        STOCK_SILENCER("stock", "Serien-Endtopf", 1.00f, 0.85f, 3.2f),
        BIG_BORE_SHORTY("big_bore", "Big-Bore Shorty (Brap)", 1.08f, 1.20f, 2.5f),
        TITANIUM_RACE("titanium_race", "Titan Pro Factory Exhaust", 1.15f, 1.45f, 1.9f);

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
        CRF50_CLASSIC("crf50", "CRF50 Klassik-Plastik", 0.00f, 1.00f, 2.6f),
        MODERN_MX("modern_mx", "Modern MX Factory Kit", 0.03f, 1.03f, 2.4f),
        SUPERMOTO_KIT("supermoto_kit", "Supermoto Aero-Kit + Handguards", 0.08f, 1.06f, 2.9f);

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
}
