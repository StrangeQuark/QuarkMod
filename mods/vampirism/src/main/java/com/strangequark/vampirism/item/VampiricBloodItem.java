package com.strangequark.vampirism.item;

import com.strangequark.vampirism.vampire.VampireData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class VampiricBloodItem extends Item {
    public VampiricBloodItem(Properties settings) {
        super(settings);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level world, LivingEntity user) {
        ItemStack result = super.finishUsingItem(stack, world, user);
        if (!world.isClientSide() && user instanceof ServerPlayer player) {
            VampireData.setVampire(player, true);
        }

        return result;
    }
}
