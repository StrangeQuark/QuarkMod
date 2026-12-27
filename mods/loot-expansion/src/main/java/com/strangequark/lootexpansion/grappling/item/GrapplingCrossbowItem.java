package com.strangequark.lootexpansion.grappling.item;

import com.strangequark.lootexpansion.grappling.entity.GrapplingHookEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class GrapplingCrossbowItem extends Item {
    private static final double CROSSBOW_RANGE = 30.0D;
    private static final float CROSSBOW_SPEED = 3.15F;

    public GrapplingCrossbowItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        ItemStack crossbowStack = player.getItemInHand(hand);
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (!(world instanceof ServerLevel serverWorld) || player.getCooldowns().isOnCooldown(crossbowStack)) {
            return InteractionResult.FAIL;
        }

        GrapplingHookEntity activeHook = GrapplingHookEntity.getActiveHook(player);
        if (activeHook != null) {
            if (activeHook.isReelCrossbowHook() && activeHook.isHooked() && !activeHook.hasReelBeenTriggered()) {
                activeHook.startReeling();
                player.getCooldowns().addCooldown(crossbowStack, 5);
                return InteractionResult.CONSUME;
            }

            activeHook.release(true);
            player.getCooldowns().addCooldown(crossbowStack, 5);
            return InteractionResult.CONSUME;
        }

        ItemStack ammoStack = findAmmo(player);
        if (ammoStack.isEmpty()) {
            return InteractionResult.FAIL;
        }

        ItemStack projectileStack = ammoStack.copyWithCount(1);

        GrapplingHookEntity hook = new GrapplingHookEntity(world, player, projectileStack, crossbowStack.copyWithCount(1));
        hook.setSourceHookStack(ammoStack);
        hook.configure(GrapplingHookEntity.UseMode.REEL_CROSSBOW, CROSSBOW_RANGE, false, hand);
        hook.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, CROSSBOW_SPEED, 0.1F);

        if (serverWorld.addFreshEntity(hook)) {
            GrapplingHookEntity.setActiveHook(player, hook);
            crossbowStack.hurtAndBreak(1, player, hand.asEquipmentSlot());
            world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F);
            player.getCooldowns().addCooldown(crossbowStack, 5);
            return InteractionResult.CONSUME;
        }

        return InteractionResult.FAIL;
    }

    private static ItemStack findAmmo(Player player) {
        ItemStack offhandStack = player.getOffhandItem();
        if (ModItems.isGrapplingHook(offhandStack)) {
            return offhandStack;
        }

        ItemStack mainHandStack = player.getMainHandItem();
        if (ModItems.isGrapplingHook(mainHandStack)) {
            return mainHandStack;
        }

        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (ModItems.isGrapplingHook(stack)) {
                return stack;
            }
        }

        return ItemStack.EMPTY;
    }
}
