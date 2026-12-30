package com.strangequark.netherexpansion.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;

public final class AshwoodSaplingBlock extends SaplingBlock {
    public AshwoodSaplingBlock(TreeGrower tree, Properties settings) {
        super(tree, settings);
    }

    @Override
    protected boolean mayPlaceOn(BlockState ground, BlockGetter level, BlockPos pos) {
        return ground.is(NetherBiomeBlocks.ASHWOOD_SOIL) || super.mayPlaceOn(ground, level, pos);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Ashwood grows in the Nether's permanent darkness.
        if (random.nextInt(TICK_CHANCE_FOR_SAPLING_GROWTH) == 0) {
            advanceTree(level, pos, state, random);
        }
    }
}
