package com.miniracer.command;

import com.miniracer.config.VehicleConfig;
import com.miniracer.config.VehiclePresets;
import com.miniracer.config.VehicleType;
import com.miniracer.entity.AbstractRacingVehicleEntity;
import com.miniracer.registry.ModDataComponents;
import com.miniracer.registry.ModEntities;
import com.miniracer.registry.ModItems;
import com.miniracer.track.IndoorTrackBuilder;
import com.miniracer.track.OutdoorTrackBuilder;
import com.miniracer.track.RaceController;
import com.miniracer.track.TrackManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class MiniRacerCommands {
    private MiniRacerCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("miniracer")
                .then(Commands.literal("kit")
                        .executes(ctx -> giveKit(ctx.getSource())))
                .then(Commands.literal("spawn")
                        .then(Commands.literal("kart")
                                .executes(ctx -> spawnVehicle(ctx.getSource(), VehicleType.KART, null))
                                .then(Commands.argument("preset", StringArgumentType.word())
                                        .executes(ctx -> spawnVehicle(ctx.getSource(), VehicleType.KART, StringArgumentType.getString(ctx, "preset")))))
                        .then(Commands.literal("pitbike")
                                .executes(ctx -> spawnVehicle(ctx.getSource(), VehicleType.PITBIKE, null))
                                .then(Commands.argument("preset", StringArgumentType.word())
                                        .executes(ctx -> spawnVehicle(ctx.getSource(), VehicleType.PITBIKE, StringArgumentType.getString(ctx, "preset"))))))
                .then(Commands.literal("track")
                        .then(trackSubcommand("indoor", TrackManager.TrackKind.INDOOR))
                        .then(trackSubcommand("outdoor", TrackManager.TrackKind.OUTDOOR)))
                .then(Commands.literal("leaderboard")
                        .then(Commands.literal("indoor").executes(ctx -> showLeaderboard(ctx.getSource(), TrackManager.TrackKind.INDOOR)))
                        .then(Commands.literal("outdoor").executes(ctx -> showLeaderboard(ctx.getSource(), TrackManager.TrackKind.OUTDOOR))))
        );
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> trackSubcommand(
            String literal, TrackManager.TrackKind kind) {
        return Commands.literal(literal)
                .then(Commands.literal("build")
                        .executes(ctx -> buildTrack(ctx.getSource(), kind)))
                .then(Commands.literal("tp")
                        .executes(ctx -> tpTrack(ctx.getSource(), kind, false, 3)))
                .then(Commands.literal("race")
                        .executes(ctx -> tpTrack(ctx.getSource(), kind, true, 3))
                        .then(Commands.argument("laps", IntegerArgumentType.integer(1, 50))
                                .executes(ctx -> tpTrack(ctx.getSource(), kind, true, IntegerArgumentType.getInteger(ctx, "laps")))));
    }

    private static int buildTrack(CommandSourceStack src, TrackManager.TrackKind kind) {
        ServerLevel level = src.getLevel();
        ServerPlayer player = src.getPlayer();
        BlockPos origin = player != null
                ? BlockPos.containing(player.getX() + 4, Math.max(64, Math.floor(player.getY())), player.getZ() + 4)
                : (kind == TrackManager.TrackKind.INDOOR ? new BlockPos(200, 100, 200) : new BlockPos(500, 100, 200));

        if (kind == TrackManager.TrackKind.INDOOR) {
            IndoorTrackBuilder.build(level, origin, player);
        } else {
            OutdoorTrackBuilder.build(level, origin, player);
        }
        src.sendSuccess(() -> Component.literal("§a[MiniRacer] §fBaue " + kind.displayName + " bei " + origin.toShortString()), true);
        return 1;
    }

    private static int tpTrack(CommandSourceStack src, TrackManager.TrackKind kind, boolean startRace, int laps) {
        ServerPlayer player = src.getPlayer();
        if (player == null) return 0;
        RaceController.ensureTrackAndTeleport(player, kind, startRace, laps);
        return 1;
    }

    private static int spawnVehicle(CommandSourceStack src, VehicleType type, String presetId) {
        ServerPlayer player = src.getPlayer();
        if (player == null) return 0;
        ServerLevel level = src.getLevel();

        VehiclePresets.Preset preset = presetId != null ? VehiclePresets.byId(presetId) : null;
        VehicleConfig cfg = (preset != null && preset.config().type() == type)
                ? preset.config()
                : VehicleConfig.defaultFor(type);

        AbstractRacingVehicleEntity entity = type == VehicleType.KART
                ? ModEntities.KART.create(level, EntitySpawnReason.COMMAND)
                : ModEntities.PITBIKE.create(level, EntitySpawnReason.COMMAND);
        if (entity == null) return 0;

        entity.snapTo(player.getX() + 1.5, player.getY(), player.getZ() + 1.5, player.getYRot(), 0f);
        entity.setVehicleConfig(cfg);
        level.addFreshEntity(entity);
        src.sendSuccess(() -> Component.literal("§a[MiniRacer] §f" + cfg.appearance().customName() + " gespawnt!"), false);
        return 1;
    }

    private static int giveKit(CommandSourceStack src) {
        ServerPlayer player = src.getPlayer();
        if (player == null) return 0;
        player.getInventory().add(new ItemStack(ModItems.HANDBOOK));
        player.getInventory().add(new ItemStack(ModItems.RACING_WRENCH));
        player.getInventory().add(new ItemStack(ModItems.VEHICLE_WORKBENCH));
        player.getInventory().add(new ItemStack(ModItems.INDOOR_TRACK_TOOL));
        player.getInventory().add(new ItemStack(ModItems.OUTDOOR_TRACK_TOOL));

        ItemStack kart = new ItemStack(ModItems.KART);
        kart.set(ModDataComponents.VEHICLE_CONFIG, VehiclePresets.KART_ROTAX_PRO.config());
        player.getInventory().add(kart);

        ItemStack bike = new ItemStack(ModItems.PITBIKE);
        bike.set(ModDataComponents.VEHICLE_CONFIG, VehiclePresets.PITBIKE_SUPERMOTO_160.config());
        player.getInventory().add(bike);

        src.sendSuccess(() -> Component.literal("§a[MiniRacer] §fStarter-Kit (Schluessel, Werkbank, Strecken-Tools, Kart & Pitbike) erhalten!"), false);
        return 1;
    }

    private static int showLeaderboard(CommandSourceStack src, TrackManager.TrackKind kind) {
        List<TrackManager.LapEntry> entries = TrackManager.get(src.getLevel()).getLeaderboard(kind, 10);
        src.sendSuccess(() -> Component.literal("§6=== Bestenliste: " + kind.displayName + " ==="), false);
        if (entries.isEmpty()) {
            src.sendSuccess(() -> Component.literal("§7Noch keine Rundenzeiten aufgezeichnet."), false);
            return 1;
        }
        int rank = 1;
        for (TrackManager.LapEntry e : entries) {
            final int r = rank++;
            src.sendSuccess(() -> Component.literal(String.format("§e#%d §f%s §7[%s - %s] §b%s",
                    r, e.playerName(), e.vehicleType().toUpperCase(), e.vehicleName(), RaceController.formatMs(e.lapMs()))), false);
        }
        return 1;
    }
}
