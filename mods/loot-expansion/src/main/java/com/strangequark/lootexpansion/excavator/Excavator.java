package com.strangequark.lootexpansion.excavator;

import com.strangequark.lootexpansion.excavator.enchantments.ExcavatorEnchantmentEffect;
import com.strangequark.lootexpansion.excavator.enchantments.ModEnchantmentEffects;
import com.strangequark.lootexpansion.excavator.enchantments.ModEnchantments;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.SetEnchantmentsLootFunction;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;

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
            if (source.isBuiltin() && key.equals(LootTables.ANCIENT_CITY_CHEST)) {
                RegistryEntry<Enchantment> excavatorEntry = registries.getEntryOrThrow(ModEnchantments.EXCAVATOR);

                LootPool.Builder pool = LootPool.builder()
                        .rolls(ConstantLootNumberProvider.create(1))
                        .conditionally(RandomChanceLootCondition.builder(0.15f))
                        .with(ItemEntry.builder(Items.ENCHANTED_BOOK)
                                .apply(new SetEnchantmentsLootFunction.Builder()
                                        .enchantment(excavatorEntry, ConstantLootNumberProvider.create(1))));

                tableBuilder.pool(pool);
            }
        });
    }

    private static void registerBlockBreakEvents() {
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (!(world instanceof ServerWorld serverWorld)) {
                return true;
            }

            ItemStack held = player.getMainHandStack();
            boolean hasExcavator = held.getEnchantments()
                    .getEnchantments()
                    .stream()
                    .anyMatch(entry -> entry.getKey().get().getValue().equals(ModEnchantments.EXCAVATOR.getValue()));

            if (hasExcavator) {
                ExcavatorEnchantmentEffect.mine3x3(serverWorld, pos, player);
            }
            return true;
        });
    }
}
