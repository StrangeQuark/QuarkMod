package com.strangequark.vampirism.item;

import com.strangequark.vampirism.entity.VampireEntity;
import com.strangequark.vampirism.vampire.BloodFeeding;
import com.strangequark.vampirism.vampire.BloodDrainReactions;
import com.strangequark.vampirism.vampire.BloodType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

public class BloodSiphonItem extends Item {
    private static final String SIPHON_KEY = "quarkmod:blood_siphon";
    private static final String SIPHON_VERSION_KEY = "quarkmod:siphon_version";
    private static final int VAMPIRIC_BLOOD_SIPHON_DAMAGE = 8;

    public BloodSiphonItem(Properties settings) {
        super(settings);
    }

    @Override
    public ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        markSiphon(stack);
        return stack;
    }

    public static CustomData createSiphonData() {
        CompoundTag nbt = new CompoundTag();
        nbt.putBoolean(SIPHON_KEY, true);
        nbt.putInt(SIPHON_VERSION_KEY, 1);
        return CustomData.of(nbt);
    }

    public static void markSiphon(ItemStack stack) {
        stack.set(DataComponents.CUSTOM_DATA, createSiphonData());
    }

    public static boolean isSiphon(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        return stack.is(ModItems.BLOOD_SIPHON)
                && customData != null
                && customData.copyTag().getBooleanOr(SIPHON_KEY, false);
    }

    public static InteractionResult trySiphon(ServerPlayer player, LivingEntity target) {
        if (!BloodFeeding.canSiphon(player, target)) {
            return InteractionResult.PASS;
        }

        boolean isVampire = target instanceof VampireEntity;
        BloodType bloodType = BloodType.fromEntity(target);
        if (!isVampire && bloodType == null) {
            return InteractionResult.FAIL;
        }

        int siphonDamage = isVampire ? VAMPIRIC_BLOOD_SIPHON_DAMAGE : bloodType.bottleThirst();
        if (target.getHealth() < siphonDamage) {
            return InteractionResult.FAIL;
        }

        InteractionHand bottleHand = findBottleHand(player);
        int bottleSlot = bottleHand == null ? findBottleSlot(player) : -1;
        if (bottleHand == null && bottleSlot < 0) {
            return InteractionResult.FAIL;
        }

        ServerLevel world = player.level();
        target.setInvulnerableTime(0);
        target.hurtTime = 0;
        if (!target.hurtServer(world, world.damageSources().generic(), siphonDamage)) {
            return InteractionResult.FAIL;
        }
        BloodDrainReactions.reactToDrain(player, target);
        BloodFeeding.startSiphonPose(player);

        ItemStack bloodBottle = new ItemStack(isVampire ? ModItems.VAMPIRIC_BLOOD : ModItems.bloodBottleFor(bloodType));
        if (bottleHand != null) {
            replaceBottleInHand(player, bottleHand, bloodBottle);
        } else {
            ItemStack bottleStack = player.getInventory().getItem(bottleSlot);
            bottleStack.shrink(1);
            if (bottleStack.isEmpty()) {
                player.getInventory().setItem(bottleSlot, ItemStack.EMPTY);
            }
            player.handleExtraItemsCreatedOnUse(bloodBottle);
        }

        world.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.BOTTLE_FILL,
                SoundSource.PLAYERS,
                1.0F,
                0.6F
        );
        return InteractionResult.SUCCESS_SERVER;
    }

    private static InteractionHand findBottleHand(ServerPlayer player) {
        if (player.getOffhandItem().is(Items.GLASS_BOTTLE)) {
            return InteractionHand.OFF_HAND;
        }

        ItemStack mainHandStack = player.getMainHandItem();
        if (mainHandStack.is(Items.GLASS_BOTTLE)) {
            return InteractionHand.MAIN_HAND;
        }

        return null;
    }

    private static int findBottleSlot(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getNonEquipmentItems().size(); slot++) {
            if (player.getInventory().getItem(slot).is(Items.GLASS_BOTTLE)) {
                return slot;
            }
        }

        return -1;
    }

    private static void replaceBottleInHand(ServerPlayer player, InteractionHand hand, ItemStack bloodBottle) {
        ItemStack bottleStack = player.getItemInHand(hand);
        bottleStack.shrink(1);
        if (bottleStack.isEmpty()) {
            player.setItemInHand(hand, bloodBottle);
            return;
        }

        player.handleExtraItemsCreatedOnUse(bloodBottle);
    }
}
