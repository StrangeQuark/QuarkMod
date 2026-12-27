package com.strangequark.dreamdimension.world;

import com.strangequark.dreamdimension.state.DreamInventorySnapshot;
import com.strangequark.dreamdimension.state.DreamInventoryState;
import com.strangequark.dreamdimension.state.ModAttachments;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

public final class DreamInventorySwapper {
    private DreamInventorySwapper() {
    }

    public static void activateDreamInventory(ServerPlayer player) {
        DreamInventoryState state = ModAttachments.getDreamInventoryState(player);
        if (state.activeDreamInventory()) {
            return;
        }

        closeCurrentScreen(player);

        DreamInventorySnapshot normalInventory = DreamInventorySnapshot.capture(player);
        state.dreamInventory().restore(player);
        ModAttachments.setDreamInventoryState(player, state
                .withNormalInventory(normalInventory)
                .withActiveDreamInventory(true));
        syncInventory(player);
    }

    public static void deactivateDreamInventory(ServerPlayer player) {
        DreamInventoryState state = ModAttachments.getDreamInventoryState(player);
        if (!state.activeDreamInventory()) {
            return;
        }

        closeCurrentScreen(player);

        DreamInventorySnapshot dreamInventory = DreamInventorySnapshot.capture(player);
        state.normalInventory().restore(player);
        ModAttachments.setDreamInventoryState(player, state
                .withDreamInventory(dreamInventory)
                .withNormalInventory(DreamInventorySnapshot.empty())
                .withActiveDreamInventory(false));
        syncInventory(player);
    }

    public static void alignWithWorld(ServerPlayer player, boolean dreamWorld) {
        if (dreamWorld) {
            activateDreamInventory(player);
        } else {
            deactivateDreamInventory(player);
        }
    }

    private static void closeCurrentScreen(ServerPlayer player) {
        player.closeContainer();
    }

    private static void syncInventory(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            player.connection.send(inventory.createInventoryUpdatePacket(slot));
        }

        player.connection.send(new ClientboundSetHeldSlotPacket(inventory.getSelectedSlot()));
        syncScreen(player.inventoryMenu);
        if (player.containerMenu != player.inventoryMenu) {
            syncScreen(player.containerMenu);
        }
    }

    private static void syncScreen(AbstractContainerMenu screenHandler) {
        screenHandler.broadcastFullState();
        screenHandler.broadcastChanges();
    }
}
