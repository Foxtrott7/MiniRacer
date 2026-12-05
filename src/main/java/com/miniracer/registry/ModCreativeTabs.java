package com.miniracer.registry;

import com.miniracer.MiniRacerMod;
import com.miniracer.config.VehiclePresets;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTabs {
    private ModCreativeTabs() {}

    public static final CreativeModeTab MINIRACER_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            MiniRacerMod.id("miniracer"),
            FabricCreativeModeTab.builder()
                    .icon(() -> new ItemStack(ModItems.KART))
                    .title(Component.translatable("itemGroup.miniracer"))
                    .displayItems((ctx, output) -> {
                        // Ready-to-drive preset vehicles first
                        for (VehiclePresets.Preset preset : VehiclePresets.KART_PRESETS) {
                            ItemStack stack = new ItemStack(ModItems.KART);
                            stack.set(ModDataComponents.VEHICLE_CONFIG, preset.config());
                            output.accept(stack);
                        }
                        for (VehiclePresets.Preset preset : VehiclePresets.PITBIKE_PRESETS) {
                            ItemStack stack = new ItemStack(ModItems.PITBIKE);
                            stack.set(ModDataComponents.VEHICLE_CONFIG, preset.config());
                            output.accept(stack);
                        }
                        // All tools, blocks, and modular parts
                        for (Item item : ModItems.ALL_ITEMS) {
                            if (item != ModItems.KART && item != ModItems.PITBIKE) {
                                output.accept(item);
                            }
                        }
                    })
                    .build()
    );

    public static void init() {}
}
