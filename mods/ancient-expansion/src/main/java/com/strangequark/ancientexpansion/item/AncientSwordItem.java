package com.strangequark.ancientexpansion.item;

import com.strangequark.ancientexpansion.enchantment.AncientEnchantmentLogic;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public final class AncientSwordItem extends Item {
    public AncientSwordItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world instanceof ServerLevel serverWorld && user instanceof ServerPlayer serverPlayer) {
            if (AncientEnchantmentLogic.releaseWarboundPulse(serverWorld, serverPlayer, stack)) {
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel world, Entity entity, @Nullable EquipmentSlot slot) {
        AncientEnchantmentLogic.syncWarboundAttributes(stack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return AncientEnchantmentLogic.isWarboundBarVisible(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return AncientEnchantmentLogic.warboundItemBarStep(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return AncientEnchantmentLogic.warboundItemBarColor(stack);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay displayComponent,
            Consumer<Component> textConsumer,
            TooltipFlag type
    ) {
        AncientEnchantmentLogic.appendWarboundTooltip(stack, textConsumer);
    }
}
