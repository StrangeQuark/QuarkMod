package com.strangequark.lootexpansion.excavator.enchantments;

import com.mojang.serialization.MapCodec;
import com.strangequark.lootexpansion.LootExpansionMod;
import net.minecraft.enchantment.effect.EnchantmentEntityEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public class ModEnchantmentEffects {
    public static final MapCodec<? extends EnchantmentEntityEffect> EXCAVATOR =
            registerEntityEffect("excavator", ExcavatorEnchantmentEffect.CODEC);

    private static MapCodec<? extends EnchantmentEntityEffect> registerEntityEffect(String name, MapCodec<? extends EnchantmentEntityEffect> codec) {
        return Registry.register(Registries.ENCHANTMENT_ENTITY_EFFECT_TYPE, LootExpansionMod.id(name), codec);
    }

    public static void registerEnchantmentEffects() {
        LootExpansionMod.LOGGER.info("Registering Excavator enchantment effect");
    }
}
