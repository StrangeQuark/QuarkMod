package com.strangequark.vampirism.vampire;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ServerLevelData;

public final class VampireStartingEvents {
    private static final long MIDNIGHT_TIME = 18000L;

    private VampireStartingEvents() {
    }

    public static void register() {
        ServerLevelEvents.LOAD.register(VampireStartingEvents::startNewOverworldAtMidnight);
        ServerPlayerEvents.JOIN.register(VampireStartingEvents::startNewPlayerAsVampire);
    }

    private static void startNewOverworldAtMidnight(MinecraftServer server, ServerLevel world) {
        if (world.dimension() != Level.OVERWORLD || !VampirismGameRules.startAsVampire(world)) {
            return;
        }

        if (world.getLevelData() instanceof ServerLevelData properties && !properties.isInitialized()) {
            world.dimensionType().defaultClock().ifPresent(clock -> world.clockManager().setTotalTicks(clock, MIDNIGHT_TIME));
        }
    }

    private static void startNewPlayerAsVampire(ServerPlayer player) {
        if (!NewPlayerVampireStarter.shouldStartAsVampire(player)) {
            return;
        }

        VampireData.setVampire(player, true);
        NewPlayerVampireStarter.clear(player);
    }
}
