package com.miniracer.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Convenience item for building, teleporting to, or starting a race on the Indoor or Outdoor track.
 */
public class TrackToolItem extends Item {
    public static BiConsumer<ServerPlayer, Boolean> indoorHandler = (p, startRace) -> {};
    public static BiConsumer<ServerPlayer, Boolean> outdoorHandler = (p, startRace) -> {};

    private final boolean indoor;

    public TrackToolItem(boolean indoor, Properties properties) {
        super(properties);
        this.indoor = indoor;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            boolean startRace = player.isShiftKeyDown();
            if (indoor) {
                indoorHandler.accept(sp, startRace);
            } else {
                outdoorHandler.accept(sp, startRace);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.literal("Rechtsklick: Zur " + (indoor ? "Indoor" : "Outdoor") + "-Strecke (baut automatisch)").withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.literal("Shift + Rechtsklick: 3-Runden-Rennen starten").withStyle(ChatFormatting.GOLD));
    }
}
