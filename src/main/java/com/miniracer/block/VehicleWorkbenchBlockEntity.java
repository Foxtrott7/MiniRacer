package com.miniracer.block;

import com.google.gson.JsonParser;
import com.miniracer.config.VehicleConfig;
import com.miniracer.config.VehicleType;
import com.miniracer.menu.VehicleWorkbenchMenu;
import com.miniracer.registry.ModBlockEntities;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 8-slot modular vehicle assembly workbench:
 * Slots 0..6 = 7 modular vehicle parts
 * Slot 7     = Assembled / disassembled Kart or Pitbike item
 */
public class VehicleWorkbenchBlockEntity extends BlockEntity implements Container, ExtendedMenuProvider<VehicleWorkbenchMenu.OpeningData> {
    public static final int SIZE = 8;
    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private VehicleConfig templateConfig = VehicleConfig.defaultFor(VehicleType.KART);

    public VehicleWorkbenchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VEHICLE_WORKBENCH, pos, state);
    }

    public VehicleConfig getTemplateConfig() {
        return templateConfig;
    }

    public void setTemplateConfig(VehicleConfig cfg) {
        this.templateConfig = cfg.sanitized();
        this.setChanged();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items.clear();
        ContainerHelper.loadAllItems(input, items);
        input.getString("template_config").ifPresent(json -> {
            try {
                VehicleConfig.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json))
                        .result()
                        .ifPresent(c -> this.templateConfig = c.sanitized());
            } catch (Exception ignored) {}
        });
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        VehicleConfig.CODEC.encodeStart(JsonOps.INSTANCE, templateConfig)
                .result()
                .ifPresent(el -> output.putString("template_config", el.toString()));
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack s : items) if (!s.isEmpty()) return false;
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack res = ContainerHelper.removeItem(items, slot, amount);
        if (!res.isEmpty()) setChanged();
        return res;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
        setChanged();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.miniracer.vehicle_workbench");
    }

    @Override
    public VehicleWorkbenchMenu.OpeningData getScreenOpeningData(ServerPlayer player) {
        return new VehicleWorkbenchMenu.OpeningData(this.worldPosition, this.templateConfig);
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new VehicleWorkbenchMenu(syncId, playerInventory, this, ContainerLevelAccess.create(level, worldPosition), templateConfig);
    }
}
