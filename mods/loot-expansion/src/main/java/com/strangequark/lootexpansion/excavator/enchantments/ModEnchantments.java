package com.strangequark.lootexpansion.excavator.enchantments;

import com.strangequark.lootexpansion.LootExpansionMod;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;

public class ModEnchantments {
    public static final ResourceKey<Enchantment> EXCAVATOR = ResourceKey.create(Registries.ENCHANTMENT, LootExpansionMod.id("excavator"));
    public static Holder<Enchantment> EXCAVATOR_ENTRY;

    public static void bootstrap(BootstrapContext<Enchantment> registerable) {
        HolderGetter<Item> items = registerable.lookup(Registries.ITEM);

        register(registerable, EXCAVATOR, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(TagKey.create(Registries.ITEM, LootExpansionMod.id("enchantable/excavator"))),
                5,
                1,
                Enchantment.dynamicCost(5, 7),
                Enchantment.dynamicCost(25, 9),
                2,
                EquipmentSlotGroup.MAINHAND))
        );

        EXCAVATOR_ENTRY = registerable.lookup(Registries.ENCHANTMENT).getOrThrow(EXCAVATOR);
    }

    public static void register(BootstrapContext<Enchantment> registry, ResourceKey<Enchantment> key, Enchantment.Builder builder) {
        registry.register(key, builder.build(key.identifier()));
    }
}
