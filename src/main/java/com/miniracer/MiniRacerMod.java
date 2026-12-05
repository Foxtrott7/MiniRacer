package com.miniracer;

import com.miniracer.command.MiniRacerCommands;
import com.miniracer.item.TrackToolItem;
import com.miniracer.network.ModNetworking;
import com.miniracer.registry.ModBlockEntities;
import com.miniracer.registry.ModBlocks;
import com.miniracer.registry.ModCreativeTabs;
import com.miniracer.registry.ModDataComponents;
import com.miniracer.registry.ModEntities;
import com.miniracer.registry.ModItems;
import com.miniracer.registry.ModMenus;
import com.miniracer.registry.ModSounds;
import com.miniracer.track.BatchedBlockPlacer;
import com.miniracer.track.RaceController;
import com.miniracer.track.TrackManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MiniRacerMod implements ModInitializer {
    public static final String MOD_ID = "miniracer";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModDataComponents.init();
        ModSounds.init();
        ModBlocks.init();
        ModBlockEntities.init();
        ModEntities.init();
        ModMenus.init();
        ModItems.init();
        ModCreativeTabs.init();
        ModNetworking.initCommon();

        TrackToolItem.indoorHandler = (player, startRace) ->
                RaceController.ensureTrackAndTeleport(player, TrackManager.TrackKind.INDOOR, startRace, 3);
        TrackToolItem.outdoorHandler = (player, startRace) ->
                RaceController.ensureTrackAndTeleport(player, TrackManager.TrackKind.OUTDOOR, startRace, 3);

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            BatchedBlockPlacer.tick(server);
            RaceController.tick(server);
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                MiniRacerCommands.register(dispatcher));

        LOGGER.info("MiniRacer initialized ({} items, {} blocks).", ModItems.ALL_ITEMS.size(), ModBlocks.ALL_BLOCKS.size());
    }
}
