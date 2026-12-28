package com.strangequark.netherexpansion.world;

import com.strangequark.netherexpansion.NetherExpansionMod;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public final class NetherGlowstone {
    private static final ResourceKey<PlacedFeature> VANILLA_GLOWSTONE = vanilla("glowstone");
    private static final ResourceKey<PlacedFeature> VANILLA_EXTRA_GLOWSTONE = vanilla("glowstone_extra");
    private static final ResourceKey<PlacedFeature> HANGING_GLOWSTONE =
            ResourceKey.create(Registries.PLACED_FEATURE, NetherExpansionMod.id("nether/glowstone_hanging"));
    private static final ResourceKey<PlacedFeature> SURFACE_GLOWSTONE =
            ResourceKey.create(Registries.PLACED_FEATURE, NetherExpansionMod.id("nether/glowstone_surface"));

    private NetherGlowstone() {
    }

    public static void register() {
        var netherBiomes = BiomeSelectors.tag(BiomeTags.IS_NETHER);
        var decoration = GenerationStep.Decoration.UNDERGROUND_ORES;
        BiomeModifications.create(NetherExpansionMod.id("nether_glowstone"))
                .add(ModificationPhase.REPLACEMENTS, netherBiomes, context -> {
                    var generation = context.getGenerationSettings();
                    generation.removeFeature(decoration, VANILLA_GLOWSTONE);
                    generation.removeFeature(decoration, VANILLA_EXTRA_GLOWSTONE);
                    generation.addFeature(decoration, HANGING_GLOWSTONE);
                    generation.addFeature(decoration, SURFACE_GLOWSTONE);
                });
    }

    private static ResourceKey<PlacedFeature> vanilla(String path) {
        return ResourceKey.create(Registries.PLACED_FEATURE, Identifier.withDefaultNamespace(path));
    }
}
