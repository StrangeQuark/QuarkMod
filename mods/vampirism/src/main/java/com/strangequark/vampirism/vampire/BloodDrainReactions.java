package com.strangequark.vampirism.vampire;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

public final class BloodDrainReactions {
    private static final int FLEE_HORIZONTAL_RANGE = 10;
    private static final int FLEE_VERTICAL_RANGE = 4;
    private static final double FLEE_SPEED = 1.45D;
    private static final double FLEE_PUSH = 0.55D;
    private static final int RETALIATION_TICKS = 200;
    private static final Map<UUID, Retaliation> RETALIATIONS = new HashMap<>();

    private BloodDrainReactions() {
    }

    public static void reactToDrain(ServerPlayer drainer, LivingEntity target) {
        if (target instanceof Mob mob && mob instanceof Enemy) {
            markRetaliating(mob, drainer);
            mob.setTarget(drainer);
            return;
        }

        if (target instanceof Animal animal) {
            fleeFrom(animal, drainer);
        }
    }

    public static boolean isRetaliatingAgainst(Mob mob, ServerPlayer player) {
        Retaliation retaliation = RETALIATIONS.get(mob.getUUID());
        if (retaliation == null) {
            return false;
        }

        if (mob.tickCount > retaliation.expiresAtAge()) {
            RETALIATIONS.remove(mob.getUUID());
            return false;
        }

        return retaliation.playerUuid().equals(player.getUUID());
    }

    private static void markRetaliating(Mob mob, ServerPlayer player) {
        RETALIATIONS.put(mob.getUUID(), new Retaliation(player.getUUID(), mob.tickCount + RETALIATION_TICKS));
    }

    private static void fleeFrom(PathfinderMob mob, ServerPlayer player) {
        Vec3 away = mob.position().subtract(player.position());
        if (away.horizontalDistanceSqr() < 1.0E-4D) {
            away = mob.getLookAngle();
        }

        Vec3 horizontalAway = new Vec3(away.x, 0.0D, away.z).normalize();
        mob.push(horizontalAway.scale(FLEE_PUSH).add(0.0D, 0.1D, 0.0D));

        Vec3 targetPos = DefaultRandomPos.getPosAway(mob, FLEE_HORIZONTAL_RANGE, FLEE_VERTICAL_RANGE, player.position());
        if (targetPos == null) {
            targetPos = mob.position().add(horizontalAway.scale(FLEE_HORIZONTAL_RANGE));
        }

        mob.getNavigation().moveTo(targetPos.x, targetPos.y, targetPos.z, FLEE_SPEED);
    }

    private record Retaliation(UUID playerUuid, int expiresAtAge) {
    }
}
