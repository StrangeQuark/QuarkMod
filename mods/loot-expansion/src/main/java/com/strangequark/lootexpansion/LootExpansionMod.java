package com.strangequark.lootexpansion;

import com.strangequark.lootexpansion.excavator.Excavator;
import com.strangequark.lootexpansion.grappling.Grappling;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public final class LootExpansionMod implements ModInitializer {
    public static final String MOD_ID = "quarkmod_loot_expansion";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("quarkmod", path);
    }

    @Override
    public void onInitialize() {
        Excavator.register();
        Grappling.register();
        registerSpawnEggLoot();
        LOGGER.info("QuarkMod Loot Expansion init success");
    }

    private static void registerSpawnEggLoot() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (source.isBuiltin() && key.identifier().getPath().startsWith("chests/")) {
                List<Item> spawnEggs = BuiltInRegistries.ITEM.stream()
                        .filter(item -> item.toString().endsWith("_spawn_egg"))
                        .toList();

                LootPool.Builder pool = LootPool.lootPool()
                        .setRolls(ContextIntProviders.exactly(1))
                        .when(LootItemRandomChanceCondition.randomChance(0.1f));

                for (Item egg : spawnEggs) {
                    pool.add(LootItem.lootTableItem(egg).setWeight(1));
                }

                tableBuilder.withPool(pool);
            }
        });
    }
}
