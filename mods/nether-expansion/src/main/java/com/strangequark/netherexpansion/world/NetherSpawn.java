package com.strangequark.netherexpansion.world;

import com.mojang.datafixers.util.Pair;
import com.strangequark.netherexpansion.NetherExpansionMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelData;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NetherSpawn {
    private static final Logger LOGGER = LoggerFactory.getLogger(NetherSpawn.class);
    private static final int FOREST_SEARCH_RADIUS = 256;
    private static final int LOCAL_SEARCH_RADIUS = 32;
    private static final int LAND_SEARCH_STEP = 32;
    private static final int LAND_SEARCH_RADIUS = 1024;
    private static final int RESPAWN_HEIGHT_RANGE = 8;

    private NetherSpawn() {
    }

    public static void setWorldSpawn(MinecraftServer server) {
        if (!server.getGameRules().get(NetherExpansionMod.START_IN_NETHER) || server.findRespawnDimension().dimension() == Level.NETHER) {
            return;
        }

        ServerLevel nether = server.getLevel(Level.NETHER);
        if (nether == null) {
            LOGGER.warn("Cannot set a Nether world spawn because the Nether is unavailable");
            return;
        }

        BlockPos origin = nether.getWorldBorder().clampToBounds(new BlockPos(0, nether.getSeaLevel() + 12, 0));
        Pair<BlockPos, Holder<Biome>> forest = nether.findClosestBiome3d(
                biome -> biome.is(Biomes.WARPED_FOREST) || biome.is(Biomes.CRIMSON_FOREST)
                        || biome.is(NetherBiomesRegistry.ASHWOOD_GROVES),
                origin, FOREST_SEARCH_RADIUS, 16, 16
        );
        BlockPos spawn = forest == null ? null : findNear(nether, forest.getFirst());
        if (spawn == null) {
            spawn = findNear(nether, origin);
        }
        if (spawn == null && !nether.dimensionType().hasCeiling()) {
            var overworldChunks = server.overworld().getChunkSource();
            var land = overworldChunks.getGenerator().getOrigin(overworldChunks.randomState());
            BlockPos landOrigin = nether.getWorldBorder().clampToBounds(land.getMiddleBlockPosition(origin.getY()));
            spawn = findDistantLand(nether, landOrigin);
        }
        if (spawn == null) {
            LOGGER.warn("Could not find a safe Nether world spawn near {}", origin);
            return;
        }

        server.setRespawnData(LevelData.RespawnData.of(Level.NETHER, spawn, 0.0F, 0.0F));
        LOGGER.info("Set Nether world spawn at {}", spawn);
    }

    private static @Nullable BlockPos findNear(ServerLevel level, BlockPos origin) {
        for (BlockPos column : BlockPos.spiralAround(origin, LOCAL_SEARCH_RADIUS, Direction.EAST, Direction.SOUTH)) {
            BlockPos spawn;
            if (level.dimensionType().hasCeiling()) {
                spawn = findInColumn(level, column.getX(), column.getZ(), origin.getY(), level.getHeight());
            } else {
                spawn = findSurface(level, column.getX(), column.getZ());
            }
            if (spawn != null) {
                return spawn;
            }
        }
        return null;
    }

    private static @Nullable BlockPos findDistantLand(ServerLevel level, BlockPos origin) {
        var chunks = level.getChunkSource();
        for (BlockPos offset : BlockPos.spiralAround(BlockPos.ZERO, LAND_SEARCH_RADIUS / LAND_SEARCH_STEP,
                Direction.EAST, Direction.SOUTH)) {
            int x = origin.getX() + offset.getX() * LAND_SEARCH_STEP;
            int z = origin.getZ() + offset.getZ() * LAND_SEARCH_STEP;
            if (level.getWorldBorder().isWithinBounds(x + 0.5, z + 0.5)
                    && chunks.getGenerator().getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, chunks.randomState())
                    > level.getSeaLevel()) {
                BlockPos spawn = findSurface(level, x, z);
                if (spawn != null) {
                    return spawn;
                }
            }
        }
        return null;
    }

    private static @Nullable BlockPos findSurface(ServerLevel level, int x, int z) {
        if (!level.getWorldBorder().isWithinBounds(x + 0.5, z + 0.5)) {
            return null;
        }
        var chunk = level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
        int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SectionPos.sectionRelative(x), SectionPos.sectionRelative(z)) + 1;
        BlockPos pos = new BlockPos(x, y, z);
        return y > level.getSeaLevel() && y < level.getMaxY() && isSafe(level, pos) ? pos : null;
    }

    public static @Nullable BlockPos findRespawnInColumn(ServerLevel level, int x, int z) {
        return findInColumn(level, x, z, level.getRespawnData().pos().getY(), RESPAWN_HEIGHT_RANGE);
    }

    private static @Nullable BlockPos findInColumn(ServerLevel level, int x, int z, int preferredHeight, int heightRange) {
        int minY = Math.max(level.getMinY() + 1, level.getSeaLevel() + 1);
        int maxY = Math.min(level.getMaxY() - 1, level.getMinY() + level.dimensionType().logicalHeight() - 3);
        if (minY > maxY || !level.getWorldBorder().isWithinBounds(x + 0.5, z + 0.5)) {
            return null;
        }

        int startY = Math.clamp(preferredHeight, minY, maxY);
        int maxDistance = Math.min(heightRange, Math.max(startY - minY, maxY - startY));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, startY, z);
        for (int distance = 0; distance <= maxDistance; distance++) {
            if (startY + distance <= maxY && isSafe(level, pos.set(x, startY + distance, z))) {
                return pos.immutable();
            }
            if (distance > 0 && startY - distance >= minY && isSafe(level, pos.set(x, startY - distance, z))) {
                return pos.immutable();
            }
        }
        return null;
    }

    private static boolean isSafe(ServerLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()) {
            return false;
        }

        BlockPos floorPos = pos.below();
        BlockState floor = level.getBlockState(floorPos);
        return floor.getFluidState().isEmpty()
                && !floor.is(Blocks.MAGMA_BLOCK)
                && !floor.is(Blocks.BEDROCK)
                && !floor.is(Blocks.NETHER_WART_BLOCK)
                && !floor.is(Blocks.WARPED_WART_BLOCK)
                && floor.isFaceSturdy(level, floorPos, Direction.UP);
    }
}
