package com.strangequark.dreamdimension.item;

import com.strangequark.dreamdimension.DreamDimensionMod;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;
import java.util.Map;

public final class ModItems {
    public static final TagKey<Block> INCORRECT_FOR_ETHEREAL_TOOL = blockTag("incorrect_for_ethereal_tool");
    public static final TagKey<Item> ETHEREAL_TOOL_MATERIALS = itemTag("ethereal_tool_materials");
    public static final TagKey<Item> ETHEREAL_WEAPONS_AND_TOOLS = itemTag("ethereal_weapons_and_tools");
    public static final TagKey<Item> ETHEREAL_ARMOR = itemTag("ethereal_armor");

    public static final ToolMaterial ETHEREAL_TOOL_MATERIAL = new ToolMaterial(
            INCORRECT_FOR_ETHEREAL_TOOL,
            1561,
            8.0F,
            3.0F,
            10,
            ETHEREAL_TOOL_MATERIALS
    );

    public static final int ETHEREAL_HELMET_ARMOR = 3;
    public static final int ETHEREAL_CHESTPLATE_ARMOR = 8;
    public static final int ETHEREAL_LEGGINGS_ARMOR = 6;
    public static final int ETHEREAL_BOOTS_ARMOR = 3;
    public static final float ETHEREAL_ARMOR_TOUGHNESS = 2.0F;

    private static final ResourceKey<EquipmentAsset> ETHEREAL_EQUIPMENT_ASSET = ResourceKey.create(
            EquipmentAssets.ROOT_ID,
            DreamDimensionMod.id("ethereal")
    );
    private static final ArmorMaterial ETHEREAL_ARMOR_MATERIAL = new ArmorMaterial(
            33,
            Map.of(
                    ArmorType.HELMET, ETHEREAL_HELMET_ARMOR,
                    ArmorType.CHESTPLATE, ETHEREAL_CHESTPLATE_ARMOR,
                    ArmorType.LEGGINGS, ETHEREAL_LEGGINGS_ARMOR,
                    ArmorType.BOOTS, ETHEREAL_BOOTS_ARMOR,
                    ArmorType.BODY, 11
            ),
            10,
            SoundEvents.ARMOR_EQUIP_DIAMOND,
            ETHEREAL_ARMOR_TOUGHNESS,
            0.0F,
            ETHEREAL_TOOL_MATERIALS,
            ETHEREAL_EQUIPMENT_ASSET
    );

    public static final Item ETHEREAL_SHARD = register("ethereal_shard", EtherealItem::new, new Item.Properties());
    public static final Item ETHEREAL_SWORD = register("ethereal_sword", EtherealItem::new, new Item.Properties().sword(ETHEREAL_TOOL_MATERIAL, 3.0F, -2.4F));
    public static final Item ETHEREAL_BOW = register("ethereal_bow", EtherealBowItem::new, new Item.Properties().durability(384).enchantable(1).repairable(ETHEREAL_TOOL_MATERIALS));
    public static final Item ETHEREAL_ARROW = register("ethereal_arrow", EtherealArrowItem::new, new Item.Properties());
    public static final Item ETHEREAL_SHOVEL = register("ethereal_shovel", EtherealItem::new, new Item.Properties().shovel(ETHEREAL_TOOL_MATERIAL, 1.5F, -3.0F));
    public static final Item ETHEREAL_PICKAXE = register("ethereal_pickaxe", EtherealItem::new, new Item.Properties().pickaxe(ETHEREAL_TOOL_MATERIAL, 1.0F, -2.8F));
    public static final Item ETHEREAL_AXE = register("ethereal_axe", settings -> new EtherealAxeItem(ETHEREAL_TOOL_MATERIAL, 5.0F, -3.0F, settings));
    public static final Item ETHEREAL_HOE = register("ethereal_hoe", EtherealItem::new, new Item.Properties().hoe(ETHEREAL_TOOL_MATERIAL, -3.0F, 0.0F));
    public static final Item ETHEREAL_HELMET = register("ethereal_helmet", EtherealItem::new, new Item.Properties().humanoidArmor(ETHEREAL_ARMOR_MATERIAL, ArmorType.HELMET));
    public static final Item ETHEREAL_CHESTPLATE = register("ethereal_chestplate", EtherealItem::new, new Item.Properties().humanoidArmor(ETHEREAL_ARMOR_MATERIAL, ArmorType.CHESTPLATE));
    public static final Item ETHEREAL_LEGGINGS = register("ethereal_leggings", EtherealItem::new, new Item.Properties().humanoidArmor(ETHEREAL_ARMOR_MATERIAL, ArmorType.LEGGINGS));
    public static final Item ETHEREAL_BOOTS = register("ethereal_boots", EtherealItem::new, new Item.Properties().humanoidArmor(ETHEREAL_ARMOR_MATERIAL, ArmorType.BOOTS));

