package com.strangequark.lootexpansion.excavator.enchantments;

import com.mojang.serialization.MapCodec;
import com.strangequark.lootexpansion.LootExpansionMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;

public class ModEnchantmentEffects {
    public static final MapCodec<? extends EnchantmentEntityEffect> EXCAVATOR =
            registerEntityEffect("excavator", ExcavatorEnchantmentEffect.CODEC);

    private static MapCodec<? extends EnchantmentEntityEffect> registerEntityEffect(String name, MapCodec<? extends EnchantmentEntityEffect> codec) {
        return Registry.register(BuiltInRegistries.ENCHANTMENT_ENTITY_EFFECT_TYPE, LootExpansionMod.id(name), codec);
    }

    public static void registerEnchantmentEffects() {
        LootExpansionMod.LOGGER.info("Registering Excavator enchantment effect");
    }
}
