package com.strangequark.netherexpansion.block;

import com.strangequark.netherexpansion.NetherExpansionMod;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.List;
import java.util.function.Function;

public final class NetherBlocks {
    private static final ResourceKey<Block> CINDER_GRASS_KEY = ResourceKey.create(Registries.BLOCK, NetherExpansionMod.id("cinder_grass_block"));
    public static final Block CINDER_GRASS = Registry.register(BuiltInRegistries.BLOCK, CINDER_GRASS_KEY,
            new Block(BlockBehaviour.Properties.of()
                    .setId(CINDER_GRASS_KEY)
                    .mapColor(MapColor.TERRACOTTA_MAGENTA)
                    .strength(0.6F)
                    .sound(BlockSoundSets.GRASS)));

    private NetherBlocks() {
    }

    public static void register() {
        List<Item> blocks = List.of(
                registerItem(CINDER_GRASS),
                registerOre("coal", Blocks.COAL_ORE, settings -> new DropExperienceBlock(UniformInt.of(0, 2), settings)),
                registerOre("copper", Blocks.COPPER_ORE, Block::new),
                registerOre("iron", Blocks.IRON_ORE, Block::new),
                registerOre("gold", Blocks.GOLD_ORE, Block::new),
                registerOre("lapis", Blocks.LAPIS_ORE, settings -> new DropExperienceBlock(UniformInt.of(2, 5), settings)),
                registerOre("redstone", Blocks.REDSTONE_ORE, settings -> new RedStoneOreBlock(UniformInt.of(1, 5), settings)),
                registerOre("diamond", Blocks.DIAMOND_ORE, settings -> new DropExperienceBlock(UniformInt.of(3, 7), settings)),
                registerOre("emerald", Blocks.EMERALD_ORE, settings -> new DropExperienceBlock(UniformInt.of(3, 7), settings))
        );
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> blocks.forEach(entries::accept));
    }

    private static Item registerOre(String mineral, Block overworldOre, Function<BlockBehaviour.Properties, Block> factory) {
        Identifier id = NetherExpansionMod.id("netherrack_" + mineral + "_ore");
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
        BlockBehaviour.Properties settings = BlockBehaviour.Properties.ofFullCopy(overworldOre)
                .mapColor(MapColor.NETHER)
                .sound(BlockSoundSets.NETHERRACK)
                .setId(key);
        Block ore = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(settings));
        return registerItem(ore);
    }

    private static Item registerItem(Block block) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BuiltInRegistries.BLOCK.getKey(block));
        return Registry.register(BuiltInRegistries.ITEM, key, new BlockItem(block, new Item.Properties().setId(key).useBlockDescriptionPrefix()));
    }
}
