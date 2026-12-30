package com.strangequark.netherexpansion.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class SoulreedBlock extends SugarCaneBlock {
    public SoulreedBlock(Properties settings) {
        super(settings);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState ground = level.getBlockState(pos.below());
        return ground.is(this) || ground.is(Blocks.SOUL_SOIL) || ground.is(Blocks.SOUL_SAND);
    }
}
