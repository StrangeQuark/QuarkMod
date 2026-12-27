package com.strangequark.vampirism.client;

import com.strangequark.vampirism.network.ToggleBatFormPayload;
import com.strangequark.vampirism.vampire.PlayerBatForm;
import com.strangequark.vampirism.vampire.VampireData;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PlayerBatFormClient {
    private static final int DOUBLE_JUMP_WINDOW_TICKS = 7;
    private static final int NO_RECENT_JUMP_PRESS = -1_000_000;
    private static final Map<UUID, Boolean> LAST_BAT_FORM_BY_PLAYER = new HashMap<>();
    private static int lastJumpPressTick = NO_RECENT_JUMP_PRESS;
    private static boolean wasJumpPressedLastTick;
    private static boolean suppressJumpLiftUntilReleased;

    private PlayerBatFormClient() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(PlayerBatFormClient::tick);
    }

    private static void tick(Minecraft client) {
        if (client.player == null || client.level == null) {
            lastJumpPressTick = NO_RECENT_JUMP_PRESS;
            wasJumpPressedLastTick = false;
            suppressJumpLiftUntilReleased = false;
            LAST_BAT_FORM_BY_PLAYER.clear();
            return;
        }

        updatePlayerDimensions(client);
        handleJumpToggle(client);
        applyLocalFlight(client.player);
    }

    private static void updatePlayerDimensions(Minecraft client) {
        for (AbstractClientPlayer player : client.level.players()) {
            boolean batForm = VampireData.isBatForm(player);
            Boolean lastBatForm = LAST_BAT_FORM_BY_PLAYER.put(player.getUUID(), batForm);
            if (lastBatForm == null || lastBatForm != batForm) {
                if (lastBatForm != null && player == client.player) {
                    clearUpwardVelocity(player);
                }
                player.refreshDimensions();
            }
        }
    }

    private static void handleJumpToggle(Minecraft client) {
        boolean jumpPressed = client.options.keyJump.isDown();
        boolean jumpPressedThisTick = jumpPressed && !wasJumpPressedLastTick;
        wasJumpPressedLastTick = jumpPressed;
        if (!jumpPressed) {
            suppressJumpLiftUntilReleased = false;
        }

        if (!canRequestToggle(client)) {
            lastJumpPressTick = NO_RECENT_JUMP_PRESS;
            return;
        }

        int tick = client.player.tickCount;
        if (lastJumpPressTick != NO_RECENT_JUMP_PRESS && tick - lastJumpPressTick > DOUBLE_JUMP_WINDOW_TICKS) {
            lastJumpPressTick = NO_RECENT_JUMP_PRESS;
        }

        if (!jumpPressedThisTick) {
            return;
        }

        if (lastJumpPressTick != NO_RECENT_JUMP_PRESS) {
            ClientPlayNetworking.send(new ToggleBatFormPayload());
            clearUpwardVelocity(client.player);
            suppressJumpLiftUntilReleased = true;
            lastJumpPressTick = NO_RECENT_JUMP_PRESS;
        } else {
            lastJumpPressTick = tick;
        }
    }

    private static boolean canRequestToggle(Minecraft client) {
        return client.gui.screen() == null
                && ClientPlayNetworking.canSend(ToggleBatFormPayload.ID)
                && VampireData.isVampire(client.player)
                && !client.player.isCreative()
                && !client.player.isSpectator();
    }

    private static void applyLocalFlight(LocalPlayer player) {
        if (!VampireData.isBatForm(player)) {
            return;
        }

        player.setNoGravity(true);
        player.fallDistance = 0.0D;
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = false;
        if (player.isUsingItem()) {
            player.stopUsingItem();
        }

        Input input = player.input.keyPresses;
        Vec3 direction = getFlightDirection(player, input);
        Vec3 velocity = player.getDeltaMovement().scale(PlayerBatForm.FLIGHT_DAMPING);
        if (direction.lengthSqr() > 1.0E-4D) {
            velocity = velocity.add(direction.normalize().scale(PlayerBatForm.FLIGHT_ACCELERATION));
        }

        double maxHorizontalSpeed = input.sprint()
                ? PlayerBatForm.SPRINT_HORIZONTAL_SPEED
                : PlayerBatForm.MAX_HORIZONTAL_SPEED;
        player.setDeltaMovement(clampFlightVelocity(velocity, maxHorizontalSpeed));
    }

    private static Vec3 getFlightDirection(LocalPlayer player, Input input) {
        Vec3 look = player.getLookAngle().normalize();
        Vec3 horizontalForward = getHorizontalForward(player);
        Vec3 right = new Vec3(-horizontalForward.z, 0.0D, horizontalForward.x);
        Vec3 direction = Vec3.ZERO;

        if (input.forward()) {
            direction = direction.add(look);
        }
        if (input.backward()) {
            direction = direction.subtract(look);
        }
        if (input.left()) {
            direction = direction.subtract(right);
        }
        if (input.right()) {
            direction = direction.add(right);
        }
        if (input.jump() && !suppressJumpLiftUntilReleased) {
            direction = direction.add(0.0D, 1.0D, 0.0D);
        }
        if (input.shift()) {
            direction = direction.add(0.0D, -1.0D, 0.0D);
        }

        return direction;
    }

    private static Vec3 getHorizontalForward(LocalPlayer player) {
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw)).normalize();
    }

    private static Vec3 clampFlightVelocity(Vec3 velocity, double maxHorizontalSpeed) {
        double horizontalSpeed = velocity.horizontalDistance();
        if (horizontalSpeed > maxHorizontalSpeed) {
            double scale = maxHorizontalSpeed / horizontalSpeed;
            velocity = new Vec3(velocity.x * scale, velocity.y, velocity.z * scale);
        }

        return new Vec3(
                velocity.x,
                Math.clamp(velocity.y, -PlayerBatForm.MAX_DOWNWARD_SPEED, PlayerBatForm.MAX_UPWARD_SPEED),
                velocity.z
        );
    }

    private static void clearUpwardVelocity(Player player) {
        Vec3 velocity = player.getDeltaMovement();
        if (velocity.y > 0.0D) {
            player.setDeltaMovement(velocity.x, 0.0D, velocity.z);
        }
        player.fallDistance = 0.0D;
    }
}
