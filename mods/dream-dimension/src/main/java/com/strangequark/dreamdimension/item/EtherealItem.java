package com.strangequark.dreamdimension.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class EtherealItem extends Item {
    public EtherealItem(Properties settings) {
        super(settings);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
