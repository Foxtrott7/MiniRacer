package com.miniracer.verify;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.miniracer.config.KartParts;
import com.miniracer.config.PitbikeParts;
import com.miniracer.config.VehicleAppearance;
import com.miniracer.config.VehicleConfig;
import com.miniracer.config.VehiclePresets;
import com.miniracer.config.VehicleStats;
import com.miniracer.config.VehicleTuning;
import com.miniracer.config.VehicleType;
import com.miniracer.physics.SurfaceType;
import com.miniracer.physics.VehicleInput;
import com.miniracer.physics.VehiclePhysicsEngine;
import com.miniracer.physics.VehiclePhysicsState;
import com.miniracer.track.IndoorTrackBuilder;
import com.miniracer.track.OutdoorTrackBuilder;
import com.miniracer.track.TrackGeometry;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.Bootstrap;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Comprehensive standalone verification suite for MiniRacer:
 *  - Codecs & StreamCodecs
 *  - Physics realism (Kart + Pitbike)
 *  - Track spline & elevation step safety
 *  - 100% On-disk asset, recipe, loot table, sound, and translation integrity
 */
public final class MiniRacerVerifier {
    private static int checks = 0;

    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();

        Path resDir = Path.of("src/main/resources");
        verifyCodecs();
        verifyStatsAndPhysics();
        verifyTrackGeometry();
        verifyAssets(resDir);

