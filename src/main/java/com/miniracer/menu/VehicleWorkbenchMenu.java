package com.miniracer.menu;

import com.miniracer.block.VehicleWorkbenchBlockEntity;
import com.miniracer.config.VehicleConfig;
import com.miniracer.config.VehicleType;
import com.miniracer.item.VehicleItem;
import com.miniracer.item.VehiclePartItem;
import com.miniracer.network.ModNetworking;
import com.miniracer.registry.ModBlocks;
import com.miniracer.registry.ModDataComponents;
import com.miniracer.registry.ModItems;
import com.miniracer.registry.ModMenus;
import com.miniracer.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Container menu for the Vehicle Assembly Workbench:
 *  - Slots 0..6: 7 modular parts (validated against vehicle type & slot index)
 *  - Slot 7:     Completed / target Kart or Pitbike item
 */
public class VehicleWorkbenchMenu extends AbstractContainerMenu {
    public record OpeningData(BlockPos pos, VehicleConfig template) {
        public static final StreamCodec<RegistryFriendlyByteBuf, OpeningData> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, OpeningData::pos,
                VehicleConfig.STREAM_CODEC, OpeningData::template,
                OpeningData::new
        );
    }

    private final Container container;
    private final ContainerLevelAccess access;
    private VehicleConfig templateConfig;

    public VehicleWorkbenchMenu(int syncId, Inventory playerInv, OpeningData data) {
        this(syncId, playerInv, new SimpleContainer(VehicleWorkbenchBlockEntity.SIZE), ContainerLevelAccess.NULL, data.template());
    }

    public VehicleWorkbenchMenu(int syncId, Inventory playerInv, Container container, ContainerLevelAccess access, VehicleConfig initialTemplate) {
        super(ModMenus.VEHICLE_WORKBENCH, syncId);
        checkContainerSize(container, VehicleWorkbenchBlockEntity.SIZE);
        this.container = container;
        this.access = access;
        this.templateConfig = initialTemplate.sanitized();
        container.startOpen(playerInv.player);

        // 7 part slots arranged in left column + center rack
        int[] slotX = {12, 12, 12, 12, 40, 40, 40};
        int[] slotY = {22, 42, 62, 82, 22, 42, 62};
        for (int i = 0; i < VehicleConfig.SLOT_COUNT; i++) {
            final int idx = i;
            this.addSlot(new Slot(container, idx, slotX[idx], slotY[idx]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof VehiclePartItem part
                            && part.getVehicleType() == templateConfig.type()
                            && part.getSlotIndex() == idx;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }

        // Slot 7: Vehicle assembly / disassembly slot
        this.addSlot(new Slot(container, 7, 40, 82) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof VehicleItem;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Standard player inventory (below workbench UI area)
        this.addStandardInventorySlots(playerInv, 14, 130);
    }

    public VehicleConfig getTemplateConfig() {
        return templateConfig;
    }

    public void setTemplateConfig(VehicleConfig cfg) {
        this.templateConfig = cfg.sanitized();
    }

    public Container getWorkbenchContainer() {
        return container;
    }

    public void handleAction(ServerPlayer player, ModNetworking.WorkbenchAction action, VehicleConfig clientTemplate) {
        this.templateConfig = clientTemplate.sanitized();
        if (container instanceof VehicleWorkbenchBlockEntity be) {
            be.setTemplateConfig(this.templateConfig);
        }

        switch (action) {
            case UPDATE_TEMPLATE -> {
                ItemStack existing = container.getItem(7);
                if (existing.getItem() instanceof VehicleItem vi && vi.getVehicleType() == templateConfig.type()) {
                    VehicleConfig cur = vi.getConfig(existing);
                    existing.set(ModDataComponents.VEHICLE_CONFIG, cur
                            .withTuning(templateConfig.tuning())
                            .withAppearance(templateConfig.appearance()));
                    container.setChanged();
                }
            }
            case ASSEMBLE -> {
                VehicleType targetType = templateConfig.type();
                ItemStack vehicleSlot = container.getItem(7);
                if (vehicleSlot.isEmpty()) {
                    // Require all 7 matching part items in slots 0..6
                    int[] partOrdinals = new int[VehicleConfig.SLOT_COUNT];
                    for (int i = 0; i < VehicleConfig.SLOT_COUNT; i++) {
                        ItemStack s = container.getItem(i);
                        if (!(s.getItem() instanceof VehiclePartItem part)
                                || part.getVehicleType() != targetType
                                || part.getSlotIndex() != i) {
                            return;
                        }
                        partOrdinals[i] = part.getPartOrdinal();
                    }
                    for (int i = 0; i < VehicleConfig.SLOT_COUNT; i++) {
                        container.removeItem(i, 1);
                    }
                    VehicleConfig built = new VehicleConfig(
                            targetType,
                            partOrdinals[0], partOrdinals[1], partOrdinals[2], partOrdinals[3],
                            partOrdinals[4], partOrdinals[5], partOrdinals[6],
                            templateConfig.tuning(), templateConfig.appearance()
                    ).sanitized();
                    ItemStack out = new ItemStack(targetType == VehicleType.KART ? ModItems.KART : ModItems.PITBIKE);
                    out.set(ModDataComponents.VEHICLE_CONFIG, built);
                    container.setItem(7, out);
                    this.templateConfig = built;
                    player.level().playSound(null, player.blockPosition(), ModSounds.WRENCH_TUNE, SoundSource.PLAYERS, 0.9f, 1.0f);
                } else if (vehicleSlot.getItem() instanceof VehicleItem vi && vi.getVehicleType() == targetType) {
                    // Upgrade / swap any inserted parts + apply tuning/appearance onto existing vehicle
                    VehicleConfig merged = vi.getConfig(vehicleSlot)
                            .withTuning(templateConfig.tuning())
                            .withAppearance(templateConfig.appearance());
                    for (int i = 0; i < VehicleConfig.SLOT_COUNT; i++) {
                        ItemStack partStack = container.getItem(i);
                        if (partStack.getItem() instanceof VehiclePartItem part
                                && part.getVehicleType() == targetType
                                && part.getSlotIndex() == i) {
                            int oldOrd = merged.getSlot(i);
                            merged = merged.withSlot(i, part.getPartOrdinal());
                            container.setItem(i, new ItemStack(ModItems.partItemFor(targetType, i, oldOrd)));
                        }
                    }
                    vehicleSlot.set(ModDataComponents.VEHICLE_CONFIG, merged);
                    this.templateConfig = merged;
                    container.setChanged();
                    player.level().playSound(null, player.blockPosition(), ModSounds.WRENCH_TUNE, SoundSource.PLAYERS, 0.9f, 1.15f);
                }
            }
            case DISASSEMBLE -> {
                ItemStack vehicleSlot = container.getItem(7);
                if (!(vehicleSlot.getItem() instanceof VehicleItem vi)) {
                    return;
                }
                for (int i = 0; i < VehicleConfig.SLOT_COUNT; i++) {
                    if (!container.getItem(i).isEmpty()) {
                        return; // part slots must be clear before disassembling
                    }
                }
                VehicleConfig cfg = vi.getConfig(vehicleSlot);
                container.setItem(7, ItemStack.EMPTY);
                for (int i = 0; i < VehicleConfig.SLOT_COUNT; i++) {
                    container.setItem(i, new ItemStack(ModItems.partItemFor(cfg.type(), i, cfg.getSlot(i))));
                }
                this.templateConfig = cfg;
                player.level().playSound(null, player.blockPosition(), ModSounds.WRENCH_TUNE, SoundSource.PLAYERS, 0.9f, 0.85f);
            }
            case QUICK_BUILD -> {
                if (!player.getAbilities().instabuild) {
                    return; // Creative quick-build directly creates the configured vehicle
                }
                if (!container.getItem(7).isEmpty()) {
                    return;
                }
                VehicleConfig built = templateConfig.sanitized();
                ItemStack out = new ItemStack(built.type() == VehicleType.KART ? ModItems.KART : ModItems.PITBIKE);
                out.set(ModDataComponents.VEHICLE_CONFIG, built);
                container.setItem(7, out);
                player.level().playSound(null, player.blockPosition(), ModSounds.WRENCH_TUNE, SoundSource.PLAYERS, 0.9f, 1.2f);
            }
        }
        if (container instanceof VehicleWorkbenchBlockEntity be) {
            be.setTemplateConfig(this.templateConfig);
        }
        broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack raw = slot.getItem();
            copy = raw.copy();
            if (index < VehicleWorkbenchBlockEntity.SIZE) {
                if (!this.moveItemStackTo(raw, VehicleWorkbenchBlockEntity.SIZE, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(raw, 0, VehicleWorkbenchBlockEntity.SIZE, false)) {
                return ItemStack.EMPTY;
            }
            if (raw.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, ModBlocks.VEHICLE_WORKBENCH);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.container.stopOpen(player);
    }
}
