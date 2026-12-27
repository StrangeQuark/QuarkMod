package com.strangequark.ancientexpansion.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;

public class AncientFireBlock extends FireBlock {
    private static final int MAX_AGE = 15;
    private static final int MIN_TICK_DELAY = 24;
    private static final int TICK_DELAY_RANDOM_BOUND = 10;
    private static final int DIRECT_SPREAD_MULTIPLIER = 1;
    private static final int INDIRECT_SPREAD_MULTIPLIER = 1;
    private static final int MAX_SPREAD_CHANCE = 70;
    private static final int BURNOUT_AGE = 5;

    public AncientFireBlock(Properties settings) {
        super(settings);
    }

    public BlockState getAncientFireState(BlockGetter world, BlockPos pos) {
        return getStateForPlacement(world, pos);
    }

    public static boolean canPlaceAt(Level world, BlockPos pos) {
        return world.getBlockState(pos).isAir()
                && ModBlocks.ANCIENT_FIRE.getAncientFireState(world, pos).canSurvive(world, pos);
    }

    @Override
    protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        world.scheduleTick(pos, this, getTickDelay(random));
        if (!world.canSpreadFireAround(pos)) {
            return;
        }
        if (!state.canSurvive(world, pos)) {
            world.removeBlock(pos, false);
            return;
        }
        if (world.isRaining() && isNearRain(world, pos) && random.nextFloat() < 0.35F) {
            world.removeBlock(pos, false);
            return;
        }

        int age = state.getValue(AGE);
        int nextAge = Math.min(MAX_AGE, age + random.nextInt(3));
        if (nextAge != age) {
            state = state.setValue(AGE, nextAge);
            world.setBlock(pos, state, Block.UPDATE_ALL);
        }

        boolean hasFlammableNeighbor = hasFlammableNeighbor(world, pos);
        boolean hasFlammableBase = canBurn(world.getBlockState(pos.below()));
        if (!hasFlammableNeighbor) {
            if (!hasSolidTop(world, pos.below()) || nextAge > BURNOUT_AGE || random.nextInt(4) == 0) {
                world.removeBlock(pos, false);
            }
            return;
        }
        if (!hasFlammableBase && nextAge >= MAX_AGE && random.nextInt(3) == 0) {
            world.removeBlock(pos, false);
            return;
        }

