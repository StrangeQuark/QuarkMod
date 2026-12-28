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

import java.util.List;

public final class NetherOres {
    private static final List<String> ORES = List.of(
            "coal", "coal_upper", "copper", "iron", "iron_small", "gold",
            "lapis", "lapis_buried", "redstone", "diamond", "diamond_buried", "emerald"
    );

    private NetherOres() {
    }

    public static void register() {
        BiomeModifications.create(NetherExpansionMod.id("nether_shoreline_ores"))
                .add(ModificationPhase.REPLACEMENTS, BiomeSelectors.tag(BiomeTags.IS_NETHER), context -> {
                    var generation = context.getGenerationSettings();
                    var step = GenerationStep.Decoration.UNDERGROUND_ORES;
                    for (String ore : List.of("ore_magma", "ore_blackstone")) {
                        if (generation.removeFeature(step, ResourceKey.create(Registries.PLACED_FEATURE, Identifier.withDefaultNamespace(ore)))) {
                            generation.addFeature(step, ResourceKey.create(Registries.PLACED_FEATURE, NetherExpansionMod.id("nether/" + ore)));
                        }
                    }
                });
        for (String ore : ORES) {
            BiomeModifications.addFeature(
                    BiomeSelectors.tag(BiomeTags.IS_NETHER),
                    GenerationStep.Decoration.UNDERGROUND_ORES,
                    ResourceKey.create(Registries.PLACED_FEATURE, NetherExpansionMod.id("nether/ore_" + ore))
            );
        }
    }
}
