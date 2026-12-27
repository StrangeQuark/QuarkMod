package com.strangequark.dreamdimension.village;

import com.strangequark.dreamdimension.DreamDimensionMod;
import com.strangequark.dreamdimension.block.ModBlocks;
import com.strangequark.dreamdimension.world.DreamDimensionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class DreamVillageWorkstations {
    public static final ResourceKey<PoiType> SOMNARIUM_POI = poiKey("somnarium");
    public static final ResourceKey<PoiType> LUCID_CHARTING_TABLE_POI = poiKey("lucid_charting_table");
    public static final ResourceKey<PoiType> ECHO_LECTERN_POI = poiKey("echo_lectern");
    public static final ResourceKey<PoiType> STARGAZER_TABLE_POI = poiKey("stargazer_table");
    public static final ResourceKey<PoiType> MEMORY_LOOM_POI = poiKey("memory_loom");
    public static final ResourceKey<PoiType> WAKING_ANVIL_POI = poiKey("waking_anvil");
    public static final ResourceKey<PoiType> DRIFT_COMPOSTER_POI = poiKey("drift_composter");

    private static final int CHUNK_REPLACEMENTS_PER_TICK = 4;
    private static final Set<Long> PENDING_REPLACEMENT_CHUNKS = new HashSet<>();

    private DreamVillageWorkstations() {
    }

    public static void register() {
        registerPois();
        ServerChunkEvents.CHUNK_GENERATE.register(DreamVillageWorkstations::queueWorkstationReplacement);
        ServerChunkEvents.CHUNK_LOAD.register((world, chunk, generated) -> queueWorkstationReplacement(world, chunk));
        ServerTickEvents.END_LEVEL_TICK.register(DreamVillageWorkstations::replaceQueuedWorkstations);
    }

    public static Optional<ResourceKey<VillagerProfession>> professionFor(Block block) {
        if (block == ModBlocks.SOMNARIUM) {
            return Optional.of(DreamVillagers.SOMNOLOGIST);
        }
        if (block == ModBlocks.LUCID_CHARTING_TABLE) {
            return Optional.of(DreamVillagers.LUCID_CARTOGRAPHER);
        }
        if (block == ModBlocks.ECHO_LECTERN) {
            return Optional.of(DreamVillagers.ECHO_SEER);
        }
        if (block == ModBlocks.STARGAZER_TABLE) {
            return Optional.of(DreamVillagers.STARGAZER);
        }
        if (block == ModBlocks.MEMORY_LOOM) {
            return Optional.of(DreamVillagers.MEMORY_WEAVER);
        }
        if (block == ModBlocks.WAKING_ANVIL) {
            return Optional.of(DreamVillagers.MENDER_OF_WAKING);
        }
        if (block == ModBlocks.DRIFT_COMPOSTER) {
            return Optional.of(DreamVillagers.DRIFT_GARDENER);
        }
        return Optional.empty();
    }

    private static void registerPois() {
        PoiTypes.register(SOMNARIUM_POI, java.util.Set.copyOf(ModBlocks.SOMNARIUM.getStateDefinition().getPossibleStates()), 1, 1);
        PoiTypes.register(LUCID_CHARTING_TABLE_POI, java.util.Set.copyOf(ModBlocks.LUCID_CHARTING_TABLE.getStateDefinition().getPossibleStates()), 1, 1);
        PoiTypes.register(ECHO_LECTERN_POI, java.util.Set.copyOf(ModBlocks.ECHO_LECTERN.getStateDefinition().getPossibleStates()), 1, 1);
        PoiTypes.register(STARGAZER_TABLE_POI, java.util.Set.copyOf(ModBlocks.STARGAZER_TABLE.getStateDefinition().getPossibleStates()), 1, 1);
        PoiTypes.register(MEMORY_LOOM_POI, java.util.Set.copyOf(ModBlocks.MEMORY_LOOM.getStateDefinition().getPossibleStates()), 1, 1);
        PoiTypes.register(WAKING_ANVIL_POI, java.util.Set.copyOf(ModBlocks.WAKING_ANVIL.getStateDefinition().getPossibleStates()), 1, 1);
        PoiTypes.register(DRIFT_COMPOSTER_POI, java.util.Set.copyOf(ModBlocks.DRIFT_COMPOSTER.getStateDefinition().getPossibleStates()), 1, 1);
    }

    private static void queueWorkstationReplacement(ServerLevel world, LevelChunk chunk) {
        if (!isDreamWorld(world)) {
            return;
        }

        PENDING_REPLACEMENT_CHUNKS.add(chunk.getPos().pack());
    }

    private static void replaceQueuedWorkstations(ServerLevel world) {
        if (!isDreamWorld(world) || PENDING_REPLACEMENT_CHUNKS.isEmpty()) {
            return;
        }

        int processed = 0;
        Iterator<Long> chunks = PENDING_REPLACEMENT_CHUNKS.iterator();
        while (chunks.hasNext() && processed < CHUNK_REPLACEMENTS_PER_TICK) {
            long chunkPos = chunks.next();
            chunks.remove();

            LevelChunk chunk = world.getChunkSource().getChunkNow(ChunkPos.getX(chunkPos), ChunkPos.getZ(chunkPos));
            if (chunk != null) {
                replaceVanillaWorkstations(world, chunk);
                processed++;
            }
        }
    }

    private static void replaceVanillaWorkstations(ServerLevel world, LevelChunk chunk) {
        List<Replacement> replacements = new ArrayList<>();
        chunk.findBlocks(
                state -> replacementFor(state).isPresent(),
                (pos, state) -> replacementFor(state).ifPresent(replacement -> replacements.add(new Replacement(pos.immutable(), replacement)))
        );

        for (Replacement replacement : replacements) {
            world.setBlock(replacement.pos(), replacement.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static Optional<BlockState> replacementFor(BlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.BREWING_STAND || block == Blocks.CAULDRON) {
            return Optional.of(ModBlocks.SOMNARIUM.defaultBlockState());
        }
        if (block == Blocks.CARTOGRAPHY_TABLE) {
            return Optional.of(ModBlocks.LUCID_CHARTING_TABLE.defaultBlockState());
        }
        if (block == Blocks.LECTERN) {
            return Optional.of(ModBlocks.ECHO_LECTERN.defaultBlockState());
        }
        if (block == Blocks.FLETCHING_TABLE) {
            return Optional.of(ModBlocks.STARGAZER_TABLE.defaultBlockState());
        }
        if (block == Blocks.LOOM) {
            return Optional.of(ModBlocks.MEMORY_LOOM.defaultBlockState());
        }
        if (block == Blocks.GRINDSTONE
                || block == Blocks.SMITHING_TABLE
                || block == Blocks.BLAST_FURNACE
                || block == Blocks.STONECUTTER) {
            return Optional.of(ModBlocks.WAKING_ANVIL.defaultBlockState());
        }
        if (block == Blocks.COMPOSTER || block == Blocks.BARREL || block == Blocks.SMOKER) {
            return Optional.of(ModBlocks.DRIFT_COMPOSTER.defaultBlockState());
        }
        return Optional.empty();
    }

    private static boolean isDreamWorld(Level world) {
        return world.dimension().equals(DreamDimensionEvents.DREAM_WORLD);
    }

    private static ResourceKey<PoiType> poiKey(String path) {
        return ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, DreamDimensionMod.id(path));
    }

    private record Replacement(BlockPos pos, BlockState state) {
    }
}
