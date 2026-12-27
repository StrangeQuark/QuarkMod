package com.strangequark.lootexpansion.grappling;

import com.strangequark.lootexpansion.grappling.entity.ModEntities;
import com.strangequark.lootexpansion.grappling.item.ModItems;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

public final class Grappling {
    private Grappling() {
    }

    public static void register() {
        ModEntities.registerModEntities();
        ModItems.registerModItems();

        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (source.isBuiltin() && key.equals(BuiltInLootTables.PILLAGER_OUTPOST)) {
                LootPool.Builder pool = LootPool.lootPool()
                        .setRolls(ContextIntProviders.exactly(1))
                        .add(LootItem.lootTableItem(ModItems.GRAPPLING_HOOK_REEL));

                tableBuilder.withPool(pool);
            }
        });
    }
}
