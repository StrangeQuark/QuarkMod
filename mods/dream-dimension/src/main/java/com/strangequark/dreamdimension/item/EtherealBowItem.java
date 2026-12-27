package com.strangequark.dreamdimension.item;

import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;

public class EtherealBowItem extends BowItem {
    public EtherealBowItem(Properties settings) {
        super(settings);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
