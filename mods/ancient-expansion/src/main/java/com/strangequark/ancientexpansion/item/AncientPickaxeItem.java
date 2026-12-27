package com.strangequark.ancientexpansion.item;

import com.strangequark.ancientexpansion.enchantment.AncientEnchantmentLogic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class AncientPickaxeItem extends Item {
    public AncientPickaxeItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world instanceof ServerLevel serverWorld && user instanceof ServerPlayer serverPlayer) {
            if (AncientEnchantmentLogic.emitEchoProspectorPulse(serverWorld, serverPlayer, stack)) {
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }
}
