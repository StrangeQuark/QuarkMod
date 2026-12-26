package com.strangequark.lootexpansion.grappling;

import com.strangequark.lootexpansion.grappling.entity.ModEntities;
import com.strangequark.lootexpansion.grappling.item.ModItems;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;

public final class Grappling {
    private Grappling() {
    }

    public static void register() {
        ModEntities.registerModEntities();
        ModItems.registerModItems();

        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (source.isBuiltin() && key.equals(LootTables.PILLAGER_OUTPOST_CHEST)) {
                LootPool.Builder pool = LootPool.builder()
                        .rolls(ConstantLootNumberProvider.create(1))
                        .with(ItemEntry.builder(ModItems.GRAPPLING_HOOK_REEL));

                tableBuilder.pool(pool);
            }
        });
    }
}
