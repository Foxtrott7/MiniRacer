package com.miniracer.client.gui;

import com.miniracer.config.VehicleAppearance;
import com.miniracer.config.VehicleConfig;
import com.miniracer.config.VehiclePresets;
import com.miniracer.config.VehicleStats;
import com.miniracer.config.VehicleTuning;
import com.miniracer.config.VehicleType;
import com.miniracer.network.ModNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.IntConsumer;

/**
 * Redesigned Motorsport Garage Configurator with live 3D rotating vehicle preview,
 * real-time stats comparison, clear tab navigation, and instant server sync.
 */
public class VehicleConfiguratorScreen extends Screen {
    private enum Tab { PARTS, TUNING, VISUALS, PRESETS }

    private static final int[] PALETTE = {
            0xE53935, 0xFF6D00, 0xFFD600, 0x00E676,
            0x00B0FF, 0x2962FF, 0xAA00FF, 0xF5F5F5,
            0x202226, 0xD4AF37
    };

    private final int entityId;
    private VehicleConfig config;
    private Tab activeTab = Tab.PARTS;
    private EditBox nameBox;
    private final VehiclePreviewWidget preview = new VehiclePreviewWidget();

    private int guiX, guiY, guiW, guiH;
    private int pvX0, pvY0, pvX1, pvY1;

    public VehicleConfiguratorScreen(int entityId, VehicleConfig initialConfig) {
        super(Component.literal("MiniRacer Fahrzeug-Konfigurator"));
        this.entityId = entityId;
        this.config = initialConfig.sanitized();
    }

    @Override
    protected void init() {
        buildConfigWidgets();
    }

    @Override
    public void tick() {
        super.tick();
        preview.tickRotation();
    }

    private void switchTab(Tab tab) {
        this.activeTab = tab;
        this.clearWidgets();
        buildConfigWidgets();
    }

