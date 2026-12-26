package com.strangequark.ancientexpansion.loot;

import com.strangequark.ancientexpansion.enchantment.ModEnchantments;
import com.strangequark.ancientexpansion.item.ModItems;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.EnchantRandomlyLootFunction;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.util.Identifier;

import java.util.List;

public final class AncientExpansionLootTables {
    private static final RegistryKey<LootTable> WARDEN_LOOT_TABLE = RegistryKey.of(
            RegistryKeys.LOOT_TABLE,
            Identifier.ofVanilla("entities/warden")
    );

    private AncientExpansionLootTables() {
    }

    public static void register() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (!source.isBuiltin()) {
                return;
            }

            if (key.equals(WARDEN_LOOT_TABLE)) {
                tableBuilder.pool(itemDrop(ModItems.ANCIENT_FLINT_AND_STEEL, 0.5F));
                tableBuilder.pool(itemDrop(ModItems.ANCIENT_PICKAXE, 0.1F));
                tableBuilder.pool(itemDrop(ModItems.ANCIENT_SWORD, 0.1F));
            } else if (key.equals(LootTables.ANCIENT_CITY_CHEST) || key.equals(LootTables.ANCIENT_CITY_ICE_BOX_CHEST)) {
                RegistryEntryList<Enchantment> ancientEnchantments = RegistryEntryList.of(registries::getEntryOrThrow, List.of(
                        ModEnchantments.RELIC_EFFICIENCY,
                        ModEnchantments.ECHO_PROSPECTOR,
                        ModEnchantments.WORLDBREAKER,
                        ModEnchantments.WARBOUND,
                        ModEnchantments.SOUL_SIPHON,
                        ModEnchantments.TROPHY_RITE
                ));

                tableBuilder.pool(LootPool.builder()
                        .rolls(ConstantLootNumberProvider.create(1))
                        .conditionally(RandomChanceLootCondition.builder(0.1F))
                        .with(ItemEntry.builder(Items.BOOK)
                                .apply(EnchantRandomlyLootFunction.create().options(ancientEnchantments))));
            }
        });
    }

    private static LootPool.Builder itemDrop(Item item, float chance) {
        return LootPool.builder()
                .rolls(ConstantLootNumberProvider.create(1))
                .conditionally(RandomChanceLootCondition.builder(chance))
                .with(ItemEntry.builder(item));
    }
}
