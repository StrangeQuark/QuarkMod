package com.strangequark.netherexpansion.world.pyramid;

import com.mojang.serialization.MapCodec;
import com.strangequark.netherexpansion.NetherExpansionMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

import java.util.Optional;

public final class ObsidianPyramid extends Structure {
    private static final MapCodec<ObsidianPyramid> CODEC = simpleCodec(ObsidianPyramid::new);
    private static final StructureType<ObsidianPyramid> TYPE = () -> CODEC;
    static final StructurePieceType PIECE = (context, tag) -> new PyramidPiece(tag);

    private ObsidianPyramid(StructureSettings settings) {
        super(settings);
    }

    public static void register() {
        Registry.register(BuiltInRegistries.STRUCTURE_TYPE, NetherExpansionMod.id("obsidian_pyramid"), TYPE);
        Registry.register(BuiltInRegistries.STRUCTURE_PIECE, NetherExpansionMod.id("obsidian_pyramid"), PIECE);
        registerFormerTrap("pyramid_loose_floor");
        registerFormerTrap("pyramid_lava_trigger");
    }

    private static void registerFormerTrap(String name) {
        // Keep old tiles solid when chunks from earlier versions are loaded.
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, NetherExpansionMod.id(name));
        Registry.register(BuiltInRegistries.BLOCK, key,
                new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.OBSIDIAN).setId(key).noLootTable()));
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        int seaLevel = context.chunkGenerator().getSeaLevel();
        int highest = context.heightAccessor().getMaxY() - PyramidLayout.HEIGHT - 2;
        if (highest < seaLevel + 1) {
            return Optional.empty();
        }
        int surface = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                context.heightAccessor(), context.randomState());
        int base = Math.clamp(surface - 10, seaLevel + 1, highest);
        long seed = context.random().nextLong();
        BlockPos entrance = new BlockPos(x, base + PyramidLayout.HEIGHT - 1, z);
        return Optional.of(new GenerationStub(entrance, pieces ->
                pieces.addPiece(new PyramidPiece(x - PyramidLayout.CENTER, base, z - PyramidLayout.CENTER, seed))));
    }

    @Override
    public StructureType<?> type() {
        return TYPE;
    }
}
