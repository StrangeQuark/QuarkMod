package com.strangequark.vampirism.vampire;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;

public final class BloodThirst {
    public static final int MAX_BLOOD = 20;

    private BloodThirst() {
    }

    public static boolean isFull(Player player) {
        return player.getFoodData().getFoodLevel() >= MAX_BLOOD;
    }

    public static int addBlood(Player player, int amount) {
        return addBlood(player, amount, 0.0F);
    }

    public static int addBlood(Player player, int amount, float saturationModifier) {
        if (amount <= 0) {
            return 0;
        }

        FoodData hungerManager = player.getFoodData();
        int currentBlood = hungerManager.getFoodLevel();
        int gained = Math.min(amount, MAX_BLOOD - currentBlood);
        if (gained <= 0) {
            return 0;
        }

        hungerManager.eat(amount, saturationModifier);
        return gained;
    }

    public static void initializeVampire(Player player) {
        FoodData hungerManager = player.getFoodData();
        if (hungerManager.getFoodLevel() < MAX_BLOOD) {
            hungerManager.setFoodLevel(MAX_BLOOD);
        }
    }

    public static void tickVampire(Player player) {
    }
}