    private void buildConfigWidgets() {
        this.guiW = Math.min(468, this.width - 16);
        this.guiH = Math.min(268, this.height - 12);
        this.guiX = (this.width - guiW) / 2;
        this.guiY = (this.height - guiH) / 2;

        this.pvX0 = guiX + 10;
        this.pvY0 = guiY + 28;
        this.pvX1 = guiX + 174;
        this.pvY1 = guiY + 132;

        // Top Tab Bar + Handbook button
        String[] tabNames = {"Teile", "Tuning", "Optik", "Presets"};
        Tab[] tabs = Tab.values();
        int rx = guiX + 184;
        int rw = guiW - 194;
        int tabW = 58;
        for (int i = 0; i < tabs.length; i++) {
            final Tab t = tabs[i];
            addRenderableWidget(Button.builder(Component.literal(tabNames[i]), b -> switchTab(t))
                    .bounds(rx + i * (tabW + 3), guiY + 7, tabW, 18).build());
        }
        addRenderableWidget(Button.builder(Component.literal("?"), b ->
                Minecraft.getInstance().setScreenAndShow(new HandbookScreen(this)))
                .bounds(guiX + guiW - 28, guiY + 7, 18, 18).build());

        int ry = guiY + 32;

        switch (activeTab) {
            case PARTS -> {
                for (int slot = 0; slot < VehicleConfig.SLOT_COUNT; slot++) {
                    final int s = slot;
                    int y = ry + s * 28;
                    addRenderableWidget(Button.builder(Component.literal("<"), b -> cycleSlot(s, -1))
                            .bounds(rx + rw - 44, y + 4, 20, 18).build());
                    addRenderableWidget(Button.builder(Component.literal(">"), b -> cycleSlot(s, 1))
                            .bounds(rx + rw - 22, y + 4, 20, 18).build());
                }
            }
            case TUNING -> {
                VehicleTuning t = config.tuning();
                addSlider(rx, ry, rw, "Fahrwerk-Haerte", 0, 100, t.suspensionStiffness(),
                        v -> updateConfig(config.withTuning(config.tuning().withSuspensionStiffness(v))));
                addSlider(rx, ry + 23, rw, "Bremsbalance (Front)", 0, 100, t.brakeBias(),
                        v -> updateConfig(config.withTuning(config.tuning().withBrakeBias(v))));
                addSlider(rx, ry + 46, rw, "Diff / Drift-Balance", 0, 100, t.diffDriftBalance(),
                        v -> updateConfig(config.withTuning(config.tuning().withDiffDriftBalance(v))));
                addSlider(rx, ry + 69, rw, "Lenk-Direktheit", 0, 100, t.steeringSensitivity(),
                        v -> updateConfig(config.withTuning(config.tuning().withSteeringSensitivity(v))));
                addSlider(rx, ry + 92, rw, "Reifendruck (PSI)", 8, 24, t.tirePressurePsi(),
                        v -> updateConfig(config.withTuning(config.tuning().withTirePressurePsi(v))));
                addSlider(rx, ry + 115, rw, "Uebersetzung (Accel/Top)", 0, 100, t.sprocketRatio(),
                        v -> updateConfig(config.withTuning(config.tuning().withSprocketRatio(v))));
                if (config.type() == VehicleType.PITBIKE) {
                    addSlider(rx, ry + 138, rw, "Wheelie-Agilitaet", 0, 100, t.wheelieSensitivity(),
                            v -> updateConfig(config.withTuning(config.tuning().withWheelieSensitivity(v))));
                }
                addRenderableWidget(Button.builder(
                        Component.literal("Schaltung: " + (t.autoShift() ? "Automatik" : "Manuell (R/F)")),
                        b -> {
                            updateConfig(config.withTuning(config.tuning().withAutoShift(!config.tuning().autoShift())));
                            switchTab(Tab.TUNING);
                        }).bounds(rx, ry + 164, rw, 20).build());
            }
            case VISUALS -> {
                VehicleAppearance ap = config.appearance();
                nameBox = new EditBox(this.font, rx, ry + 12, rw, 18, Component.literal("Name"));
                nameBox.setMaxLength(28);
                nameBox.setValue(ap.customName());
                nameBox.setResponder(s -> this.config = this.config.withAppearance(this.config.appearance().withCustomName(s)));
                addRenderableWidget(nameBox);

                addColorRow(rx, ry + 45, c -> updateConfig(config.withAppearance(config.appearance().withPrimaryColor(c))));
                addColorRow(rx, ry + 79, c -> updateConfig(config.withAppearance(config.appearance().withSecondaryColor(c))));
                addColorRow(rx, ry + 113, c -> updateConfig(config.withAppearance(config.appearance().withRimColor(c))));

                addRenderableWidget(Button.builder(Component.literal("Nr -"), b ->
                        updateConfig(config.withAppearance(config.appearance().withRaceNumber((config.appearance().raceNumber() + 99) % 100))))
                        .bounds(rx, ry + 142, 46, 18).build());
                addRenderableWidget(Button.builder(Component.literal("Nr +"), b ->
                        updateConfig(config.withAppearance(config.appearance().withRaceNumber((config.appearance().raceNumber() + 1) % 100))))
                        .bounds(rx + 50, ry + 142, 46, 18).build());

                addRenderableWidget(Button.builder(
                        Component.literal("LED: " + (ap.headlightsEnabled() ? "AN" : "AUS")),
                        b -> {
                            updateConfig(config.withAppearance(config.appearance().withHeadlightsEnabled(!config.appearance().headlightsEnabled())));
                            switchTab(Tab.VISUALS);
                        }).bounds(rx + 102, ry + 142, 82, 18).build());

                addRenderableWidget(Button.builder(
                        Component.literal("Neon: " + (ap.underglowEnabled() ? "AN" : "AUS")),
                        b -> {
                            updateConfig(config.withAppearance(config.appearance().withUnderglowEnabled(!config.appearance().underglowEnabled())));
                            switchTab(Tab.VISUALS);
                        }).bounds(rx + 188, ry + 142, 82, 18).build());
            }
            case PRESETS -> {
                List<VehiclePresets.Preset> list = VehiclePresets.presetsFor(config.type());
                for (int i = 0; i < list.size(); i++) {
                    VehiclePresets.Preset preset = list.get(i);
                    addRenderableWidget(Button.builder(Component.literal(preset.displayName()), b -> updateConfig(preset.config()))
                            .bounds(rx, ry + i * 42, rw, 20).build());
                }
            }
        }

        addRenderableWidget(Button.builder(Component.literal("Speichern & Schliessen"), b -> {
            ClientPlayNetworking.send(new ModNetworking.UpdateVehicleConfigPayload(entityId, config));
            this.onClose();
        }).bounds(guiX + guiW - 150, guiY + guiH - 26, 140, 20).build());
    }

