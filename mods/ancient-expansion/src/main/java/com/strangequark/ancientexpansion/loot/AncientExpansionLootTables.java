package com.strangequark.ancientexpansion.loot;

import com.strangequark.ancientexpansion.enchantment.ModEnchantments;
import com.strangequark.ancientexpansion.item.ModItems;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import java.util.List;

public final class AncientExpansionLootTables {
    private static final ResourceKey<LootTable> WARDEN_LOOT_TABLE = ResourceKey.create(
            Registries.LOOT_TABLE,
            Identifier.withDefaultNamespace("entities/warden")
    );

    private AncientExpansionLootTables() {
    }

    public static void register() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (!source.isBuiltin()) {
                return;
            }

            if (key.equals(WARDEN_LOOT_TABLE)) {
                tableBuilder.withPool(itemDrop(ModItems.ANCIENT_FLINT_AND_STEEL, 0.5F));
                tableBuilder.withPool(itemDrop(ModItems.ANCIENT_PICKAXE, 0.1F));
                tableBuilder.withPool(itemDrop(ModItems.ANCIENT_SWORD, 0.1F));
            } else if (key.equals(BuiltInLootTables.ANCIENT_CITY) || key.equals(BuiltInLootTables.ANCIENT_CITY_ICE_BOX)) {
                HolderSet<Enchantment> ancientEnchantments = HolderSet.direct(registries::getOrThrow, List.of(
                        ModEnchantments.RELIC_EFFICIENCY,
                        ModEnchantments.ECHO_PROSPECTOR,
                        ModEnchantments.WORLDBREAKER,
                        ModEnchantments.WARBOUND,
                        ModEnchantments.SOUL_SIPHON,
                        ModEnchantments.TROPHY_RITE
                ));

                tableBuilder.withPool(LootPool.lootPool()
                        .setRolls(ContextIntProviders.exactly(1))
                        .when(LootItemRandomChanceCondition.randomChance(0.1F))
                        .add(LootItem.lootTableItem(Items.BOOK)
                                .apply(EnchantRandomlyFunction.randomEnchantment().withOneOf(ancientEnchantments))));
            }
        });
    }

    private static LootPool.Builder itemDrop(Item item, float chance) {
        return LootPool.lootPool()
                .setRolls(ContextIntProviders.exactly(1))
                .when(LootItemRandomChanceCondition.randomChance(chance))
                .add(LootItem.lootTableItem(item));
    }
}
