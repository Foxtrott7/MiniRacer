package com.miniracer.item;

import com.miniracer.config.VehicleConfig;
import com.miniracer.config.VehicleType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/**
 * Physical modular part item used in the Vehicle Assembly Workbench.
 */
public class VehiclePartItem extends Item {
    private final VehicleType vehicleType;
    private final int slotIndex;
    private final int partOrdinal;

    public VehiclePartItem(VehicleType vehicleType, int slotIndex, int partOrdinal, Properties properties) {
        super(properties);
        this.vehicleType = vehicleType;
        this.slotIndex = slotIndex;
        this.partOrdinal = partOrdinal;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public int getSlotIndex() {
        return slotIndex;
    }

    public int getPartOrdinal() {
        return partOrdinal;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.literal(vehicleType.displayName() + " - " + VehicleConfig.slotLabel(vehicleType, slotIndex))
                .withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.literal(VehicleConfig.partDisplayName(vehicleType, slotIndex, partOrdinal))
                .withStyle(ChatFormatting.GRAY));
    }
}
