package com.strangequark.vampirism.vampire;

import com.strangequark.vampirism.entity.VampireEntity;
import com.strangequark.vampirism.entity.VampiricBatEntity;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;

public enum BloodType {
    ANIMAL(1, 4, 0.15F),
    HUMANOID(2, 8, 0.8F),
    ILLAGER(2, 8, 0.8F),
    WITCH(2, 8, 0.8F);

    private final int directDrinkAmount;
    private final int bottleThirst;
    private final float saturationModifier;

    BloodType(int directDrinkAmount, int bottleThirst, float saturationModifier) {
        this.directDrinkAmount = directDrinkAmount;
        this.bottleThirst = bottleThirst;
        this.saturationModifier = saturationModifier;
    }

    public int directDrinkAmount() {
        return this.directDrinkAmount;
    }

    public int bottleThirst() {
        return this.bottleThirst;
    }

    public float saturationModifier() {
        return this.saturationModifier;
    }

    public static BloodType fromEntity(LivingEntity entity) {
        if (entity instanceof VampireEntity || entity instanceof VampiricBatEntity) {
            return null;
        }

        if (entity instanceof Player player && VampireData.isVampire(player)) {
            return null;
        }

        if (entity.typeHolder().is(EntityTypeTags.UNDEAD)) {
            return null;
        }

        if (entity instanceof Witch) {
            return WITCH;
        }

        if (entity instanceof Pillager || entity instanceof Player || entity instanceof AbstractVillager) {
            return HUMANOID;
        }

        if (entity instanceof AbstractIllager) {
            return ILLAGER;
        }

        if (entity instanceof Animal || entity instanceof Spider || entity instanceof Slime) {
            return ANIMAL;
        }

        return null;
    }
}
