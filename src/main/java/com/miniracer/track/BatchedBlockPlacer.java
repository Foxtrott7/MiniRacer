package com.miniracer.track;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Chunk-safe batched block placement queue so large track complexes build smoothly
 * over a few ticks with zero server freeze.
 */
public final class BatchedBlockPlacer {
    private BatchedBlockPlacer() {}

    public record Placement(BlockPos pos, BlockState state) {}

    private static final class Job {
        final ServerLevel level;
        final List<Placement> blocks;
        final UUID notifyPlayer;
        final String label;
        final Runnable onComplete;
        int cursor = 0;
        int lastPct = 0;

        Job(ServerLevel level, List<Placement> blocks, UUID notifyPlayer, String label, Runnable onComplete) {
            this.level = level;
            this.blocks = blocks;
            this.notifyPlayer = notifyPlayer;
            this.label = label;
            this.onComplete = onComplete;
        }
    }

    private static final List<Job> ACTIVE_JOBS = new ArrayList<>();
    private static final int BLOCKS_PER_TICK = 16000;

    public static void enqueue(ServerLevel level, List<Placement> blocks, ServerPlayer notifyPlayer, String label, Runnable onComplete) {
        ACTIVE_JOBS.add(new Job(level, blocks, notifyPlayer != null ? notifyPlayer.getUUID() : null, label, onComplete));
    }

    public static void tick(MinecraftServer server) {
        if (ACTIVE_JOBS.isEmpty()) return;
        Iterator<Job> it = ACTIVE_JOBS.iterator();
        while (it.hasNext()) {
            Job job = it.next();
            int end = Math.min(job.blocks.size(), job.cursor + BLOCKS_PER_TICK);
            for (int i = job.cursor; i < end; i++) {
                Placement p = job.blocks.get(i);
                job.level.setBlock(p.pos(), p.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            job.cursor = end;
            int pct = job.blocks.isEmpty() ? 100 : (job.cursor * 100) / job.blocks.size();
            if (pct >= job.lastPct + 25 && pct < 100 && job.notifyPlayer != null) {
                job.lastPct = pct;
                ServerPlayer sp = server.getPlayerList().getPlayer(job.notifyPlayer);
                if (sp != null) {
                    sp.sendSystemMessage(Component.literal("§e[MiniRacer] §7Baue " + job.label + "... " + pct + "%"));
                }
            }
            if (job.cursor >= job.blocks.size()) {
                it.remove();
                if (job.onComplete != null) {
                    job.onComplete.run();
                }
            }
        }
    }
}