        for (Direction direction : Direction.values()) {
            trySpreadTo(world, pos.relative(direction), random, nextAge);
        }
        trySpreadAround(world, pos, random, nextAge);
    }

    @Override
    protected BlockState updateShape(
            BlockState state,
            LevelReader world,
            ScheduledTickAccess tickView,
            BlockPos pos,
            Direction direction,
            BlockPos neighborPos,
            BlockState neighborState,
            RandomSource random
    ) {
        if (!canSurvive(state, world, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return getAncientFireState(world, pos).setValue(AGE, state.getValue(AGE));
    }

    @Override
    protected void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onPlace(state, world, pos, oldState, notify);
        world.scheduleTick(pos, this, getTickDelay(world.getRandom()));
    }

    @Override
    protected boolean canBurn(BlockState state) {
        return getIgniteOdds(state) > 0;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        return hasSolidTop(world, pos.below()) || hasFlammableNeighbor(world, pos);
    }

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    private static int getTickDelay(RandomSource random) {
        return MIN_TICK_DELAY + random.nextInt(TICK_DELAY_RANDOM_BOUND);
    }

    private void trySpreadTo(ServerLevel world, BlockPos pos, RandomSource random, int age) {
        BlockState state = world.getBlockState(pos);
        int spreadChance = getBurnOdds(state);
        if (spreadChance <= 0 || !passesSpreadChance(random, spreadChance, DIRECT_SPREAD_MULTIPLIER)) {
            return;
        }
        if (world.isRaining() && isNearRain(world, pos)) {
            return;
        }

        Block block = state.getBlock();
        world.setBlock(pos, getAncientFireState(world, pos).setValue(AGE, nextSpreadAge(random, age)), Block.UPDATE_ALL);
        if (block instanceof TntBlock) {
            TntBlock.prime(world, pos);
        }
    }

    private void trySpreadAround(ServerLevel world, BlockPos origin, RandomSource random, int age) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int xOffset = -1; xOffset <= 1; xOffset++) {
            for (int yOffset = -1; yOffset <= 1; yOffset++) {
                for (int zOffset = -1; zOffset <= 1; zOffset++) {
                    if (xOffset == 0 && yOffset == 0 && zOffset == 0) {
                        continue;
                    }

                    pos.setWithOffset(origin, xOffset, yOffset, zOffset);
                    if (!world.isEmptyBlock(pos) || world.isRaining() && isNearRain(world, pos)) {
                        continue;
                    }

                    int burnChance = getNeighborBurnChance(world, pos);
                    if (burnChance > 0 && passesSpreadChance(random, burnChance, INDIRECT_SPREAD_MULTIPLIER)) {
                        world.setBlock(pos, getAncientFireState(world, pos).setValue(AGE, nextSpreadAge(random, age)), Block.UPDATE_ALL);
                    }
                }
            }
        }
    }

    private static int nextSpreadAge(RandomSource random, int age) {
        return Math.min(MAX_AGE, age + random.nextInt(5) / 4);
    }

    private static boolean passesSpreadChance(RandomSource random, int chance, int multiplier) {
        return random.nextInt(100) < Math.min(MAX_SPREAD_CHANCE, chance * multiplier);
    }

    private boolean hasFlammableNeighbor(BlockGetter world, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (canBurn(world.getBlockState(pos.relative(direction)))) {
                return true;
            }
        }
        return false;
    }

    private int getNeighborBurnChance(LevelReader world, BlockPos pos) {
        int chance = 0;
        for (Direction direction : Direction.values()) {
            chance = Math.max(chance, getIgniteOdds(world.getBlockState(pos.relative(direction))));
        }
        return chance;
    }

    private static boolean hasSolidTop(BlockGetter world, BlockPos pos) {
        return world.getBlockState(pos).isFaceSturdy(world, pos, Direction.UP);
    }

    private static int getIgniteOdds(BlockState state) {
        if (isWaterlogged(state)) {
            return 0;
        }
        if (isFastVegetation(state) || state.is(BlockTags.WOOL_CARPETS)) {
            return 60;
        }
        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.WOOL) || state.is(Blocks.BOOKSHELF) || state.is(BlockTags.BEEHIVES)) {
            return 30;
        }
        if (state.is(Blocks.TNT) || state.is(Blocks.VINE) || state.is(Blocks.GLOW_LICHEN) || state.is(BlockTags.CAVE_VINES)) {
            return 15;
        }
        if (isWoodenBlock(state) || isSlowFuel(state)) {
            return 5;
        }
        return 0;
    }

    private static int getBurnOdds(BlockState state) {
        if (isWaterlogged(state)) {
            return 0;
        }
        if (isFastVegetation(state) || state.is(Blocks.TNT) || state.is(Blocks.VINE) || state.is(Blocks.GLOW_LICHEN)) {
            return 100;
        }
        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.WOOL) || state.is(BlockTags.CAVE_VINES)) {
            return 60;
        }
        if (isWoodenBlock(state) || state.is(BlockTags.WOOL_CARPETS) || state.is(Blocks.BOOKSHELF)
                || state.is(Blocks.HAY_BLOCK) || state.is(Blocks.TARGET) || state.is(BlockTags.BEEHIVES)) {
            return 20;
        }
        if (isSlowFuel(state)) {
            return 5;
        }
        return 0;
    }

    private static boolean isWaterlogged(BlockState state) {
        return state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED);
    }

    private static boolean isWoodenBlock(BlockState state) {
        return state.is(BlockTags.PLANKS)
                || state.is(BlockTags.WOODEN_STAIRS)
                || state.is(BlockTags.WOODEN_SLABS)
                || state.is(BlockTags.WOODEN_FENCES)
                || state.is(BlockTags.FENCE_GATES)
                || state.is(BlockTags.WOODEN_DOORS)
                || state.is(BlockTags.WOODEN_TRAPDOORS)
                || state.is(BlockTags.WOODEN_BUTTONS)
                || state.is(BlockTags.WOODEN_PRESSURE_PLATES);
    }

    private static boolean isSlowFuel(BlockState state) {
        return state.is(BlockItemTags.LOGS_THAT_BURN.block())
                || state.is(BlockTags.BAMBOO_BLOCKS)
                || state.is(Blocks.MANGROVE_ROOTS)
                || state.is(Blocks.COAL_BLOCK);
    }

    private static boolean isFastVegetation(BlockState state) {
        return state.is(BlockTags.FLOWERS)
                || state.is(BlockTags.SAPLINGS)
                || state.is(Blocks.SHORT_GRASS)
                || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN)
                || state.is(Blocks.LARGE_FERN)
                || state.is(Blocks.DEAD_BUSH)
                || state.is(Blocks.BUSH)
                || state.is(Blocks.SHORT_DRY_GRASS)
                || state.is(Blocks.TALL_DRY_GRASS)
                || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.BAMBOO)
                || state.is(Blocks.SCAFFOLDING)
                || state.is(Blocks.CAVE_VINES)
                || state.is(Blocks.CAVE_VINES_PLANT)
                || state.is(Blocks.AZALEA)
                || state.is(Blocks.FLOWERING_AZALEA)
                || state.is(Blocks.PALE_MOSS_BLOCK)
                || state.is(Blocks.PALE_MOSS_CARPET)
                || state.is(Blocks.PALE_HANGING_MOSS)
                || state.is(Blocks.SPORE_BLOSSOM)
                || state.is(Blocks.BIG_DRIPLEAF)
                || state.is(Blocks.BIG_DRIPLEAF_STEM)
                || state.is(Blocks.SMALL_DRIPLEAF)
                || state.is(Blocks.HANGING_ROOTS)
                || state.is(Blocks.FIREFLY_BUSH);
    }
}
