package com.strangequark.dreamdimension.world.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasBinding;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

public final class DreamVillageStructure extends Structure {
    public static final MapCodec<DreamVillageStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(structure -> structure.startPool),
            Identifier.CODEC.optionalFieldOf("start_jigsaw_name").forGetter(structure -> structure.startJigsawName),
            Codec.intRange(0, JigsawStructure.MAX_TOTAL_STRUCTURE_RANGE).fieldOf("size").forGetter(structure -> structure.size),
            HeightProvider.CODEC.fieldOf("start_height").forGetter(structure -> structure.startHeight),
            Codec.BOOL.fieldOf("use_expansion_hack").forGetter(structure -> structure.useExpansionHack),
            Heightmap.Types.CODEC.optionalFieldOf("project_start_to_heightmap").forGetter(structure -> structure.projectStartToHeightmap),
            Codec.intRange(1, 128).fieldOf("max_distance_from_center").forGetter(structure -> structure.maxDistanceFromCenter),
            PoolAliasBinding.CODEC.listOf().optionalFieldOf("pool_aliases", List.of()).forGetter(structure -> structure.poolAliasBindings),
            DimensionPadding.CODEC.optionalFieldOf("dimension_padding", JigsawStructure.DEFAULT_DIMENSION_PADDING).forGetter(structure -> structure.dimensionPadding),
            LiquidSettings.CODEC.optionalFieldOf("liquid_settings", JigsawStructure.DEFAULT_LIQUID_SETTINGS).forGetter(structure -> structure.liquidSettings)
    ).apply(instance, DreamVillageStructure::new));

    private static final int MIN_SURFACE_ABOVE_BOTTOM = 16;
    private static final int NEAR_HEIGHT_TOLERANCE = 24;
    private static final int FAR_HEIGHT_TOLERANCE = 40;
    private static final int MIN_NEAR_LAND_SAMPLES = 7;
    private static final int MIN_FAR_LAND_SAMPLES = 15;
    private static final int[] NEAR_SAMPLE_OFFSETS = {-16, 0, 16};
    private static final int[] FAR_SAMPLE_OFFSETS = {-48, -24, 0, 24, 48};

    private final Holder<StructureTemplatePool> startPool;
    private final Optional<Identifier> startJigsawName;
    private final int size;
    private final HeightProvider startHeight;
    private final boolean useExpansionHack;
    private final Optional<Heightmap.Types> projectStartToHeightmap;
    private final int maxDistanceFromCenter;
    private final List<PoolAliasBinding> poolAliasBindings;
    private final DimensionPadding dimensionPadding;
    private final LiquidSettings liquidSettings;

    public DreamVillageStructure(
            StructureSettings config,
            Holder<StructureTemplatePool> startPool,
            Optional<Identifier> startJigsawName,
            int size,
            HeightProvider startHeight,
            boolean useExpansionHack,
            Optional<Heightmap.Types> projectStartToHeightmap,
            int maxDistanceFromCenter,
            List<PoolAliasBinding> poolAliasBindings,
            DimensionPadding dimensionPadding,
            LiquidSettings liquidSettings
    ) {
        super(config);
        this.startPool = startPool;
        this.startJigsawName = startJigsawName;
        this.size = size;
        this.startHeight = startHeight;
        this.useExpansionHack = useExpansionHack;
        this.projectStartToHeightmap = projectStartToHeightmap;
        this.maxDistanceFromCenter = maxDistanceFromCenter;
        this.poolAliasBindings = poolAliasBindings;
        this.dimensionPadding = dimensionPadding;
        this.liquidSettings = liquidSettings;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunkPos = context.chunkPos();
        int startY = startHeight.sample(context.random(), new VerticalAnchor.Context(context.heightAccessor().getMinY(), context.heightAccessor().getHeight(), context.chunkGenerator().getSeaLevel()));
        BlockPos startPos = new BlockPos(chunkPos.getMinBlockX(), startY, chunkPos.getMinBlockZ());

        if (!hasEnoughLandSupport(context, startPos.getX(), startPos.getZ())) {
            return Optional.empty();
        }

        return JigsawPlacement.addPieces(
                context,
                startPool,
                startJigsawName,
                size,
                startPos,
                useExpansionHack,
                projectStartToHeightmap,
                new JigsawStructure.MaxDistance(maxDistanceFromCenter),
                PoolAliasLookup.create(poolAliasBindings, startPos, context.seed()),
                dimensionPadding,
                liquidSettings
        );
    }

    @Override
    public StructureType<?> type() {
        return ModStructureTypes.DREAM_VILLAGE;
    }

    private static boolean hasEnoughLandSupport(GenerationContext context, int centerX, int centerZ) {
        int centerY = surfaceY(context, centerX, centerZ);
        if (!isValidSurface(context, centerY)) {
            return false;
        }

        int nearLand = countSupportedSamples(context, centerX, centerZ, centerY, NEAR_SAMPLE_OFFSETS, NEAR_HEIGHT_TOLERANCE);
        if (nearLand < MIN_NEAR_LAND_SAMPLES) {
            return false;
        }

        int farLand = countSupportedSamples(context, centerX, centerZ, centerY, FAR_SAMPLE_OFFSETS, FAR_HEIGHT_TOLERANCE);
        return farLand >= MIN_FAR_LAND_SAMPLES;
    }

    private static int countSupportedSamples(GenerationContext context, int centerX, int centerZ, int centerY, int[] offsets, int heightTolerance) {
        int landSamples = 0;
        for (int dx : offsets) {
            for (int dz : offsets) {
                int surfaceY = surfaceY(context, centerX + dx, centerZ + dz);
                if (isValidSurface(context, surfaceY) && Math.abs(surfaceY - centerY) <= heightTolerance) {
                    landSamples++;
                }
            }
        }
        return landSamples;
    }

    private static int surfaceY(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstFreeHeight(
                x,
                z,
                Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(),
                context.randomState()
        ) - 1;
    }

    private static boolean isValidSurface(GenerationContext context, int surfaceY) {
        return surfaceY >= context.heightAccessor().getMinY() + MIN_SURFACE_ABOVE_BOTTOM
                && surfaceY <= context.heightAccessor().getMaxY();
    }
}
