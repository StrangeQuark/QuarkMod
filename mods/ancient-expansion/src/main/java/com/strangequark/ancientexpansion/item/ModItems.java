package com.strangequark.ancientexpansion.item;

import com.strangequark.ancientexpansion.AncientExpansionMod;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;

public final class ModItems {
    public static final TagKey<Item> ANCIENT_PICKAXE_ENCHANTABLE = itemTag("enchantable/ancient_pickaxe");
    public static final TagKey<Item> ANCIENT_SWORD_ENCHANTABLE = itemTag("enchantable/ancient_sword");

    private static final ToolMaterial ANCIENT_TOOL_MATERIAL = new ToolMaterial(
            net.minecraft.tags.BlockTags.INCORRECT_FOR_IRON_TOOL,
            250,
            ToolMaterial.IRON.speed(),
            ToolMaterial.IRON.attackDamageBonus(),
            8,
            ItemTags.IRON_TOOL_MATERIALS
    );

    public static final Item ANCIENT_FLINT_AND_STEEL = register("ancient_flint_and_steel", AncientFlintAndSteelItem::new,
            new Item.Properties().durability(64).rarity(Rarity.RARE));

    public static final Item ANCIENT_SWORD = register("ancient_sword", AncientSwordItem::new,
            new Item.Properties()
                    .sword(ANCIENT_TOOL_MATERIAL, 1.0F, -2.4F)
                    .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                    .fireResistant()
                    .rarity(Rarity.EPIC));

    public static final Item ANCIENT_PICKAXE = register("ancient_pickaxe", AncientPickaxeItem::new,
            new Item.Properties()
                    .pickaxe(ANCIENT_TOOL_MATERIAL, 1.0F, -2.8F)
                    .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                    .fireResistant()
                    .rarity(Rarity.EPIC));

    private ModItems() {
    }

    public static void registerModItems() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(ANCIENT_FLINT_AND_STEEL);
            entries.accept(ANCIENT_PICKAXE);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(entries -> {
            entries.accept(ANCIENT_SWORD);
        });
    }

    public static boolean isAncientPickaxe(ItemStack stack) {
        return stack != null && stack.is(ANCIENT_PICKAXE);
    }

    public static boolean isAncientSword(ItemStack stack) {
        return stack != null && stack.is(ANCIENT_SWORD);
    }

    private static Item register(String name, java.util.function.Function<Item.Properties, Item> factory, Item.Properties settings) {
        Identifier id = AncientExpansionMod.id(name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(settings.setId(key)));
    }

    private static TagKey<Item> itemTag(String path) {
        return TagKey.create(Registries.ITEM, AncientExpansionMod.id(path));
    }
}