    private ModItems() {
    }

    public static void registerModItems() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(entries -> entries.accept(ETHEREAL_SHARD));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(entries -> {
            entries.accept(ETHEREAL_SWORD);
            entries.accept(ETHEREAL_BOW);
            entries.accept(ETHEREAL_ARROW);
            entries.accept(ETHEREAL_AXE);
            entries.accept(ETHEREAL_HELMET);
            entries.accept(ETHEREAL_CHESTPLATE);
            entries.accept(ETHEREAL_LEGGINGS);
            entries.accept(ETHEREAL_BOOTS);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(ETHEREAL_SHOVEL);
            entries.accept(ETHEREAL_PICKAXE);
            entries.accept(ETHEREAL_AXE);
            entries.accept(ETHEREAL_HOE);
        });
    }

    public static boolean isEtherealWeaponOrTool(ItemStack stack) {
        return stack != null && stack.is(ETHEREAL_WEAPONS_AND_TOOLS);
    }

    public static boolean isEtherealPickaxe(ItemStack stack) {
        return stack != null && stack.is(ETHEREAL_PICKAXE);
    }

    public static boolean isEtherealAxe(ItemStack stack) {
        return stack != null && stack.is(ETHEREAL_AXE);
    }

    public static boolean isEtherealArmor(ItemStack stack) {
        return stack != null && stack.is(ETHEREAL_ARMOR);
    }

    public static int getEtherealArmorValue(EquipmentSlot slot, ItemStack stack) {
        if (!isEtherealArmor(stack)) {
            return 0;
        }

        return switch (slot) {
            case HEAD -> ETHEREAL_HELMET_ARMOR;
            case CHEST -> ETHEREAL_CHESTPLATE_ARMOR;
            case LEGS -> ETHEREAL_LEGGINGS_ARMOR;
            case FEET -> ETHEREAL_BOOTS_ARMOR;
            default -> 0;
        };
    }

    public static float getEtherealArmorToughness(EquipmentSlot slot, ItemStack stack) {
        return getEtherealArmorValue(slot, stack) > 0 ? ETHEREAL_ARMOR_TOUGHNESS : 0.0F;
    }

    private static Item register(String name, Item.Properties settings) {
        return register(name, Item::new, settings);
    }

    private static Item register(String name, java.util.function.Function<Item.Properties, Item> factory) {
        return register(name, factory, new Item.Properties());
    }

    private static Item register(String name, java.util.function.Function<Item.Properties, Item> factory, Item.Properties settings) {
        Identifier id = DreamDimensionMod.id(name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(settings.setId(key)));
    }

    private static TagKey<Item> itemTag(String path) {
        return TagKey.create(Registries.ITEM, DreamDimensionMod.id(path));
    }

    private static TagKey<Block> blockTag(String path) {
        return TagKey.create(Registries.BLOCK, DreamDimensionMod.id(path));
    }
}
