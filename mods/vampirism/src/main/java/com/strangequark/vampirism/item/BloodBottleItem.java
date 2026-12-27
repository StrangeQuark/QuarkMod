package com.strangequark.vampirism.item;

import com.strangequark.vampirism.vampire.BloodThirst;
import com.strangequark.vampirism.vampire.VampireData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class BloodBottleItem extends Item {
    private final int thirst;
    private final float saturationModifier;

    public BloodBottleItem(Properties settings, int thirst, float saturationModifier) {
        super(settings);
        this.thirst = thirst;
        this.saturationModifier = saturationModifier;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        if (!VampireData.isVampire(user) || BloodThirst.isFull(user)) {
            return InteractionResult.FAIL;
        }

        return super.use(world, user, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level world, LivingEntity user) {
        if (!world.isClientSide() && user instanceof ServerPlayer player && VampireData.isVampire(player)) {
            BloodThirst.addBlood(player, this.thirst, this.saturationModifier);
        }

        return super.finishUsingItem(stack, world, user);
    }
}
