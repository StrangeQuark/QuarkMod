package com.strangequark.netherexpansion.block;

import com.strangequark.netherexpansion.NetherExpansionMod;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ColorRGBA;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SandBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;

import java.util.Optional;
import java.util.function.Function;

public final class NetherBiomeBlocks {
    private static final ResourceKey<Feature> ASHWOOD_TREE =
            ResourceKey.create(Registries.FEATURE, NetherExpansionMod.id("nether/ashwood_tree"));
    private static final TreeGrower ASHWOOD_GROWER =
            new TreeGrower(WeightedList.of(ASHWOOD_TREE), WeightedList.of(), WeightedList.of(), ASHWOOD_TREE);

    public static final Block ASHWOOD_SOIL = block("ashwood_soil",
            Properties.ofFullCopy(Blocks.SOUL_SOIL).mapColor(MapColor.TERRACOTTA_GRAY), Block::new);
    private static final Block ASHWOOD_LOG = block("ashwood_log",
            Properties.ofFullCopy(Blocks.SPRUCE_LOG).mapColor(MapColor.TERRACOTTA_BLACK), RotatedPillarBlock::new);
    private static final Block ASHWOOD_PLANKS = block("ashwood_planks",
            Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS).mapColor(MapColor.TERRACOTTA_GRAY), Block::new);
    private static final Block ASHWOOD_LEAVES = block("ashwood_leaves",
            Properties.ofFullCopy(Blocks.SPRUCE_LEAVES).mapColor(MapColor.TERRACOTTA_ORANGE),
            settings -> new LeavesBlock(Optional.empty(), settings));
    private static final Block ASHWOOD_SAPLING = block("ashwood_sapling", Properties.ofFullCopy(Blocks.SPRUCE_SAPLING),
            settings -> new AshwoodSaplingBlock(ASHWOOD_GROWER, settings));
    public static final Block SOULREED = block("soulreed", Properties.ofFullCopy(Blocks.SUGAR_CANE), SoulreedBlock::new);
    private static final Block CINDER_SAND = block("cinder_sand",
            Properties.ofFullCopy(Blocks.SAND).mapColor(MapColor.TERRACOTTA_GRAY),
            settings -> new SandBlock(new ColorRGBA(0xff55423e), settings));
    private static final Block SMOKY_GLASS = block("smoky_glass",
            Properties.ofFullCopy(Blocks.GLASS).mapColor(MapColor.TERRACOTTA_GRAY), settings -> new TransparentBlock(settings) {});

    private NetherBiomeBlocks() {
    }

    public static void register() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> {
            entries.accept(ASHWOOD_SOIL);
            entries.accept(ASHWOOD_LOG);
            entries.accept(ASHWOOD_LEAVES);
            entries.accept(ASHWOOD_SAPLING);
            entries.accept(SOULREED);
            entries.accept(CINDER_SAND);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(entries -> {
            entries.accept(ASHWOOD_PLANKS);
            entries.accept(SMOKY_GLASS);
        });
    }

    private static Block block(String name, Properties settings, Function<Properties, Block> factory) {
        Identifier id = NetherExpansionMod.id(name);
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
        Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(settings.setId(key)));
        NetherBlocks.registerItem(block);
        return block;
    }
}
