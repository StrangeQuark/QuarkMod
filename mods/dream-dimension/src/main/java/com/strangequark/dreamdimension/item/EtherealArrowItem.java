package com.strangequark.dreamdimension.item;

import com.strangequark.dreamdimension.ethereal.EtherealEvents;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class EtherealArrowItem extends ArrowItem {
    public EtherealArrowItem(Item.Properties settings) {
        super(settings);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public AbstractArrow createArrow(Level world, ItemStack stack, LivingEntity shooter, ItemStack weaponStack) {
        AbstractArrow projectile = super.createArrow(world, stack, shooter, weaponStack);
        EtherealEvents.markEtherealProjectile(projectile);
        return projectile;
    }

    @Override
    public Projectile asProjectile(Level world, Position pos, ItemStack stack, Direction direction) {
        Projectile projectile = super.asProjectile(world, pos, stack, direction);
        EtherealEvents.markEtherealProjectile(projectile);
        return projectile;
    }
}
