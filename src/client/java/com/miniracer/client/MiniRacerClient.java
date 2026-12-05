package com.miniracer.client;

import com.miniracer.MiniRacerMod;
import com.miniracer.client.audio.VehicleSoundController;
import com.miniracer.client.gui.HandbookScreen;
import com.miniracer.client.gui.VehicleConfiguratorScreen;
import com.miniracer.client.gui.VehicleWorkbenchScreen;
import com.miniracer.client.hud.RacingHudOverlay;
import com.miniracer.client.input.MiniRacerKeyMappings;
import com.miniracer.client.render.KartModel;
import com.miniracer.client.render.KartRenderer;
import com.miniracer.client.render.PitbikeModel;
import com.miniracer.client.render.PitbikeRenderer;
import com.miniracer.entity.AbstractRacingVehicleEntity;
import com.miniracer.item.HandbookItem;
import com.miniracer.network.ModNetworking;
import com.miniracer.registry.ModEntities;
import com.miniracer.registry.ModMenus;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;

public class MiniRacerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModelLayerRegistry.registerModelLayer(KartModel.LAYER_LOCATION, KartModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(PitbikeModel.LAYER_LOCATION, PitbikeModel::createBodyLayer);

        EntityRendererRegistry.register(ModEntities.KART, KartRenderer::new);
        EntityRendererRegistry.register(ModEntities.PITBIKE, PitbikeRenderer::new);

        MenuScreens.register(ModMenus.VEHICLE_WORKBENCH, VehicleWorkbenchScreen::new);

        MiniRacerKeyMappings.register();
        RacingHudOverlay.register();

        AbstractRacingVehicleEntity.clientTelemetryHook = ClientPlayNetworking::send;
        HandbookItem.openClientHandbook = () -> Minecraft.getInstance().setScreenAndShow(new HandbookScreen(null));

        ClientTickEvents.END_CLIENT_TICK.register(VehicleSoundController::tick);

        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.OpenVehicleConfigPayload.TYPE, (payload, ctx) -> {
            Minecraft.getInstance().setScreenAndShow(new VehicleConfiguratorScreen(payload.entityId(), payload.config()));
        });

        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.RaceHudSyncPayload.TYPE, (payload, ctx) -> {
            RacingHudOverlay.updateRaceHud(payload);
        });

        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.VehicleEventPayload.TYPE, (payload, ctx) -> {
            VehicleSoundController.handleEvent(Minecraft.getInstance(), payload);
        });

        MiniRacerMod.LOGGER.info("MiniRacer Client initialized.");
    }
}