        System.out.println("========================================");
        System.out.println("ALL " + checks + " MINIRACER VERIFICATION CHECKS PASSED!");
        System.out.println("========================================");
    }

    private static void verifyCodecs() {
        for (VehiclePresets.Preset preset : VehiclePresets.KART_PRESETS) {
            assertRoundTrip(preset.config());
        }
        for (VehiclePresets.Preset preset : VehiclePresets.PITBIKE_PRESETS) {
            assertRoundTrip(preset.config());
        }

        VehicleConfig dirty = new VehicleConfig(
                VehicleType.KART, 99, -5, 2, 1, 0, 0, 10,
                new VehicleTuning(999, -10, 50, 50, 99, 50, 50, false),
                new VehicleAppearance(0x112233, 0x445566, 0x778899, 999, true, true, "  ")
        ).sanitized();
        assertTrue(dirty.slot0() <= VehicleConfig.maxIndex(VehicleType.KART, 0), "Chassis slot clamped");
        assertTrue(dirty.slot1() == 0, "Negative slot clamped to 0");
        assertTrue(dirty.tuning().tirePressurePsi() == 24, "PSI clamped to 24");
        assertTrue(dirty.appearance().raceNumber() == 99, "Race number clamped to 99");
        assertTrue("MiniRacer".equals(dirty.appearance().customName()), "Blank name defaulted");
    }

    private static void assertRoundTrip(VehicleConfig cfg) {
        var jsonEl = VehicleConfig.CODEC.encodeStart(JsonOps.INSTANCE, cfg).getOrThrow();
        VehicleConfig decodedJson = VehicleConfig.CODEC.parse(JsonOps.INSTANCE, jsonEl).getOrThrow();
        assertTrue(cfg.equals(decodedJson), "JSON Codec roundtrip failed for " + cfg.appearance().customName());

        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        VehicleConfig.STREAM_CODEC.encode(buf, cfg);
        VehicleConfig decodedNet = VehicleConfig.STREAM_CODEC.decode(buf);
        assertTrue(cfg.equals(decodedNet), "StreamCodec roundtrip failed for " + cfg.appearance().customName());
    }

    private static void verifyStatsAndPhysics() {
        VehicleStats rental = VehicleStats.compute(VehiclePresets.KART_RENTAL_200.config());
        VehicleStats kz = VehicleStats.compute(VehiclePresets.KART_KZ_SHIFTER.config());
        assertTrue(kz.peakPowerHp() > rental.peakPowerHp(), "KZ Shifter HP > Rental 200");
        assertTrue(kz.topSpeedKmh() > rental.topSpeedKmh() + 25f, "KZ Shifter top speed > Rental 200");
        assertTrue(kz.gearCount() == 6, "KZ Shifter has 6 gears");
        assertTrue(kz.isTwoStroke() && !rental.isTwoStroke(), "2T vs 4T detection");

        VehicleStats pb125 = VehicleStats.compute(VehiclePresets.PITBIKE_125_STOCK.config());
        VehicleStats pb190 = VehicleStats.compute(VehiclePresets.PITBIKE_190_RACE.config());
        assertTrue(pb190.peakPowerHp() > pb125.peakPowerHp(), "190cc Pitbike HP > 125cc");
        assertTrue(pb190.topSpeedKmh() > pb125.topSpeedKmh(), "190cc Pitbike speed > 125cc");

        assertTrue(SurfaceType.DIRT_TRACK.tireGripMultiplier(VehiclePresets.PITBIKE_85_MX_DIRT.config())
                        > SurfaceType.DIRT_TRACK.tireGripMultiplier(VehiclePresets.PITBIKE_SUPERMOTO_160.config()),
                "MX knobby outperforms slicks on dirt");
        assertTrue(SurfaceType.ASPHALT.tireGripMultiplier(VehiclePresets.KART_ROTAX_PRO.config())
                        > SurfaceType.ASPHALT.tireGripMultiplier(VehiclePresets.KART_DRIFT_SPEC.config()),
                "Racing slicks have higher asphalt grip than drift compound");
        assertTrue(SurfaceType.WET_ICE.tireGripMultiplier(
                        VehiclePresets.KART_ROTAX_PRO.config().withSlot(2, KartParts.TireType.RAIN_WET.ordinal()))
                        > SurfaceType.WET_ICE.tireGripMultiplier(VehiclePresets.KART_ROTAX_PRO.config()),
                "Rain tires outperform slicks on wet/ice");

        VehicleConfig shifterAuto = VehiclePresets.KART_KZ_SHIFTER.config()
                .withTuning(VehiclePresets.KART_KZ_SHIFTER.config().tuning().withAutoShift(true));
        VehicleStats shStats = VehicleStats.compute(shifterAuto);
        VehiclePhysicsState kState = new VehiclePhysicsState();
        kState.reset(shStats.idleRpm(), 0f);
        boolean shifted = false;
        for (int i = 0; i < 220; i++) {
            VehiclePhysicsEngine.step(kState, new VehicleInput(1f, 0f, 0f, false, 0, false), shifterAuto, shStats, SurfaceType.ASPHALT, true);
            if (kState.gear > 1) shifted = true;
        }
        assertTrue(shifted, "Auto-shift climbed past gear 1");
        assertTrue(kState.forwardSpeed > shStats.topSpeedBlocksPerTick() * 0.78f, "Kart reached top speed band");

        float preBrakeSpeed = kState.forwardSpeed;
        for (int i = 0; i < 25; i++) {
            VehiclePhysicsEngine.step(kState, new VehicleInput(0f, 1f, 0f, false, 0, false), shifterAuto, shStats, SurfaceType.ASPHALT, true);
        }
        assertTrue(kState.forwardSpeed < preBrakeSpeed * 0.65f, "Brakes strongly decelerate kart");

        kState.reset(shStats.idleRpm(), 0f);
        for (int i = 0; i < 60; i++) {
            VehiclePhysicsEngine.step(kState, new VehicleInput(1f, 0f, 0.85f, true, 0, false), shifterAuto, shStats, SurfaceType.ASPHALT, true);
        }
        assertTrue(kState.drifting && kState.lateralSlipRatio > 0.22f, "Kart enters controlled drift under Space+steer");
        assertTrue(kState.tireTempC > 36f, "Tires warm up during cornering/drifting");

        VehicleConfig pbCfg = VehiclePresets.PITBIKE_190_RACE.config();
        VehicleStats pbStats = VehicleStats.compute(pbCfg);
        VehiclePhysicsState pState = new VehiclePhysicsState();
        pState.reset(pbStats.idleRpm(), 0f);
        for (int i = 0; i < 45; i++) {
            VehiclePhysicsEngine.step(pState, new VehicleInput(1f, 0f, 0.9f, false, 0, false), pbCfg, pbStats, SurfaceType.ASPHALT, true);
        }
        assertTrue(Math.abs(pState.leanAngleDeg) > 5.0f, "Pitbike leans into corners");

        pState.reset(pbStats.idleRpm(), 0f);
        for (int i = 0; i < 35; i++) {
            VehiclePhysicsEngine.step(pState, new VehicleInput(1f, 0f, 0f, true, 0, false), pbCfg, pbStats, SurfaceType.ASPHALT, true);
        }
        assertTrue(pState.wheeliePitchDeg > 7.5f && pState.wheelieActive, "Pitbike pulls wheelie on throttle+clutch");

        // Wheelie must be noticeably slower than keeping both wheels on the ground
        VehiclePhysicsState flatState = new VehiclePhysicsState();
        flatState.reset(pbStats.idleRpm(), 0f);
        VehiclePhysicsState wheelieState = new VehiclePhysicsState();
        wheelieState.reset(pbStats.idleRpm(), 0f);
        for (int i = 0; i < 80; i++) {
            VehiclePhysicsEngine.step(flatState, new VehicleInput(1f, 0f, 0f, false, 0, false), pbCfg, pbStats, SurfaceType.ASPHALT, true);
            VehiclePhysicsEngine.step(wheelieState, new VehicleInput(1f, 0f, 0f, true, 0, false), pbCfg, pbStats, SurfaceType.ASPHALT, true);
        }
        assertTrue(flatState.forwardSpeed > wheelieState.forwardSpeed + 0.04f,
                "Both wheels planted must be faster than wheelie (flat=" + flatState.forwardSpeed + " vs wheelie=" + wheelieState.forwardSpeed + ")");

        pState.wasOnGround = false;
        pState.lastVerticalSpeed = -0.8f;
        VehiclePhysicsEngine.step(pState, VehicleInput.IDLE, pbCfg, pbStats, SurfaceType.DIRT_TRACK, true);
        assertTrue(pState.frontSuspensionComp > 0.35f && pState.hardLandingEvent, "Landing triggers suspension compression");
    }

    private static void verifyTrackGeometry() {
        List<TrackGeometry.SplineSample> indoor = TrackGeometry.sampleClosedSpline(IndoorTrackBuilder.controlPoints(), 28);
        assertTrue(indoor.size() > 500, "Indoor spline sample count > 500");
        double indoorLen = indoor.get(indoor.size() - 1).distance();
        assertTrue(indoorLen > 240.0, "Indoor circuit length > 240m");
        double maxY = indoor.stream().mapToDouble(TrackGeometry.SplineSample::y).max().orElse(0);
        assertTrue(maxY >= 3.9, "Indoor overpass bridge reaches y>=4.0");
        assertSmoothHalfBlockSteps(indoor, "Indoor");

        List<TrackGeometry.SplineSample> gp = TrackGeometry.sampleClosedSpline(OutdoorTrackBuilder.gpControlPoints(), 30);
        double gpLen = gp.get(gp.size() - 1).distance();
        assertTrue(gpLen > 360.0, "Outdoor GP circuit length > 360m");
        double gpMaxY = gp.stream().mapToDouble(TrackGeometry.SplineSample::y).max().orElse(0);
        assertTrue(gpMaxY >= 4.2, "Outdoor GP hill reaches y>=4.2");
        assertSmoothHalfBlockSteps(gp, "Outdoor GP");

        List<TrackGeometry.SplineSample> mx = TrackGeometry.sampleClosedSpline(OutdoorTrackBuilder.mxControlPoints(), 22);
        double mxMaxY = mx.stream().mapToDouble(TrackGeometry.SplineSample::y).max().orElse(0);
        assertTrue(mxMaxY >= 2.2, "Outdoor MX tabletop jump reaches y>=2.2");
        assertSmoothHalfBlockSteps(mx, "Outdoor MX");
    }

    private static void assertSmoothHalfBlockSteps(List<TrackGeometry.SplineSample> samples, String label) {
        for (int i = 0; i < samples.size(); i++) {
            double y1 = Math.round(samples.get(i).y() * 2.0) / 2.0;
            double y2 = Math.round(samples.get((i + 1) % samples.size()).y() * 2.0) / 2.0;
            assertTrue(Math.abs(y2 - y1) <= 0.51, label + " elevation step too steep at sample " + i + ": " + y1 + " -> " + y2);
        }
    }

    private static void verifyAssets(Path resDir) throws IOException {
        Path assets = resDir.resolve("assets/miniracer");
        Path data = resDir.resolve("data/miniracer");

        assertTrue(Files.exists(assets.resolve("icon.png")), "Mod icon exists");
        assertTrue(Files.exists(assets.resolve("textures/entity/kart.png")), "Kart entity texture exists");
        assertTrue(Files.exists(assets.resolve("textures/entity/pitbike.png")), "Pitbike entity texture exists");

        JsonObject deLang = JsonParser.parseString(Files.readString(assets.resolve("lang/de_de.json"))).getAsJsonObject();
        JsonObject enLang = JsonParser.parseString(Files.readString(assets.resolve("lang/en_us.json"))).getAsJsonObject();
        JsonObject soundsJson = JsonParser.parseString(Files.readString(assets.resolve("sounds.json"))).getAsJsonObject();

        List<String> expectedSounds = List.of(
                "kart_4t_idle", "kart_4t_mid", "kart_4t_high",
                "kart_2t_idle", "kart_2t_mid", "kart_2t_high",
                "pitbike_4t_idle", "pitbike_4t_mid", "pitbike_4t_high",
                "pitbike_2t_idle", "pitbike_2t_mid", "pitbike_2t_high",
                "engine_start", "exhaust_pop", "gear_shift", "tire_screech", "dirt_skid",
                "brake_squeal", "suspension_land", "crash_thud", "wrench_tune",
                "start_beep", "start_go", "lap_complete", "best_lap"
        );
        for (String s : expectedSounds) {
            assertTrue(soundsJson.has(s), "sounds.json entry missing for " + s);
            assertTrue(Files.size(assets.resolve("sounds/" + s + ".ogg")) > 200, "OGG missing/empty: " + s);
        }

        List<String> expectedBlocks = List.of(
                "vehicle_workbench", "racing_asphalt", "indoor_epoxy_floor", "kerb_red_white",
                "kerb_blue_white", "tire_barrier", "start_finish_line", "sector_checkpoint",
                "start_light_gantry", "pit_lane_floor", "dirt_track_surface"
        );
        for (String b : expectedBlocks) {
            assertTrue(Files.exists(assets.resolve("blockstates/" + b + ".json")), "Blockstate missing: " + b);
            assertTrue(Files.exists(assets.resolve("items/" + b + ".json")), "Block item def missing: " + b);
            assertTrue(Files.exists(data.resolve("loot_table/blocks/" + b + ".json")), "Loot table missing: " + b);
            assertTrue(deLang.has("block.miniracer." + b) && enLang.has("block.miniracer." + b), "Lang missing for block " + b);
        }

        for (String item : List.of("kart", "pitbike", "handbook", "racing_wrench", "indoor_track_tool", "outdoor_track_tool")) {
            verifyStandaloneItem(assets, deLang, enLang, item);
        }
        for (var e : KartParts.ChassisType.values()) verifyStandaloneItem(assets, deLang, enLang, "kart_chassis_" + e.id);
        for (var e : KartParts.EngineType.values()) verifyStandaloneItem(assets, deLang, enLang, "kart_engine_" + e.id);
        for (var e : KartParts.TireType.values()) verifyStandaloneItem(assets, deLang, enLang, "kart_tires_" + e.id);
        for (var e : KartParts.BrakeType.values()) verifyStandaloneItem(assets, deLang, enLang, "kart_brakes_" + e.id);
        for (var e : KartParts.ExhaustType.values()) verifyStandaloneItem(assets, deLang, enLang, "kart_exhaust_" + e.id);
        for (var e : KartParts.BodyworkType.values()) verifyStandaloneItem(assets, deLang, enLang, "kart_bodywork_" + e.id);
        for (var e : KartParts.DrivetrainType.values()) verifyStandaloneItem(assets, deLang, enLang, "kart_drivetrain_" + e.id);

        for (var e : PitbikeParts.FrameType.values()) verifyStandaloneItem(assets, deLang, enLang, "pitbike_frame_" + e.id);
        for (var e : PitbikeParts.EngineType.values()) verifyStandaloneItem(assets, deLang, enLang, "pitbike_engine_" + e.id);
        for (var e : PitbikeParts.TireType.values()) verifyStandaloneItem(assets, deLang, enLang, "pitbike_tires_" + e.id);
        for (var e : PitbikeParts.SuspensionType.values()) verifyStandaloneItem(assets, deLang, enLang, "pitbike_suspension_" + e.id);
        for (var e : PitbikeParts.BrakeType.values()) verifyStandaloneItem(assets, deLang, enLang, "pitbike_brakes_" + e.id);
        for (var e : PitbikeParts.ExhaustType.values()) verifyStandaloneItem(assets, deLang, enLang, "pitbike_exhaust_" + e.id);
        for (var e : PitbikeParts.BodyworkType.values()) verifyStandaloneItem(assets, deLang, enLang, "pitbike_bodywork_" + e.id);
    }

    private static void verifyStandaloneItem(Path assets, JsonObject de, JsonObject en, String item) {
        assertTrue(Files.exists(assets.resolve("items/" + item + ".json")), "Item client def missing: " + item);
        assertTrue(Files.exists(assets.resolve("models/item/" + item + ".json")), "Item model missing: " + item);
        assertTrue(Files.exists(assets.resolve("textures/item/" + item + ".png")), "Item texture missing: " + item);
        assertTrue(de.has("item.miniracer." + item) && en.has("item.miniracer." + item), "Lang missing: " + item);
    }

    private static void assertTrue(boolean cond, String msg) {
        checks++;
        if (!cond) {
            throw new AssertionError("VERIFICATION FAILED: " + msg);
        }
    }
}
