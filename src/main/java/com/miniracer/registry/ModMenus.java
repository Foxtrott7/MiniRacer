package com.miniracer.registry;

import com.miniracer.MiniRacerMod;
import com.miniracer.menu.VehicleWorkbenchMenu;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {
    private ModMenus() {}

    public static final MenuType<VehicleWorkbenchMenu> VEHICLE_WORKBENCH = Registry.register(
            BuiltInRegistries.MENU,
            MiniRacerMod.id("vehicle_workbench"),
            new ExtendedMenuType<>(VehicleWorkbenchMenu::new, VehicleWorkbenchMenu.OpeningData.STREAM_CODEC)
    );

    public static void init() {}
}
