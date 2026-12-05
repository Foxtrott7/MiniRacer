package com.miniracer.client.hud;

import com.miniracer.MiniRacerMod;
import com.miniracer.config.VehicleConfig;
import com.miniracer.config.VehicleStats;
import com.miniracer.entity.AbstractRacingVehicleEntity;
import com.miniracer.network.ModNetworking;
import com.miniracer.track.RaceController;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

/**
 * Motorsport telemetry HUD and live race timing / start-light overlay.
 */
public final class RacingHudOverlay {
    private RacingHudOverlay() {}

    private static ModNetworking.RaceHudSyncPayload raceHud = new ModNetworking.RaceHudSyncPayload(
            false, "", 0, 0, 0, 0, 0, 0, 0, 0);

    public static void updateRaceHud(ModNetworking.RaceHudSyncPayload payload) {
        raceHud = payload;
    }

    public static void register() {
        HudElementRegistry.addLast(MiniRacerMod.id("racing_hud"), RacingHudOverlay::render);
    }

    private static void render(GuiGraphicsExtractor gui, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!(mc.player.getVehicle() instanceof AbstractRacingVehicleEntity vehicle)) return;

        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        Font font = mc.font;

        VehicleConfig cfg = vehicle.getVehicleConfig();
        VehicleStats stats = vehicle.getVehicleStats();

        // 1. Bottom-Right Motorsport Telemetry Panel
        int panelW = 166;
        int panelH = 88;
        int px = sw - panelW - 10;
        int py = sh - panelH - 10;

        gui.fill(px, py, px + panelW, py + panelH, 0xBB10141A);
        gui.outline(px, py, panelW, panelH, 0xFF3A4454);

        // Header: Vehicle Name + #Number
        String title = cfg.appearance().customName() + " #" + cfg.appearance().raceNumber();
        gui.text(font, title, px + 7, py + 6, 0xFFFFD166, true);

        // Speed + Gear
        int kmh = Math.round(vehicle.getSpeedKmh());
        String speedStr = String.format("%3d km/h", kmh);
        gui.text(font, speedStr, px + 7, py + 20, 0xFFFFFFFF, true);

        String gearStr = "G" + vehicle.getGear() + (cfg.tuning().autoShift() ? " AUTO" : " MAN");
        gui.text(font, gearStr, px + panelW - font.width(gearStr) - 7, py + 20, 0xFF4CC9F0, true);

        // RPM Bar + 8 Shift LEDs
        float rpmNorm = Mth.clamp((vehicle.getRpm() - stats.idleRpm()) / Math.max(1f, stats.redlineRpm() - stats.idleRpm()), 0f, 1f);
        int barX = px + 7;
        int barY = py + 34;
        int barW = panelW - 14;
        gui.fill(barX, barY, barX + barW, barY + 7, 0xFF1F2630);
        int fillW = Math.round(barW * rpmNorm);
        int rpmColor = rpmNorm > 0.88f ? 0xFFFF3344 : (rpmNorm > 0.65f ? 0xFFFFB703 : 0xFF06D6A0);
        if (fillW > 0) {
            gui.fill(barX, barY, barX + fillW, barY + 7, rpmColor);
        }

        // Shift LEDs
        for (int i = 0; i < 8; i++) {
            int lx = barX + i * 19;
            int ly = barY + 10;
            boolean lit = rpmNorm >= (0.35f + i * 0.08f);
            int ledColor = !lit ? 0xFF232A34 : (i < 4 ? 0xFF06D6A0 : (i < 6 ? 0xFFFFD166 : 0xFFFF3344));
            gui.fill(lx, ly, lx + 14, ly + 4, ledColor);
        }

        // RPM numeric + Tire Temp + Surface
        gui.text(font, String.format("%d RPM", Math.round(vehicle.getRpm())), px + 7, py + 53, 0xFFB8C2CC, false);
        int tTemp = Math.round(vehicle.getTireTempC());
        int tempColor = tTemp < 50 ? 0xFF66B2FF : (tTemp <= 96 ? 0xFF5CE65C : 0xFFFF5555);
        String tempStr = tTemp + "C";
        gui.text(font, tempStr, px + panelW - font.width(tempStr) - 7, py + 53, tempColor, false);

        gui.text(font, vehicle.getSurfaceType().displayName, px + 7, py + 65, 0xFF90A4AE, false);

        if (vehicle.isWheelieActive()) {
            gui.text(font, "WHEELIE!", px + panelW - 50, py + 65, 0xFFFF9F1C, true);
        } else if (vehicle.isDrifting()) {
            gui.text(font, "DRIFT!", px + panelW - 38, py + 65, 0xFF00E5FF, true);
        }

        gui.text(font, "[K] Setup  [G] Gang  [Space] Drift/Wheelie", px + 7, py + 76, 0xFF707E8E, false);

        // 2. Top-Center Track Timing / Countdown Overlay
        if (raceHud.active()) {
            int tw = 220;
            int th = raceHud.countdownStage() > 0 ? 58 : 44;
            int tx = (sw - tw) / 2;
            int ty = 8;
            gui.fill(tx, ty, tx + tw, ty + th, 0xBB0D1117);
            gui.outline(tx, ty, tw, th, 0xFF3E4A5B);

            String lapLabel = raceHud.totalLaps() > 0
                    ? ("Runde " + raceHud.currentLap() + "/" + raceHud.totalLaps())
                    : "Freies Training";
            gui.text(font, raceHud.trackName(), tx + 6, ty + 5, 0xFF4CC9F0, true);
            gui.text(font, lapLabel, tx + tw - font.width(lapLabel) - 6, ty + 5, 0xFFFFFFFF, false);

            String curStr = "Zeit: " + RaceController.formatMs(raceHud.currentLapMs());
            String bestStr = "Best: " + RaceController.formatMs(raceHud.bestLapMs());
            gui.text(font, curStr, tx + 6, ty + 18, 0xFFFFE066, true);
            gui.text(font, bestStr, tx + tw - font.width(bestStr) - 6, ty + 18, 0xFF7AE582, false);

            // Sector pills
            for (int s = 1; s <= 3; s++) {
                int sx = tx + 6 + (s - 1) * 32;
                int sy = ty + 31;
                boolean passed = raceHud.currentSector() >= s;
                gui.fill(sx, sy, sx + 28, sy + 9, passed ? 0xFF06D6A0 : 0xFF28303D);
                gui.text(font, "S" + s, sx + 8, sy + 1, passed ? 0xFF081016 : 0xFF8C98A6, false);
            }

            if (raceHud.deltaMs() != 0) {
                boolean faster = raceHud.deltaMs() < 0;
                String dStr = String.format("%s%.3fs", faster ? "-" : "+", Math.abs(raceHud.deltaMs()) / 1000.0);
                gui.text(font, dStr, tx + tw - font.width(dStr) - 6, ty + 31, faster ? 0xFF5CE65C : 0xFFFF5555, true);
            }

            // 5-Red-Light Start Gantry Graphic
            if (raceHud.countdownStage() > 0) {
                int gy = ty + 43;
                for (int i = 1; i <= 5; i++) {
                    int lx = tx + 52 + (i - 1) * 24;
                    int col;
                    if (raceHud.countdownStage() == 6) col = 0xFF2BFF44;
                    else if (i <= raceHud.countdownStage()) col = 0xFFFF2222;
                    else col = 0xFF262B33;
                    gui.fill(lx, gy, lx + 16, gy + 10, col);
                }
            }
        }
    }
}
