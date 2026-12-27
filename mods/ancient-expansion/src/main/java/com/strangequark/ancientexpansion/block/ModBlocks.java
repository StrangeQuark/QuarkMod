package com.strangequark.ancientexpansion.block;

import com.strangequark.ancientexpansion.AncientExpansionMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

public final class ModBlocks {
    public static final AncientFireBlock ANCIENT_FIRE = registerWithoutItem(
            "ancient_fire",
            AncientFireBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.FIRE)
                    .lightLevel(state -> 15)
                    .noLootTable()
                    .pushReaction(PushReaction.POPPED)
    );

    private ModBlocks() {
    }

    public static void registerModBlocks() {
    }

    private static <T extends Block> T registerWithoutItem(String name, java.util.function.Function<BlockBehaviour.Properties, T> factory, BlockBehaviour.Properties settings) {
        Identifier id = AncientExpansionMod.id(name);
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        return Registry.register(BuiltInRegistries.BLOCK, blockKey, factory.apply(settings.setId(blockKey)));
    }
}
