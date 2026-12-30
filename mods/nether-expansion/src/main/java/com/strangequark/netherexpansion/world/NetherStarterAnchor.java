package com.strangequark.netherexpansion.world;

import com.mojang.serialization.Codec;
import com.strangequark.netherexpansion.NetherExpansionMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RespawnAnchorBlock;

public final class NetherStarterAnchor {
    private static final AttachmentType<Boolean> START_CHECKED = AttachmentRegistry.create(
            NetherExpansionMod.id("nether_start_checked"), builder -> builder.persistent(Codec.BOOL).copyOnDeath());

    private NetherStarterAnchor() {
    }

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> giveStarterAnchor(handler.player));
    }

    private static void giveStarterAnchor(ServerPlayer player) {
        AttachmentTarget attachments = player;
        if (attachments.hasAttached(START_CHECKED)) {
            return;
        }
        attachments.setAttached(START_CHECKED, true);
        if (player.level().dimension() != Level.NETHER
                || !player.level().getGameRules().get(NetherExpansionMod.START_IN_NETHER)
                || player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) != 0) {
            return;
        }

        ItemStack anchor = new ItemStack(Items.RESPAWN_ANCHOR);
        anchor.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(RespawnAnchorBlock.CHARGE, 1));
        if (!player.addItem(anchor)) {
            player.drop(anchor, false, Prediction.SERVER_ONLY);
        }
        player.sendSystemMessage(Component.translatable("message.quarkmod.nether_starter_anchor"));
    }
}
