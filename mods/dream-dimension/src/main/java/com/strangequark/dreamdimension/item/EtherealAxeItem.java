package com.strangequark.dreamdimension.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;

public class EtherealAxeItem extends Item {
    public EtherealAxeItem(ToolMaterial material, float attackDamage, float attackSpeed, Properties settings) {
        super(settings.axe(material, attackDamage, attackSpeed));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