    private void cycleSlot(int slot, int delta) {
        int count = VehicleConfig.optionCount(config.type(), slot);
        int next = (config.getSlot(slot) + delta + count) % count;
        updateConfig(config.withSlot(slot, next));
    }

    private void addColorRow(int x, int y, IntConsumer onPick) {
        for (int i = 0; i < PALETTE.length; i++) {
            final int col = PALETTE[i];
            addRenderableWidget(Button.builder(Component.literal(" "), b -> onPick.accept(col))
                    .bounds(x + i * 26, y, 22, 16).build());
        }
    }

    private void addSlider(int x, int y, int w, String label, int min, int max, int current, IntConsumer onChange) {
        double norm = (double) (current - min) / Math.max(1, max - min);
        addRenderableWidget(new AbstractSliderButton(x, y, w, 19, Component.literal(label + ": " + current), norm) {
            @Override
            protected void updateMessage() {
                int val = min + (int) Math.round(this.value * (max - min));
                setMessage(Component.literal(label + ": " + val));
            }

            @Override
            protected void applyValue() {
                int val = min + (int) Math.round(this.value * (max - min));
                onChange.accept(val);
            }
        });
    }

    private void updateConfig(VehicleConfig next) {
        this.config = next.sanitized();
        ClientPlayNetworking.send(new ModNetworking.UpdateVehicleConfigPayload(entityId, this.config));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (preview.contains(pvX0, pvY0, pvX1, pvY1, event.x(), event.y())) {
            preview.setDragging(true);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        preview.setDragging(false);
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (preview.isDragging()) {
            preview.drag(dx, dy);
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gui, int mouseX, int mouseY, float partialTick) {
        // Main Garage Frame
        gui.fill(guiX, guiY, guiX + guiW, guiY + guiH, 0xF010151E);
        gui.outline(guiX, guiY, guiW, guiH, 0xFF42526B);
        gui.text(this.font, config.type().displayName() + " Garage", guiX + 10, guiY + 11, 0xFFFFD166, true);

        // Active Tab Accent Line
        int rx = guiX + 184;
        int tabIdx = activeTab.ordinal();
        gui.fill(rx + tabIdx * 61, guiY + 25, rx + tabIdx * 61 + 58, guiY + 27, 0xFF4CC9F0);

        // Live 3D Rotating Vehicle Preview
        preview.render(gui, config, pvX0, pvY0, pvX1, pvY1);
        gui.text(this.font, "Ziehen zum Drehen", pvX0 + 6, pvY1 - 11, 0xFF8CA0B8, false);

        // Left Stats Panel below Preview
        int sy = pvY1 + 6;
        int sh = (guiY + guiH - 10) - sy;
        gui.fill(pvX0, sy, pvX1, sy + sh, 0xCC161D28);
        gui.outline(pvX0, sy, pvX1 - pvX0, sh, 0xFF2D394B);

        VehicleStats stats = VehicleStats.compute(config);
        gui.text(this.font, String.format("%s #%d", config.appearance().customName(), config.appearance().raceNumber()),
                pvX0 + 6, sy + 5, 0xFFFFD166, true);
        gui.text(this.font, String.format("%.0f km/h | %.1f PS | %.0f kg | %dG",
                stats.topSpeedKmh(), stats.peakPowerHp(), stats.massKg(), stats.gearCount()),
                pvX0 + 6, sy + 16, 0xFF4CC9F0, false);

        int barW = (pvX1 - pvX0) - 12;
        drawStatBar(gui, pvX0 + 6, sy + 29, barW, "Speed", stats.speedRating(), 0xFF4CC9F0);
        drawStatBar(gui, pvX0 + 6, sy + 44, barW, "Beschl.", stats.accelRating(), 0xFF06D6A0);
        drawStatBar(gui, pvX0 + 6, sy + 59, barW, "Grip", stats.gripRating(), 0xFFFFD166);
        drawStatBar(gui, pvX0 + 6, sy + 74, barW, "Bremse", stats.brakingRating(), 0xFFFF595E);
        drawStatBar(gui, pvX0 + 6, sy + 89, barW, "Handling", stats.handlingRating(), 0xFFB5179E);
        drawStatBar(gui, pvX0 + 6, sy + 104, barW, "Offroad", stats.offroadRating(), 0xFFFF9F1C);

        // Right Tab Panel Container
        int ry = guiY + 32;
        int rw = guiW - 194;
        gui.fill(rx - 4, ry - 4, rx + rw + 4, guiY + guiH - 32, 0x99151C27);
        gui.outline(rx - 4, ry - 4, rw + 8, guiH - 60, 0xFF293446);

        super.extractRenderState(gui, mouseX, mouseY, partialTick);

        if (activeTab == Tab.PARTS) {
            for (int slot = 0; slot < VehicleConfig.SLOT_COUNT; slot++) {
                int y = ry + slot * 28;
                gui.fill(rx, y + 23, rx + rw, y + 24, 0x3342526B);
                gui.text(this.font, VehicleConfig.slotLabel(config.type(), slot), rx + 2, y + 1, 0xFF8CA0B8, false);
                gui.text(this.font, VehicleConfig.partDisplayName(config.type(), slot, config.getSlot(slot)), rx + 2, y + 11, 0xFFFFFFFF, false);
            }
        } else if (activeTab == Tab.VISUALS) {
            gui.text(this.font, "Fahrzeugname:", rx, ry + 1, 0xFFB8C2CC, false);
            gui.text(this.font, "Primaerfarbe:", rx, ry + 35, 0xFFB8C2CC, false);
            gui.text(this.font, "Sekundaerfarbe:", rx, ry + 69, 0xFFB8C2CC, false);
            gui.text(this.font, "Felgenfarbe:", rx, ry + 103, 0xFFB8C2CC, false);
            gui.text(this.font, "Startnummer: #" + config.appearance().raceNumber(), rx, ry + 166, 0xFFFFD166, false);

            drawColorRowOverlay(gui, rx, ry + 45, config.appearance().primaryColor());
            drawColorRowOverlay(gui, rx, ry + 79, config.appearance().secondaryColor());
            drawColorRowOverlay(gui, rx, ry + 113, config.appearance().rimColor());
        } else if (activeTab == Tab.PRESETS) {
            List<VehiclePresets.Preset> list = VehiclePresets.presetsFor(config.type());
            for (int i = 0; i < list.size(); i++) {
                gui.text(this.font, list.get(i).description(), rx + 2, ry + i * 42 + 23, 0xFF90A4AE, false);
            }
        }
    }

    private void drawColorRowOverlay(GuiGraphicsExtractor gui, int x, int y, int selectedRgb) {
        for (int i = 0; i < PALETTE.length; i++) {
            int sx = x + i * 26;
            gui.fill(sx + 2, y + 2, sx + 20, y + 14, 0xFF000000 | PALETTE[i]);
            if (PALETTE[i] == selectedRgb) {
                gui.outline(sx, y, 22, 16, 0xFFFFFFFF);
            }
        }
    }

    private void drawStatBar(GuiGraphicsExtractor gui, int x, int y, int w, String label, int val, int color) {
        gui.text(this.font, label, x, y, 0xFFB8C2CC, false);
        String vStr = String.valueOf(val);
        gui.text(this.font, vStr, x + w - this.font.width(vStr), y, 0xFFFFFFFF, false);
        gui.fill(x, y + 9, x + w, y + 13, 0xFF232B38);
        gui.fill(x, y + 9, x + Math.round(w * (val / 100.0f)), y + 13, color);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
