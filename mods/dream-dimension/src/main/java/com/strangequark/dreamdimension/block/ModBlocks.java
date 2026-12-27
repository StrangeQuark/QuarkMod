package com.strangequark.dreamdimension.block;

import com.strangequark.dreamdimension.DreamDimensionMod;
import com.strangequark.dreamdimension.item.EtherealBlockItem;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ModBlocks {
    public static final TagKey<Block> ETHEREAL_PICKAXE_MINEABLE = blockTag("ethereal_pickaxe_mineable");
    public static final TagKey<Block> ETHEREAL_AXE_MINEABLE = blockTag("ethereal_axe_mineable");

    public static final Block SOMNARIUM = register("somnarium", dreamWorkstationSettings());
    public static final Block LUCID_CHARTING_TABLE = register("lucid_charting_table", dreamWorkstationSettings());
    public static final Block ECHO_LECTERN = register("echo_lectern", dreamWorkstationSettings());
    public static final Block STARGAZER_TABLE = register("stargazer_table", dreamWorkstationSettings());
    public static final Block MEMORY_LOOM = register("memory_loom", dreamWorkstationSettings());
    public static final Block WAKING_ANVIL = register("waking_anvil", dreamWorkstationSettings());
    public static final Block DRIFT_COMPOSTER = register("drift_composter", dreamWorkstationSettings());
    public static final Block ETHEREAL_ORE = register("ethereal_ore", etherealOreSettings());
    public static final Block ETHEREAL_LOG = register("ethereal_log", settings -> new RotatedPillarBlock(settings), etherealLogSettings());
    public static final Block ETHEREAL_LEAVES = register(
            "ethereal_leaves",
            settings -> new UntintedParticleLeavesBlock(0.01F, ParticleTypes.END_ROD, java.util.Optional.empty(), settings),
            etherealLeavesSettings()
    );

    private ModBlocks() {
    }

    public static void registerModBlocks() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries -> {
            entries.accept(SOMNARIUM);
            entries.accept(LUCID_CHARTING_TABLE);
            entries.accept(ECHO_LECTERN);
            entries.accept(STARGAZER_TABLE);
            entries.accept(MEMORY_LOOM);
            entries.accept(WAKING_ANVIL);
            entries.accept(DRIFT_COMPOSTER);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> {
            entries.accept(ETHEREAL_ORE);
            entries.accept(ETHEREAL_LOG);
            entries.accept(ETHEREAL_LEAVES);
        });
    }

    private static BlockBehaviour.Properties dreamWorkstationSettings() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK)
                .strength(1.5F, 6.0F)
                .lightLevel(state -> 3);
    }

    private static BlockBehaviour.Properties etherealOreSettings() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.DIAMOND_ORE)
                .strength(4.5F, 6.0F)
                .lightLevel(state -> 4)
                .noOcclusion()
                .requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties etherealLogSettings() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.WARPED_STEM)
                .strength(2.2F)
                .lightLevel(state -> 2)
                .noOcclusion();
    }

    private static BlockBehaviour.Properties etherealLeavesSettings() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_LEAVES)
                .lightLevel(state -> 2)
                .noOcclusion()
                .randomTicks();
    }

    private static Block register(String name, BlockBehaviour.Properties settings) {
        return register(name, Block::new, settings);
    }

    private static Block register(String name, java.util.function.Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties settings) {
        Identifier id = DreamDimensionMod.id(name);
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, factory.apply(settings.setId(blockKey)));

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Item.Properties itemSettings = new Item.Properties().setId(itemKey).useBlockDescriptionPrefix();
        Registry.register(
                BuiltInRegistries.ITEM,
                itemKey,
                name.startsWith("ethereal_") ? new EtherealBlockItem(block, itemSettings) : new BlockItem(block, itemSettings)
        );

        return block;
    }

    private static TagKey<Block> blockTag(String path) {
        return TagKey.create(Registries.BLOCK, DreamDimensionMod.id(path));
    }
}
