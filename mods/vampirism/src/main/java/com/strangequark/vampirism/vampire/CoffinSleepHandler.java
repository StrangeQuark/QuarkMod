package com.strangequark.vampirism.vampire;

import com.strangequark.vampirism.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.entity.player.Player;

public final class CoffinSleepHandler {
    private static final long DAY_LENGTH = 24_000L;
    private static final long NIGHT_START = 13_000L;

    private CoffinSleepHandler() {
    }

    public static void setSpawnPoint(ServerPlayer player, ServerLevel world, BlockPos pos) {
        player.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(world.dimension(), pos, player.getYRot(), player.getXRot()), false), true);
    }

    public static boolean isDaySleepTime(ServerLevel world) {
        return Math.floorMod(world.getDefaultClockTime(), DAY_LENGTH) < NIGHT_START;
    }

    public static boolean shouldSuppressDayWake(Player player) {
        return player instanceof ServerPlayer serverPlayer
                && isDaySleepTime(serverPlayer.level())
                && isCoffinSleeper(serverPlayer);
    }

    public static boolean isCoffinSleeper(Player player) {
        return player.isSleeping()
                && player.getSleepingPos()
                .map(pos -> ModBlocks.isCoffin(player.level().getBlockState(pos)))
                .orElse(false);
    }

    public static long nextNightTime(long timeOfDay) {
        long dayStart = timeOfDay - Math.floorMod(timeOfDay, DAY_LENGTH);
        long nightTime = dayStart + NIGHT_START;
        return nightTime > timeOfDay ? nightTime : nightTime + DAY_LENGTH;
    }
}
