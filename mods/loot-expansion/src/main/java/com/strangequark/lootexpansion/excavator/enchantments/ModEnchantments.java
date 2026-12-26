package com.strangequark.lootexpansion.excavator.enchantments;

import com.strangequark.lootexpansion.LootExpansionMod;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;

public class ModEnchantments {
    public static final RegistryKey<Enchantment> EXCAVATOR = RegistryKey.of(RegistryKeys.ENCHANTMENT, LootExpansionMod.id("excavator"));
    public static RegistryEntry<Enchantment> EXCAVATOR_ENTRY;

    public static void bootstrap(Registerable<Enchantment> registerable) {
        RegistryEntryLookup<Item> items = registerable.getRegistryLookup(RegistryKeys.ITEM);

        register(registerable, EXCAVATOR, Enchantment.builder(Enchantment.definition(
                items.getOrThrow(TagKey.of(RegistryKeys.ITEM, LootExpansionMod.id("enchantable/excavator"))),
                5,
                1,
                Enchantment.leveledCost(5, 7),
                Enchantment.leveledCost(25, 9),
                2,
                AttributeModifierSlot.MAINHAND))
        );

        EXCAVATOR_ENTRY = registerable.getRegistryLookup(RegistryKeys.ENCHANTMENT).getOrThrow(EXCAVATOR);
    }

    public static void register(Registerable<Enchantment> registry, RegistryKey<Enchantment> key, Enchantment.Builder builder) {
        registry.register(key, builder.build(key.getValue()));
    }
}
