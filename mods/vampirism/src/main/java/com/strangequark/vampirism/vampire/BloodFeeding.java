package com.strangequark.vampirism.vampire;

import com.strangequark.vampirism.entity.VampireEntity;
import com.strangequark.vampirism.item.BloodSiphonItem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class BloodFeeding {
    private static final int FEED_CHANNEL_TICKS = 60;
    private static final int FEED_DRINK_INTERVAL_TICKS = 20;
    private static final int SIPHON_POSE_TICKS = 12;
    private static final double MAX_FEED_DISTANCE_SQUARED = 9.0D;
    private static final Map<UUID, FeedingSession> FEEDING_SESSIONS = new HashMap<>();
    private static final Map<UUID, Integer> SIPHON_POSES = new HashMap<>();

    private BloodFeeding() {
    }

    public static void register() {
        UseItemCallback.EVENT.register(BloodFeeding::preventVampireFoodUse);
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> handleEntityUse(player, world, hand, entity));
        ServerTickEvents.END_LEVEL_TICK.register(BloodFeeding::tickWorld);
    }

    private static InteractionResult preventVampireFoodUse(Player player, Level world, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (VampireData.isVampire(player) && isBlockedVampireFood(stack)) {
            return InteractionResult.FAIL;
        }

        return InteractionResult.PASS;
    }

    private static boolean isBlockedVampireFood(ItemStack stack) {
        return stack.has(DataComponents.FOOD) && !stack.is(Items.GOLDEN_APPLE);
    }

    private static InteractionResult handleEntityUse(Player player, Level world, InteractionHand hand, Entity entity) {
        if (!(entity instanceof LivingEntity target) || player.isSpectator()) {
            return InteractionResult.PASS;
        }

        ItemStack stack = player.getItemInHand(hand);
        if (BloodSiphonItem.isSiphon(stack)) {
            if (world.isClientSide()) {
                if (canSiphonTarget(player, target)) {
                    BloodDrainClientState.suppressNextSwing();
                    return InteractionResult.SUCCESS;
                }

                return InteractionResult.PASS;
            }

            return player instanceof ServerPlayer serverPlayer
                    ? BloodSiphonItem.trySiphon(serverPlayer, target)
                    : InteractionResult.PASS;
        }

        if (stack.isEmpty() && canDirectFeedTarget(player, target)) {
            if (world.isClientSide()) {
                BloodDrainClientState.suppressNextSwing();
                return InteractionResult.SUCCESS;
            }

            if (player instanceof ServerPlayer serverPlayer) {
                startFeeding(serverPlayer, target);
                return InteractionResult.SUCCESS_SERVER;
            }
        }

        if (shouldBlockVampireMerchantInteraction(player, target)) {
            return InteractionResult.FAIL;
        }

        return InteractionResult.PASS;
    }

    private static void startFeeding(ServerPlayer player, LivingEntity target) {
        if (FEEDING_SESSIONS.containsKey(player.getUUID())) {
            return;
        }

        FEEDING_SESSIONS.put(player.getUUID(), new FeedingSession(target.getUUID()));
        VampireData.setDirectFeeding(player, true);
    }

    public static void startSiphonPose(ServerPlayer player) {
        SIPHON_POSES.put(player.getUUID(), SIPHON_POSE_TICKS);
        VampireData.setSiphoningBlood(player, true);
    }

    private static void tickWorld(ServerLevel world) {
        for (ServerPlayer player : world.players()) {
            if (VampireData.isVampire(player)) {
                BloodThirst.tickVampire(player);
            }

            FeedingSession session = FEEDING_SESSIONS.get(player.getUUID());
            if (session != null && !tickFeedingSession(world, player, session)) {
                FEEDING_SESSIONS.remove(player.getUUID());
                VampireData.setDirectFeeding(player, false);
            } else if (session == null && VampireData.isDirectFeeding(player)) {
                VampireData.setDirectFeeding(player, false);
            }

            tickSiphonPose(player);
        }
    }

    private static void tickSiphonPose(ServerPlayer player) {
        Integer ticksLeft = SIPHON_POSES.get(player.getUUID());
        if (ticksLeft == null) {
            if (VampireData.isSiphoningBlood(player)) {
                VampireData.setSiphoningBlood(player, false);
            }
            return;
        }

        if (ticksLeft <= 1 || !player.isAlive() || player.isSpectator() || VampireData.isBatForm(player)) {
            SIPHON_POSES.remove(player.getUUID());
            VampireData.setSiphoningBlood(player, false);
            return;
        }

        SIPHON_POSES.put(player.getUUID(), ticksLeft - 1);
    }

    private static boolean tickFeedingSession(ServerLevel world, ServerPlayer player, FeedingSession session) {
        if (session.isComplete() || !VampireData.isVampire(player) || !player.isAlive() || player.isSpectator()) {
            return false;
        }

        Entity entity = world.getEntity(session.targetUuid());
        if (!(entity instanceof LivingEntity target) || !canDirectFeed(player, target)) {
            return false;
        }

        if (player.distanceToSqr(target) > MAX_FEED_DISTANCE_SQUARED || BloodThirst.isFull(player)) {
            return false;
        }

        if (session.shouldDrink() && !drinkFromTarget(world, player, target)) {
            return false;
        }

        session.tick();
        return !session.isComplete() && target.isAlive() && !BloodThirst.isFull(player);
    }

    private static boolean drinkFromTarget(ServerLevel world, ServerPlayer player, LivingEntity target) {
        BloodType bloodType = BloodType.fromEntity(target);
        int targetWholeHealth = (int) target.getHealth();
        if (targetWholeHealth <= 0) {
            return false;
        }

        int amount = Math.min(bloodType.directDrinkAmount(), BloodThirst.MAX_BLOOD - player.getFoodData().getFoodLevel());
        amount = Math.min(amount, targetWholeHealth);
        if (amount <= 0) {
            return false;
        }

        target.setInvulnerableTime(0);
        target.hurtTime = 0;
        boolean damaged = target instanceof ServerPlayer targetPlayer
                ? targetPlayer.hurtServer(world, world.damageSources().playerAttack(player), amount)
                : target.hurtServer(world, world.damageSources().generic(), amount);
        if (!damaged) {
            return false;
        }

        BloodThirst.addBlood(player, amount, bloodType.saturationModifier());
        BloodDrainReactions.reactToDrain(player, target);
        world.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.HONEY_DRINK,
                SoundSource.PLAYERS,
                0.45F,
                0.8F
        );

        return true;
    }

    private static boolean canDirectFeed(Player player, LivingEntity target) {
        return player instanceof ServerPlayer
                && VampireData.isVampire(player)
                && !VampireData.isBatForm(player)
                && !player.isCreative()
                && !player.isSpectator()
                && player.isAlive()
                && canDirectFeedTarget(player, target);
    }

    public static boolean canSiphon(Player player, LivingEntity target) {
        return player instanceof ServerPlayer
                && !VampireData.isBatForm(player)
                && !player.isSpectator()
                && canSiphonTarget(player, target);
    }

    private static boolean canSiphonTarget(Player player, LivingEntity target) {
        return !player.isSpectator()
                && !VampireData.isBatForm(player)
                && !(target instanceof Player)
                && (canFeedFromTarget(player, target) || target instanceof VampireEntity);
    }

    private static boolean canDirectFeedTarget(Player player, LivingEntity target) {
        return VampireData.isVampire(player)
                && !VampireData.isBatForm(player)
                && !player.isCreative()
                && !player.isSpectator()
                && player.isAlive()
                && !BloodThirst.isFull(player)
                && canFeedFromTarget(player, target);
    }

    private static boolean shouldBlockVampireMerchantInteraction(Player player, LivingEntity target) {
        return VampireData.isVampire(player) && target instanceof AbstractVillager;
    }

    private static boolean canFeedFromTarget(Player player, LivingEntity target) {
        return target != player
                && target.isAlive()
                && BloodType.fromEntity(target) != null;
    }

    private static final class FeedingSession {
        private final UUID targetUuid;
        private int ticksElapsed;

        private FeedingSession(UUID targetUuid) {
            this.targetUuid = targetUuid;
        }

        private UUID targetUuid() {
            return this.targetUuid;
        }

        private boolean shouldDrink() {
            return this.ticksElapsed % FEED_DRINK_INTERVAL_TICKS == 0;
        }

        private boolean isComplete() {
            return this.ticksElapsed >= FEED_CHANNEL_TICKS;
        }

        private void tick() {
            this.ticksElapsed++;
        }
    }
}
