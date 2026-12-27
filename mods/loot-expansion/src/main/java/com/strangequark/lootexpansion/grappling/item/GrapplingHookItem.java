package com.strangequark.lootexpansion.grappling.item;

import com.strangequark.lootexpansion.grappling.entity.GrapplingHookEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class GrapplingHookItem extends Item {
    private static final double HAND_RANGE = 10.0D;
    private static final float HAND_SPEED = 1.7F;

    public GrapplingHookItem(Item.Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (GrapplingHookEntity.releaseActiveHook(player, true)) {
            player.getCooldowns().addCooldown(stack, 5);
            return InteractionResult.CONSUME;
        }

        if (!(world instanceof ServerLevel serverWorld) || player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }

        GrapplingHookEntity hook = new GrapplingHookEntity(world, player, stack.copyWithCount(1), stack.copyWithCount(1));
        hook.setSourceHookStack(stack);
        hook.configure(GrapplingHookEntity.UseMode.HAND, HAND_RANGE, false, hand);
        hook.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, HAND_SPEED, 0.15F);
        if (serverWorld.addFreshEntity(hook)) {
            GrapplingHookEntity.setActiveHook(player, hook);
            world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.7F, 1.2F);
            player.getCooldowns().addCooldown(stack, 5);
            return InteractionResult.CONSUME;
        }

        return InteractionResult.FAIL;
    }
}
