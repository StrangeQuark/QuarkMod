package com.strangequark.ancientexpansion.client;

import com.strangequark.ancientexpansion.network.EchoProspectorPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.VibrationParticleOption;
import net.minecraft.world.level.gameevent.BlockPositionSource;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.phys.Vec3;
import java.util.List;

public final class AncientExpansionClient implements ClientModInitializer {
    private static final int HIGHLIGHT_LIFETIME_TICKS = 20 * 12;
    private static final int VIBRATION_ARRIVAL_TICKS = 28;
    private static final double VIBRATION_FIRST_PERSON_FORWARD_OFFSET = 1.35D;

    private static List<BlockPos> pendingEchoPositions = List.of();
    private static List<BlockPos> echoPositions = List.of();
    private static int echoTicksRemaining;
    private static int echoOutwardTicksRemaining;
    private static int echoReturnTicksRemaining;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(
                EchoProspectorPayload.ID,
                (payload, context) -> context.client().execute(() -> showEchoHighlights(payload.positions()))
        );
        ClientTickEvents.END_CLIENT_TICK.register(client -> tickEchoHighlights(client.level == null));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clearEchoHighlights());
        LevelRenderEvents.BEFORE_GIZMOS.register(context -> renderEchoHighlights());
    }

    private static void showEchoHighlights(List<BlockPos> positions) {
        List<BlockPos> copiedPositions = List.copyOf(positions);
        if (copiedPositions.isEmpty()) {
            clearEchoHighlights();
            return;
        }

        pendingEchoPositions = copiedPositions;
        echoPositions = List.of();
        echoTicksRemaining = 0;
        echoReturnTicksRemaining = 0;
        echoOutwardTicksRemaining = VIBRATION_ARRIVAL_TICKS;
        spawnOutwardEchoVibrations(pendingEchoPositions);
    }

    private static void tickEchoHighlights(boolean noWorld) {
        if (noWorld) {
            clearEchoHighlights();
            return;
        }
        if (echoOutwardTicksRemaining > 0) {
            echoOutwardTicksRemaining--;
            if (echoOutwardTicksRemaining == 0) {
                echoReturnTicksRemaining = VIBRATION_ARRIVAL_TICKS;
                spawnReturnEchoVibrations(pendingEchoPositions);
            }
            return;
        }
        if (echoReturnTicksRemaining > 0) {
            echoReturnTicksRemaining--;
            if (echoReturnTicksRemaining == 0) {
                echoPositions = pendingEchoPositions;
                pendingEchoPositions = List.of();
                echoTicksRemaining = HIGHLIGHT_LIFETIME_TICKS;
            }
            return;
        }
        if (echoTicksRemaining > 0) {
            echoTicksRemaining--;
        } else if (!echoPositions.isEmpty()) {
            echoPositions = List.of();
        }
    }

    private static void clearEchoHighlights() {
        pendingEchoPositions = List.of();
        echoPositions = List.of();
        echoTicksRemaining = 0;
        echoOutwardTicksRemaining = 0;
        echoReturnTicksRemaining = 0;
    }

    private static void renderEchoHighlights() {
        if (echoTicksRemaining <= 0 || echoPositions.isEmpty()) {
            return;
        }

        float age = HIGHLIGHT_LIFETIME_TICKS - echoTicksRemaining;
        float fade = Math.min(1.0F, echoTicksRemaining / 40.0F);
        float pulse = 0.5F + 0.5F * (float) Math.sin(age * 0.1F);
        int alpha = Math.round((0.075F + 0.065F * pulse) * fade * 255.0F);
        GizmoStyle style = GizmoStyle.fill(alpha << 24 | 0x40FFF2);
        for (BlockPos pos : echoPositions) {
            Gizmos.cuboid(pos, style).setAlwaysOnTop();
        }
    }

    private static Vec3 echoVibrationOrigin() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return Vec3.ZERO;
        }
        return player.getEyePosition().add(player.getViewVector(1.0F).scale(VIBRATION_FIRST_PERSON_FORWARD_OFFSET));
    }

    private static LocalPlayer currentPlayer() {
        return Minecraft.getInstance().player;
    }

    private static void spawnOutwardEchoVibrations(List<BlockPos> positions) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || positions.isEmpty()) {
            return;
        }

        Vec3 origin = echoVibrationOrigin();
        for (BlockPos pos : positions) {
            client.level.addAlwaysVisibleParticle(
                    new VibrationParticleOption(new BlockPositionSource(pos), VIBRATION_ARRIVAL_TICKS),
                    origin.x,
                    origin.y,
                    origin.z,
                    0.0D,
                    0.0D,
                    0.0D
            );
        }
    }

    private static void spawnReturnEchoVibrations(List<BlockPos> positions) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = currentPlayer();
        if (client.level == null || player == null || positions.isEmpty()) {
            return;
        }

        EntityPositionSource playerTarget = new EntityPositionSource(player, player.getEyeHeight());
        for (BlockPos pos : positions) {
            Vec3 origin = Vec3.atCenterOf(pos);
            client.level.addAlwaysVisibleParticle(
                    new VibrationParticleOption(playerTarget, VIBRATION_ARRIVAL_TICKS),
                    origin.x,
                    origin.y,
                    origin.z,
                    0.0D,
                    0.0D,
                    0.0D
            );
        }
    }
}
