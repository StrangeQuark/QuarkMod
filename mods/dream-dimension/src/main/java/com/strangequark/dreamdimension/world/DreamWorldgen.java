package com.strangequark.dreamdimension.world;

import com.strangequark.dreamdimension.DreamDimensionMod;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public final class DreamWorldgen {
    private static final ResourceKey<PlacedFeature> ETHEREAL_ORE = placedFeatureKey("ethereal_ore");
    private static final ResourceKey<PlacedFeature> ETHEREAL_TREE = placedFeatureKey("ethereal_tree");

    private DreamWorldgen() {
    }

    public static void register() {
        BiomeModifications.addFeature(DreamWorldgen::isDreamBiome, GenerationStep.Decoration.UNDERGROUND_ORES, ETHEREAL_ORE);
        BiomeModifications.addFeature(DreamWorldgen::isDreamBiome, GenerationStep.Decoration.VEGETAL_DECORATION, ETHEREAL_TREE);
    }

    private static boolean isDreamBiome(BiomeSelectionContext context) {
        return context.getBiomeKey().identifier().getNamespace().equals(DreamDimensionMod.REGISTRY_NAMESPACE)
                && context.getBiomeKey().identifier().getPath().startsWith("dream/");
    }

    private static ResourceKey<PlacedFeature> placedFeatureKey(String path) {
        return ResourceKey.create(Registries.PLACED_FEATURE, DreamDimensionMod.id(path));
    }
}
