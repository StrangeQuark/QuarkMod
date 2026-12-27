package com.strangequark.vampirism.vampire;

import com.strangequark.vampirism.entity.VampiricBatEntity;
import com.strangequark.vampirism.network.ToggleBatFormPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class PlayerBatForm {
    public static final float WIDTH = 0.75F;
    public static final float HEIGHT = 0.75F;
    public static final float EYE_HEIGHT = 0.375F;
    public static final EntityDimensions DIMENSIONS = EntityDimensions.scalable(WIDTH, HEIGHT).withEyeHeight(EYE_HEIGHT);
    public static final double FLIGHT_DAMPING = VampiricBatEntity.MOVEMENT_DAMPING;
    public static final double FLIGHT_ACCELERATION = 0.045D;
    public static final double MAX_HORIZONTAL_SPEED = 0.25D;
    public static final double SPRINT_HORIZONTAL_SPEED = 0.28D;
    public static final double MAX_DOWNWARD_SPEED = 0.18D;
    public static final double MAX_UPWARD_SPEED = 0.18D;

    private PlayerBatForm() {
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(ToggleBatFormPayload.ID, ToggleBatFormPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ToggleBatFormPayload.ID, (payload, context) -> toggle(context.player()));
        ServerTickEvents.END_LEVEL_TICK.register(PlayerBatForm::tickWorld);
        registerInteractionBlocks();
    }

    public static void toggle(ServerPlayer player) {
        if (!canUseBatForm(player)) {
            setBatForm(player, false);
            return;
        }

        setBatForm(player, !VampireData.isBatForm(player));
    }

    public static boolean canUseBatForm(Player player) {
        return player.isAlive()
                && VampireData.isVampire(player)
                && !player.isCreative()
                && !player.isSpectator();
    }

    public static void setBatForm(ServerPlayer player, boolean batForm) {
        boolean currentlyBat = VampireData.isBatForm(player);
        if (currentlyBat == batForm) {
            applyServerState(player);
            return;
        }

        if (batForm) {
            Abilities abilities = player.getAbilities();
            VampireData.setAllowedFlyingBeforeBatForm(player, abilities.mayfly);
            VampireData.setFlyingBeforeBatForm(player, abilities.flying);
            VampireData.setNoGravityBeforeBatForm(player, player.isNoGravity());
            VampireData.setBatFormManaged(player, true);
            VampireData.setBatForm(player, true);
        } else {
            VampireData.setBatForm(player, false);
        }

        clearUpwardVelocity(player);
        applyServerState(player);
        player.refreshDimensions();
    }

    private static void tickWorld(ServerLevel world) {
        for (ServerPlayer player : world.players()) {
            if (VampireData.isBatForm(player) && !canUseBatForm(player)) {
                setBatForm(player, false);
                continue;
            }

            applyServerState(player);
        }
    }

    private static void applyServerState(ServerPlayer player) {
        if (VampireData.isBatForm(player)) {
            if (player.isUsingItem()) {
                player.releaseUsingItem();
            }
            player.stopUsingItem();
            player.setNoGravity(true);
            player.fallDistance = 0.0D;
            updateAbilities(player, true, false);
            return;
        }

        if (!VampireData.isBatFormManaged(player)) {
            return;
        }

        if (player.isNoGravity() && !VampireData.hadNoGravityBeforeBatForm(player)) {
            player.setNoGravity(false);
        }

        boolean gameModeAllowsFlying = player.isCreative() || player.isSpectator();
        boolean allowFlying = gameModeAllowsFlying || VampireData.wasAllowedFlyingBeforeBatForm(player);
        boolean flying = allowFlying && (gameModeAllowsFlying ? player.getAbilities().flying : VampireData.wasFlyingBeforeBatForm(player));
        updateAbilities(player, allowFlying, flying);
        VampireData.setBatFormManaged(player, false);
    }

    private static void updateAbilities(ServerPlayer player, boolean allowFlying, boolean flying) {
        Abilities abilities = player.getAbilities();
        if (abilities.mayfly == allowFlying && abilities.flying == flying) {
            return;
        }

        abilities.mayfly = allowFlying;
        abilities.flying = flying;
        player.onUpdateAbilities();
    }

    private static void registerInteractionBlocks() {
        UseItemCallback.EVENT.register((player, world, hand) -> VampireData.isBatForm(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> VampireData.isBatForm(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> VampireData.isBatForm(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> VampireData.isBatForm(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> VampireData.isBatForm(player) ? InteractionResult.FAIL : InteractionResult.PASS);
    }

    private static void clearUpwardVelocity(ServerPlayer player) {
        Vec3 velocity = player.getDeltaMovement();
        if (velocity.y > 0.0D) {
            player.setDeltaMovement(velocity.x, 0.0D, velocity.z);
        }
        player.fallDistance = 0.0D;
    }
}
