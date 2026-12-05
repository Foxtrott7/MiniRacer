package com.miniracer.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/**
 * Motorsport wrench:
 *  - Right-click on Kart/Pitbike: opens live Configurator GUI
 *  - Shift + Right-click on Kart/Pitbike: picks up vehicle with full config preserved
 */
public class RacingWrenchItem extends Item {
    public RacingWrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.literal("Rechtsklick auf Fahrzeug: Konfigurator oeffnen").withStyle(ChatFormatting.GOLD));
        tooltip.accept(Component.literal("Shift + Rechtsklick: Fahrzeug einpacken").withStyle(ChatFormatting.GRAY));
    }
}
