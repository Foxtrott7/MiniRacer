package com.miniracer.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Illustrated in-game MiniRacer Motorsport Handbook explaining building, tuning,
 * driving physics, wheelies, and tracks.
 */
public class HandbookItem extends Item {
    public static Runnable openClientHandbook = () -> {};

    public HandbookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            openClientHandbook.run();
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.literal("Rechtsklick: Motorsport-Handbuch oeffnen").withStyle(ChatFormatting.GOLD));
        tooltip.accept(Component.literal("Anleitung fuer Bau, Tuning, Wheelies & Strecken").withStyle(ChatFormatting.GRAY));
    }
}
