package com.strangequark.lootexpansion.excavator;

import com.strangequark.lootexpansion.excavator.enchantments.ExcavatorEnchantmentEffect;
import com.strangequark.lootexpansion.excavator.enchantments.ModEnchantmentEffects;
import com.strangequark.lootexpansion.excavator.enchantments.ModEnchantments;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetEnchantmentsFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

public final class Excavator {
    private Excavator() {
    }

    public static void register() {
        registerLootTables();
        registerBlockBreakEvents();
        ModEnchantmentEffects.registerEnchantmentEffects();
    }

    private static void registerLootTables() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (source.isBuiltin() && key.equals(BuiltInLootTables.ANCIENT_CITY)) {
                Holder<Enchantment> excavatorEntry = registries.getOrThrow(ModEnchantments.EXCAVATOR);

                LootPool.Builder pool = LootPool.lootPool()
                        .setRolls(ContextIntProviders.exactly(1))
                        .when(LootItemRandomChanceCondition.randomChance(0.15f))
                        .add(LootItem.lootTableItem(Items.ENCHANTED_BOOK)
                                .apply(new SetEnchantmentsFunction.Builder()
                                        .withEnchantment(excavatorEntry, ContextIntProviders.exactly(1))));

                tableBuilder.withPool(pool);
            }
        });
    }

    private static void registerBlockBreakEvents() {
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (!(world instanceof ServerLevel serverWorld)) {
                return true;
            }

            ItemStack held = player.getMainHandItem();
            boolean hasExcavator = held.getEnchantments()
                    .keySet()
                    .stream()
                    .anyMatch(entry -> entry.unwrapKey().get().identifier().equals(ModEnchantments.EXCAVATOR.identifier()));

            if (hasExcavator) {
                ExcavatorEnchantmentEffect.mine3x3(serverWorld, pos, player);
            }
            return true;
        });
    }
}
