package com.miniracer.client.input;

import com.miniracer.MiniRacerMod;
import com.miniracer.config.VehicleConfig;
import com.miniracer.entity.AbstractRacingVehicleEntity;
import com.miniracer.network.ModNetworking;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Input;

public final class MiniRacerKeyMappings {
    private MiniRacerKeyMappings() {}

    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(MiniRacerMod.id("controls"));

    public static KeyMapping SHIFT_UP;
    public static KeyMapping SHIFT_DOWN;
    public static KeyMapping TOGGLE_AUTOSHIFT;
    public static KeyMapping DRIFT_WHEELIE;
    public static KeyMapping OPEN_CONFIG;
    public static KeyMapping HORN_STARTER;

    public static Runnable openConfigScreenAction = null;

    public static void register() {
        SHIFT_UP = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.miniracer.shift_up", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, CATEGORY));
        SHIFT_DOWN = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.miniracer.shift_down", InputConstants.Type.KEYBOARD, InputConstants.KEY_F, CATEGORY));
        TOGGLE_AUTOSHIFT = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.miniracer.toggle_autoshift", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, CATEGORY));
        DRIFT_WHEELIE = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.miniracer.drift_wheelie", InputConstants.Type.KEYBOARD, InputConstants.KEY_SPACE, CATEGORY));
        OPEN_CONFIG = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.miniracer.open_config", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, CATEGORY));
        HORN_STARTER = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.miniracer.horn_starter", InputConstants.Type.KEYBOARD, InputConstants.KEY_H, CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(MiniRacerKeyMappings::onClientTick);
    }

    private static void onClientTick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        if (!(mc.player.getVehicle() instanceof AbstractRacingVehicleEntity vehicle)) return;

        if (mc.gui.screen() == null) {
            if (OPEN_CONFIG.consumeClick()) {
                mc.setScreenAndShow(new com.miniracer.client.gui.VehicleConfiguratorScreen(vehicle.getId(), vehicle.getVehicleConfig()));
                return;
            }
            if (TOGGLE_AUTOSHIFT.consumeClick()) {
                VehicleConfig cfg = vehicle.getVehicleConfig();
                boolean nextAuto = !cfg.tuning().autoShift();
                VehicleConfig updated = cfg.withTuning(cfg.tuning().withAutoShift(nextAuto));
                ClientPlayNetworking.send(new ModNetworking.UpdateVehicleConfigPayload(vehicle.getId(), updated));
                mc.player.sendOverlayMessage(Component.literal("§6[MiniRacer] §fSchaltung: §b" + (nextAuto ? "Automatik" : "Manuell (R/F)")));
            }
        }

        if (mc.gui.screen() != null) {
            vehicle.applyClientInput(com.miniracer.physics.VehicleInput.IDLE);
            return;
        }

        Input keys = mc.player.input.keyPresses;
        float throttle = keys.forward() ? 1.0f : 0.0f;
        float brake = keys.backward() ? 1.0f : 0.0f;
        float steer = 0.0f;
        if (keys.left()) steer -= 1.0f;  // left turns counter-clockwise (negative yaw in MC)
        if (keys.right()) steer += 1.0f; // right turns clockwise (positive yaw in MC)

        boolean driftOrWheelie = DRIFT_WHEELIE.isDown() || keys.jump();
        int shiftDelta = 0;
        if (SHIFT_UP.consumeClick()) shiftDelta += 1;
        if (SHIFT_DOWN.consumeClick()) shiftDelta -= 1;
        boolean horn = HORN_STARTER.isDown();

        vehicle.applyClientInput(new com.miniracer.physics.VehicleInput(
                throttle, brake, steer, driftOrWheelie, shiftDelta, horn));
    }
}
