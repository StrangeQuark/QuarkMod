package com.strangequark.vampirism.behavior;

import com.strangequark.vampirism.vampire.VampireData;
import com.strangequark.vampirism.vampire.BloodDrainReactions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Monster;

public final class VampireBehavior {
    private static final int SUN_DAMAGE_INTERVAL_TICKS = 20;
    private static final float SUN_DAMAGE = 6.0F;
    private static final double HOSTILE_PACIFY_RANGE = 64.0D;

    private VampireBehavior() {
    }

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(VampireBehavior::tickWorld);
    }

    private static void tickWorld(ServerLevel world) {
        for (ServerPlayer player : world.getPlayers(VampireData::isVampire)) {
            damageInSunlight(world, player);
            pacifyHostileTargets(world, player);
        }
    }

    private static void damageInSunlight(ServerLevel world, ServerPlayer player) {
        if (player.tickCount % SUN_DAMAGE_INTERVAL_TICKS != 0 || !shouldTakeSunDamage(world, player)) {
            return;
        }

        player.igniteForSeconds(2.0F);
        player.hurtServer(world, world.damageSources().onFire(), SUN_DAMAGE);
    }

    private static boolean shouldTakeSunDamage(ServerLevel world, ServerPlayer player) {
        if (player.isCreative() || player.isSpectator() || player.isUnderWater()) {
            return false;
        }

        if (!world.isBrightOutside() || world.isRaining() || world.isThundering()) {
            return false;
        }

        BlockPos eyePos = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        return world.canSeeSkyFromBelowWater(eyePos);
    }

    private static void pacifyHostileTargets(ServerLevel world, ServerPlayer player) {
        for (Monster hostile : world.getEntitiesOfClass(
                Monster.class,
                player.getBoundingBox().inflate(HOSTILE_PACIFY_RANGE),
                hostile -> hostile.getTarget() == player && !BloodDrainReactions.isRetaliatingAgainst(hostile, player)
        )) {
            hostile.setTarget(null);
        }
    }
}
