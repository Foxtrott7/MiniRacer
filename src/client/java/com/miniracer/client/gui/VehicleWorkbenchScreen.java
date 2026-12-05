package com.miniracer.client.gui;

import com.miniracer.config.VehicleConfig;
import com.miniracer.config.VehicleStats;
import com.miniracer.config.VehicleType;
import com.miniracer.menu.VehicleWorkbenchMenu;
import com.miniracer.network.ModNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Simplified & visual Vehicle Assembly Workbench Screen:
 *  - Shows Live 3D Rotating Preview of the configured Kart / Pitbike
 *  - Clearly labels all 7 part slots with completion status
 *  - Supports 7-part Assembly, Vehicle Upgrade, Disassembly, Creative 1-Click Quick-Build, & Handbook!
 */
public class VehicleWorkbenchScreen extends AbstractContainerScreen<VehicleWorkbenchMenu> {
    private static final int[] PALETTE = {0xE53935, 0xFF6D00, 0x00E676, 0x00B0FF, 0xAA00FF, 0xF5F5F5, 0x202226};
    private final VehiclePreviewWidget preview = new VehiclePreviewWidget();

    public VehicleWorkbenchScreen(VehicleWorkbenchMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 360, 224);
        this.titleLabelX = 10;
        this.titleLabelY = 6;
        this.inventoryLabelX = 14;
        this.inventoryLabelY = 117;
    }

    @Override
    protected void init() {
        super.init();
        int bx = this.leftPos + 190;
        int by = this.topPos + 104;

        addRenderableWidget(Button.builder(Component.literal("Typ: " + menu.getTemplateConfig().type().displayName()), b -> {
            VehicleType next = menu.getTemplateConfig().type() == VehicleType.KART ? VehicleType.PITBIKE : VehicleType.KART;
            VehicleConfig cfg = VehicleConfig.defaultFor(next);
            menu.setTemplateConfig(cfg);
            b.setMessage(Component.literal("Typ: " + next.displayName()));
            ClientPlayNetworking.send(new ModNetworking.WorkbenchActionPayload(ModNetworking.WorkbenchAction.UPDATE_TEMPLATE, cfg));
        }).bounds(bx, by, 108, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Handbuch"), b ->
                Minecraft.getInstance().setScreenAndShow(new HandbookScreen(this)))
                .bounds(bx + 112, by, 50, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Bauen / Updaten"), b ->
                ClientPlayNetworking.send(new ModNetworking.WorkbenchActionPayload(
                        ModNetworking.WorkbenchAction.ASSEMBLE, menu.getTemplateConfig())))
                .bounds(bx, by + 21, 162, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Kreativ-Erstellen"), b ->
                ClientPlayNetworking.send(new ModNetworking.WorkbenchActionPayload(
                        ModNetworking.WorkbenchAction.QUICK_BUILD, menu.getTemplateConfig())))
                .bounds(bx, by + 42, 82, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Zerlegen"), b ->
                ClientPlayNetworking.send(new ModNetworking.WorkbenchActionPayload(
                        ModNetworking.WorkbenchAction.DISASSEMBLE, menu.getTemplateConfig())))
                .bounds(bx + 85, by + 42, 77, 18).build());

        // Primary color picker strip
        for (int i = 0; i < PALETTE.length; i++) {
            final int col = PALETTE[i];
            addRenderableWidget(Button.builder(Component.literal(" "), b -> {
                VehicleConfig cfg = menu.getTemplateConfig().withAppearance(
                        menu.getTemplateConfig().appearance().withPrimaryColor(col));
                menu.setTemplateConfig(cfg);
                ClientPlayNetworking.send(new ModNetworking.WorkbenchActionPayload(
                        ModNetworking.WorkbenchAction.UPDATE_TEMPLATE, cfg));
            }).bounds(bx + i * 23, by + 64, 20, 14).build());
        }

        addRenderableWidget(Button.builder(
                Component.literal("Gang: " + (menu.getTemplateConfig().tuning().autoShift() ? "Auto" : "Manuell")),
                b -> {
                    boolean next = !menu.getTemplateConfig().tuning().autoShift();
                    VehicleConfig cfg = menu.getTemplateConfig().withTuning(
                            menu.getTemplateConfig().tuning().withAutoShift(next));
                    menu.setTemplateConfig(cfg);
                    b.setMessage(Component.literal("Gang: " + (next ? "Auto" : "Manuell")));
                    ClientPlayNetworking.send(new ModNetworking.WorkbenchActionPayload(
                            ModNetworking.WorkbenchAction.UPDATE_TEMPLATE, cfg));
                }).bounds(bx, by + 82, 162, 18).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        preview.tickRotation();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int px0 = leftPos + 190, py0 = topPos + 18, px1 = leftPos + 352, py1 = topPos + 98;
        if (preview.contains(px0, py0, px1, py1, event.x(), event.y())) {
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
        gui.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xF0121721);
        gui.outline(leftPos, topPos, imageWidth, imageHeight, 0xFF42526B);

        // Live 3D Rotating Preview in top-right
        int px0 = leftPos + 190, py0 = topPos + 18, px1 = leftPos + 352, py1 = topPos + 98;
        preview.render(gui, menu.getTemplateConfig(), px0, py0, px1, py1);

        // Draw part + vehicle slot boxes + clear status markers
        int[] slotX = {12, 12, 12, 12, 40, 40, 40, 40};
        int[] slotY = {22, 42, 62, 82, 22, 42, 62, 82};
        for (int i = 0; i < 8; i++) {
            int sx = leftPos + slotX[i] - 1;
            int sy = topPos + slotY[i] - 1;
            boolean filled = !menu.getWorkbenchContainer().getItem(i).isEmpty();
            gui.fill(sx, sy, sx + 18, sy + 18, i == 7 ? 0xFF2D2218 : 0xFF1F2633);
            gui.outline(sx, sy, 18, 18, i == 7 ? 0xFFFFB703 : (filled ? 0xFF06D6A0 : 0xFF4B5B73));
        }

        // Player inventory grid background
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int sx = leftPos + 13 + col * 18;
                int sy = topPos + 129 + row * 18;
                gui.fill(sx, sy, sx + 18, sy + 18, 0xFF1A202B);
                gui.outline(sx, sy, 18, 18, 0xFF354152);
            }
        }
        for (int col = 0; col < 9; col++) {
            int sx = leftPos + 13 + col * 18;
            int sy = topPos + 187;
            gui.fill(sx, sy, sx + 18, sy + 18, 0xFF1A202B);
            gui.outline(sx, sy, 18, 18, 0xFF45546A);
        }

        super.extractRenderState(gui, mouseX, mouseY, partialTick);

        // Checklist of the 7 parts next to the slots
        VehicleType t = menu.getTemplateConfig().type();
        for (int i = 0; i < VehicleConfig.SLOT_COUNT; i++) {
            boolean hasPart = !menu.getWorkbenchContainer().getItem(i).isEmpty();
            String label = (hasPart ? "✓ " : "○ ") + VehicleConfig.slotLabel(t, i);
            gui.text(this.font, label, leftPos + 64, topPos + 22 + i * 11, hasPart ? 0xFF06D6A0 : 0xFF90A4AE, false);
        }
        gui.text(this.font, "★ Fahrzeug-Slot (Gold)", leftPos + 64, topPos + 101, 0xFFFFD166, false);

        // Color swatches overlay
        int bx = this.leftPos + 190;
        int by = this.topPos + 104;
        for (int i = 0; i < PALETTE.length; i++) {
            int sx = bx + i * 23;
            gui.fill(sx + 2, by + 66, sx + 18, by + 76, 0xFF000000 | PALETTE[i]);
            if (PALETTE[i] == menu.getTemplateConfig().appearance().primaryColor()) {
                gui.outline(sx, by + 64, 20, 14, 0xFFFFFFFF);
            }
        }

        VehicleStats stats = VehicleStats.compute(menu.getTemplateConfig());
        gui.text(this.font, String.format("%.0f km/h | %.1f PS | %dG",
                stats.topSpeedKmh(), stats.peakPowerHp(), stats.gearCount()),
                px0 + 4, py0 + 4, 0xFF4CC9F0, true);
    }
}
