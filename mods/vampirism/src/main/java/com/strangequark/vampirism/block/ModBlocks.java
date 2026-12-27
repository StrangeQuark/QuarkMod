package com.strangequark.vampirism.block;

import com.strangequark.vampirism.VampirismMod;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

public final class ModBlocks {
    public static final Map<DyeColor, Block> COFFINS = registerCoffins();

    private ModBlocks() {
    }

    public static void registerModBlocks() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries -> COFFINS.values().forEach(entries::accept));
    }

    public static boolean isCoffin(BlockState state) {
        return state.getBlock() instanceof CoffinBlock;
    }

    private static BlockBehaviour.Properties coffinSettings() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.BED.pick(DyeColor.BLACK))
                .strength(1.2F)
                .noOcclusion();
    }

    private static Map<DyeColor, Block> registerCoffins() {
        EnumMap<DyeColor, Block> coffins = new EnumMap<>(DyeColor.class);
        for (DyeColor color : DyeColor.values()) {
            coffins.put(color, register(color.getSerializedName() + "_coffin", settings -> new CoffinBlock(color, settings), coffinSettings()));
        }

        return Collections.unmodifiableMap(coffins);
    }

    private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties settings) {
        Identifier id = VampirismMod.id(name);
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, factory.apply(settings.setId(blockKey)));

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Item.Properties itemSettings = new Item.Properties().setId(itemKey).useBlockDescriptionPrefix().stacksTo(1);
        Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, itemSettings));

        return block;
    }
}
