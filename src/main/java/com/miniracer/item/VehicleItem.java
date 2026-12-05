package com.miniracer.item;

import com.miniracer.config.VehicleConfig;
import com.miniracer.config.VehicleStats;
import com.miniracer.config.VehicleType;
import com.miniracer.entity.AbstractRacingVehicleEntity;
import com.miniracer.registry.ModDataComponents;
import com.miniracer.registry.ModEntities;
import com.miniracer.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/**
 * Placeable Kart or Pitbike item carrying its full modular VehicleConfig as a DataComponent.
 */
public class VehicleItem extends Item {
    private final VehicleType vehicleType;

    public VehicleItem(VehicleType vehicleType, Properties properties) {
        super(properties);
        this.vehicleType = vehicleType;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public VehicleConfig getConfig(ItemStack stack) {
        VehicleConfig cfg = stack.get(ModDataComponents.VEHICLE_CONFIG);
        if (cfg != null && cfg.type() == vehicleType) {
            return cfg.sanitized();
        }
        return VehicleConfig.defaultFor(vehicleType);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = ctx.getItemInHand();
        BlockPos clicked = ctx.getClickedPos();
        Direction face = ctx.getClickedFace();
        Vec3 hit = ctx.getClickLocation();
        double spawnY = face == Direction.UP ? Math.max(hit.y, clicked.getY() + 1.0) : clicked.relative(face).getY();

        VehicleConfig cfg = getConfig(stack);
        AbstractRacingVehicleEntity entity = vehicleType == VehicleType.KART
                ? ModEntities.KART.create(serverLevel, net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE)
                : ModEntities.PITBIKE.create(serverLevel, net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE);
        if (entity == null) {
            return InteractionResult.FAIL;
        }
        float yaw = ctx.getPlayer() != null ? ctx.getPlayer().getYRot() : 0f;
        entity.snapTo(hit.x, spawnY, hit.z, yaw, 0f);
        entity.setVehicleConfig(cfg);
        serverLevel.addFreshEntity(entity);
        serverLevel.playSound(null, entity.blockPosition(), ModSounds.WRENCH_TUNE, SoundSource.PLAYERS, 0.8f, 1.0f);

        if (ctx.getPlayer() != null && !ctx.getPlayer().getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public Component getName(ItemStack stack) {
        VehicleConfig cfg = stack.get(ModDataComponents.VEHICLE_CONFIG);
        if (cfg != null && cfg.appearance().customName() != null && !cfg.appearance().customName().isBlank()) {
            return Component.literal(cfg.appearance().customName() + " #" + cfg.appearance().raceNumber());
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        VehicleConfig cfg = getConfig(stack);
        VehicleStats stats = VehicleStats.compute(cfg);
        tooltip.accept(Component.literal(String.format("%.0f km/h | %.1f PS | %.0f kg | %d-Gang",
                stats.topSpeedKmh(), stats.peakPowerHp(), stats.massKg(), stats.gearCount())).withStyle(ChatFormatting.GOLD));
        tooltip.accept(Component.literal("Motor: " + VehicleConfig.partDisplayName(vehicleType, 1, cfg.slot1())).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("Reifen: " + VehicleConfig.partDisplayName(vehicleType, 2, cfg.slot2())).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("Rechtsklick auf Boden zum Abstellen").withStyle(ChatFormatting.DARK_GRAY));
    }
}
