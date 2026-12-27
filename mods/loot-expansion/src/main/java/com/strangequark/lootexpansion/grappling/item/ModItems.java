package com.strangequark.lootexpansion.grappling.item;

import com.strangequark.lootexpansion.LootExpansionMod;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import java.util.List;
import java.util.function.Function;

public final class ModItems {
    private static final int WOODEN_HOOK_DURABILITY = 30;
    private static final int GOLDEN_HOOK_DURABILITY = 16;
    private static final int STONE_HOOK_DURABILITY = 66;
    private static final int COPPER_HOOK_DURABILITY = 95;
    private static final int IRON_HOOK_DURABILITY = 125;
    private static final int DIAMOND_HOOK_DURABILITY = 781;
    private static final int NETHERITE_HOOK_DURABILITY = 1016;
    private static final int COPPER_HOOK_ENCHANTABILITY = 10;
    private static final int GRAPPLING_CROSSBOW_ENCHANTABILITY = 1;

    public static final GrapplingHookItem WOODEN_GRAPPLING_HOOK = registerHook("wooden_grappling_hook", WOODEN_HOOK_DURABILITY, ToolMaterial.WOOD.enchantmentValue());
    public static final GrapplingHookItem GOLDEN_GRAPPLING_HOOK = registerHook("golden_grappling_hook", GOLDEN_HOOK_DURABILITY, ToolMaterial.GOLD.enchantmentValue());
    public static final GrapplingHookItem STONE_GRAPPLING_HOOK = registerHook("stone_grappling_hook", STONE_HOOK_DURABILITY, ToolMaterial.STONE.enchantmentValue());
    public static final GrapplingHookItem COPPER_GRAPPLING_HOOK = registerHook("copper_grappling_hook", COPPER_HOOK_DURABILITY, COPPER_HOOK_ENCHANTABILITY);
    public static final GrapplingHookItem IRON_GRAPPLING_HOOK = registerHook("iron_grappling_hook", IRON_HOOK_DURABILITY, ToolMaterial.IRON.enchantmentValue());
    public static final GrapplingHookItem DIAMOND_GRAPPLING_HOOK = registerHook("diamond_grappling_hook", DIAMOND_HOOK_DURABILITY, ToolMaterial.DIAMOND.enchantmentValue());
    public static final GrapplingHookItem NETHERITE_GRAPPLING_HOOK = register(
            "netherite_grappling_hook",
            GrapplingHookItem::new,
            hookSettings(NETHERITE_HOOK_DURABILITY, ToolMaterial.NETHERITE.enchantmentValue()).fireResistant().rarity(Rarity.EPIC)
    );

    public static final Item GRAPPLING_HOOK_REEL = register(
            "grappling_hook_reel",
            Item::new,
            new Item.Properties().stacksTo(16)
    );

    public static final GrapplingCrossbowItem GRAPPLING_CROSSBOW = register(
            "grappling_crossbow",
            GrapplingCrossbowItem::new,
            new Item.Properties().stacksTo(1).durability(465).enchantable(GRAPPLING_CROSSBOW_ENCHANTABILITY)
    );

    public static final List<GrapplingHookItem> GRAPPLING_HOOKS = List.of(
            WOODEN_GRAPPLING_HOOK,
            GOLDEN_GRAPPLING_HOOK,
            STONE_GRAPPLING_HOOK,
            COPPER_GRAPPLING_HOOK,
            IRON_GRAPPLING_HOOK,
            DIAMOND_GRAPPLING_HOOK,
            NETHERITE_GRAPPLING_HOOK
    );

    private ModItems() {
    }

    public static void registerModItems() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            for (GrapplingHookItem hook : GRAPPLING_HOOKS) {
                entries.accept(hook);
            }
            entries.accept(GRAPPLING_HOOK_REEL);
            entries.accept(GRAPPLING_CROSSBOW);
        });
    }

    public static boolean isGrapplingHook(ItemStack stack) {
        return stack.getItem() instanceof GrapplingHookItem;
    }

    private static GrapplingHookItem registerHook(String name, int durability, int enchantability) {
        return register(name, GrapplingHookItem::new, hookSettings(durability, enchantability));
    }

    private static Item.Properties hookSettings(int durability, int enchantability) {
        return new Item.Properties().durability(durability).enchantable(enchantability);
    }

    private static <T extends Item> T register(String name, Function<Item.Properties, T> factory, Item.Properties settings) {
        Identifier id = LootExpansionMod.id(name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        T item = factory.apply(settings.setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }
}
