package com.strangequark.dreamdimension.loot;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.UniformContainerBase;
import net.minecraft.world.level.storage.loot.functions.SetComponentsFunction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import java.util.ArrayList;
import java.util.List;

public final class DreamLootTables {
    private static final Identifier ENCHANTING_FONT = Identifier.withDefaultNamespace("alt");
    private static final String BOOK_TITLE = "Alchemist notes";
    private static final String BOOK_AUTHOR = "Unknown";
    private static final Recipe DREAM_RECIPE = new Recipe(
            "???",
            List.of("Awkward", "Chorus fruit", "Ghast tear", "Phantom membrane")
    );
    private static final List<List<Recipe>> RECIPE_VARIANTS = List.of(
            List.of(
                    new Recipe("Swiftness", List.of("Awkward", "Sugar")),
                    new Recipe("Regeneration", List.of("Awkward", "Ghast tear")),
                    new Recipe("Night vision", List.of("Awkward", "Golden carrot"))
            ),
            List.of(
                    new Recipe("Fire resistance", List.of("Awkward", "Magma cream")),
                    new Recipe("Water breathing", List.of("Awkward", "Pufferfish")),
                    new Recipe("Strength", List.of("Awkward", "Blaze powder"))
            ),
            List.of(
                    new Recipe("Healing", List.of("Awkward", "Glistering melon")),
                    new Recipe("Leaping", List.of("Awkward", "Rabbit foot")),
                    new Recipe("Slow falling", List.of("Awkward", "Phantom membrane"))
            ),
            List.of(
                    new Recipe("Invisibility", List.of("Night vision", "Fermented spider eye")),
                    new Recipe("Slowness", List.of("Swiftness", "Fermented spider eye")),
                    new Recipe("Harming", List.of("Healing", "Fermented spider eye"))
            )
    );

    private DreamLootTables() {
    }

    public static void register() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (source.isBuiltin() && key.equals(BuiltInLootTables.STRONGHOLD_LIBRARY)) {
                tableBuilder.withPool(alchemistNotesPool());
            }
        });
    }

    private static LootPool.Builder alchemistNotesPool() {
        LootPool.Builder pool = LootPool.lootPool()
                .setRolls(ContextIntProviders.exactly(1));

        for (List<Recipe> recipes : RECIPE_VARIANTS) {
            pool.add(alchemistNotesEntry(recipes));
        }

        return pool;
    }

    private static UniformContainerBase.Builder<?> alchemistNotesEntry(List<Recipe> recipes) {
        return LootItem.lootTableItem(Items.WRITTEN_BOOK)
                .apply(SetComponentsFunction.setComponent(
                        DataComponents.CUSTOM_NAME,
                        enchantingText(BOOK_TITLE)
                ))
                .apply(SetComponentsFunction.setComponent(
                        DataComponents.WRITTEN_BOOK_CONTENT,
                        bookContent(recipes)
                ));
    }

    private static WrittenBookContent bookContent(List<Recipe> recipes) {
        List<Filterable<Component>> pages = new ArrayList<>();

        for (Recipe recipe : recipes) {
            pages.add(Filterable.passThrough(recipePage(recipe)));
        }

        pages.add(Filterable.passThrough(recipePage(DREAM_RECIPE)));

        return new WrittenBookContent(
                Filterable.passThrough(BOOK_TITLE),
                BOOK_AUTHOR,
                0,
                List.copyOf(pages),
                true
        );
    }

    private static Component recipePage(Recipe recipe) {
        MutableComponent page = Component.empty();
        if (recipe.name().equals(DREAM_RECIPE.name())) {
            page.append(Component.literal(recipe.name()));
        } else {
            page.append(enchantingText(recipe.name()));
        }

        page.append("\n\n");
        appendRecipeChain(page, recipe.steps());
        return page;
    }

    private static void appendRecipeChain(MutableComponent page, List<String> steps) {
        for (int i = 0; i < steps.size(); i++) {
            if (i > 0) {
                page.append(" -> ");
            }
            page.append(enchantingText(steps.get(i)));
        }
    }

    private static MutableComponent enchantingText(String text) {
        return Component.literal(text).withStyle(style -> style.withFont(new net.minecraft.network.chat.FontDescription.Resource(ENCHANTING_FONT)));
    }

    private record Recipe(String name, List<String> steps) {
    }
}
