package com.strangequark.netherexpansion.world;

import com.mojang.serialization.MapCodec;
import com.strangequark.netherexpansion.NetherExpansionMod;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Interval;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions.HolderHolder;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.minecraft.world.level.levelgen.densityfunction.DensityFunctions.lerp;
import static net.minecraft.world.level.levelgen.densityfunction.DensityFunctions.linearUpscale;
import static net.minecraft.world.level.levelgen.densityfunction.DensityFunctions.max;
import static net.minecraft.world.level.levelgen.densityfunction.DensityFunctions.yClampedGradient;

public record NetherBiomeDensity(BiomeSource biomes, NoiseRouter router, ResourceKey<Biome> biome) implements DensityFunction {
    private static final int GRID_SPACING = 8;
    private static final int EDGE_RADIUS = 24;
    private static final float PLATEAU_HEIGHT = 75.5F;
    private static final ResourceKey<DensityFunction> PRELIMINARY_SURFACE =
            ResourceKey.create(Registries.DENSITY_FUNCTION, NetherExpansionMod.id("nether/preliminary_surface"));
    private static final ResourceKey<MaterialRule> OPEN_NETHER =
            ResourceKey.create(Registries.MATERIAL_RULE, NetherExpansionMod.id("open_nether"));

    public static boolean usesOpenNether(NoiseGeneratorSettings settings) {
        return settings.materialRule().is(OPEN_NETHER);
    }

    public record Terrain(DensityFunction density, Aquifer.@Nullable Config aquifer) {
        public static @Nullable Terrain forGenerator(BiomeSource biomes, NoiseGeneratorSettings settings) {
            if (!usesOpenNether(settings)) {
                return null;
            }
            DfRewriteRule flatten = flatten(biomes, settings);
            return new Terrain(flatten.rewrite(settings.noiseRouter().finalDensity()),
                    settings.aquifers().map(config -> config.rewrite(flatten)).orElse(null));
        }
    }

    public static DfRewriteRule flatten(BiomeSource biomes, NoiseGeneratorSettings settings) {
        NoiseRouter router = settings.noiseRouter();
        DensityFunction plains = mask(biomes, router, CinderPlains.BIOME);
        DensityFunction groves = mask(biomes, router, NetherBiomesRegistry.ASHWOOD_GROVES);
        DensityFunction marshes = mask(biomes, router, NetherBiomesRegistry.SOULREED_MARSHES);
        DensityFunction dunes = mask(biomes, router, NetherBiomesRegistry.CINDER_DUNES);
        DensityFunction cliffs = mask(biomes, router, NetherBiomesRegistry.IRONROOT_CLIFFS);
        DensityFunction gravefen = mask(biomes, router, NetherBiomesRegistry.GRAVEFEN);
        DensityFunction plateau = router.vegetation().mul(4.0F).clamp(-3.0F, 3.0F).add(PLATEAU_HEIGHT);
        DensityFunction groveHeight = new NetherRelief(NetherExpansionMod.id("grove_ground"), 0.8, 0.8)
                .mul(11.0F).add(settings.seaLevel() + 24.0F);
        DensityFunction marshHeight = new NetherRelief(NetherExpansionMod.id("marsh_banks"), 1.0, 1.0)
                .mul(8.0F).add(settings.seaLevel() + 2.0F);
        DensityFunction duneHeight = new NetherRelief(NetherExpansionMod.id("dune_ridges"), 1.55, 0.60)
                .mul(16.0F).add(settings.seaLevel() + 25.0F);
        DensityFunction fenHeight = new NetherRelief(NetherExpansionMod.id("gravefen_banks"), 0.8, 0.8)
                .mul(5.5F).add(59.0F);
        DensityFunction y = yClampedGradient(-64, 320, -64, 320);
        DensityFunction plateauDensity = plateau.sub(y).mul(0.14F);
        DensityFunction groveDensity = groveHeight.sub(y).mul(0.14F);
        DensityFunction marshDensity = marshHeight.sub(y).mul(0.14F);
        DensityFunction duneDensity = duneHeight.sub(y).mul(0.14F);
        DensityFunction fenDensity = fenHeight.sub(y).mul(0.14F);
        Map<DensityFunction, DensityFunction> rewritten = new HashMap<>();

        // Blend the base terrain before the vanilla cave functions run. Give surfaces and aquifers the same height estimate.
        return new DfRewriteRule() {
            @Override
            public DensityFunction rewrite(DensityFunction function) {
                DensityFunction replacement = rewritten.get(function);
                if (replacement != null) {
                    return replacement;
                }
                if (function instanceof NetherCaveTerrain terrain) {
                    DensityFunction base = terrain.baseTerrain().add(cliffs.mul(0.9F));
                    base = lerp(groves, base, max(base, groveDensity));
                    DensityFunction lowlands = lerp(dunes, lerp(marshes, base, marshDensity), duneDensity);
                    replacement = terrain.carve(lerp(plains, lerp(gravefen, lowlands, fenDensity), plateauDensity));
                } else if (function instanceof HolderHolder holder && holder.function().is(NetherCaveTerrain.OVERWORLD_TERRAIN)) {
                    replacement = lerp(plains, function, plateauDensity);
                } else if (function instanceof HolderHolder holder && holder.function().is(PRELIMINARY_SURFACE)) {
                    DensityFunction base = function.add(cliffs.mul(15.0F));
                    base = lerp(groves, base, max(base, groveHeight.sub(3.0F)));
                    DensityFunction lowlands = lerp(dunes, lerp(marshes, base, marshHeight.sub(3.0F)), duneHeight.sub(3.0F));
                    replacement = lerp(plains, lerp(gravefen, lowlands, fenHeight.sub(3.0F)), plateau.sub(3.0F));
                } else {
                    replacement = function.rewriteChildren(this);
                }
                rewritten.put(function, replacement);
                return replacement;
            }
        };
    }

    private static DensityFunction mask(BiomeSource biomes, NoiseRouter router, ResourceKey<Biome> biome) {
        return linearUpscale(new NetherBiomeDensity(biomes, router, biome), GRID_SPACING, 1);
    }

    @Override
    public DensitySampler compileSampler(CompileContext context) {
        Map<DensityFunction, DensitySampler> climate = new HashMap<>();
        for (DensityFunction function : List.of(router.temperature(), router.vegetation(), router.continents(),
                router.erosion(), router.depth(), router.ridges())) {
            climate.computeIfAbsent(function, input -> input.compileSampler(context));
        }
        return new DensitySampler() {
            private NoiseBiomeResolver resolver(SamplerContext samplingContext) {
                return biomes.createResolver(router.createClimateSampler(function -> climate.get(function).bind(samplingContext)));
            }

            @Override
            public void sampleVolume(SamplerContext context, DensityBuffer buffer, DensityVolume volume) {
                NoiseBiomeResolver resolver = resolver(context);
                for (int z = 0; z < volume.sizeZ(); z++) {
                    for (int x = 0; x < volume.sizeX(); x++) {
                        float strength = strength(resolver, volume.blockX(x), volume.blockZ(z));
                        for (int y = 0; y < volume.sizeY(); y++) {
                            buffer.set(volume.indexUnchecked(x, y, z), strength);
                        }
                    }
                }
            }

            @Override
            public float sampleValue(SamplerContext context, int x, int y, int z) {
                return strength(resolver(context), x, z);
            }
        };
    }

    private float strength(NoiseBiomeResolver resolver, int x, int z) {
        int weight = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (resolver.getNoiseBiome(QuartPos.fromBlock(x + dx * EDGE_RADIUS), 0, QuartPos.fromBlock(z + dz * EDGE_RADIUS))
                        .is(biome)) {
                    weight += (2 - Math.abs(dx)) * (2 - Math.abs(dz));
                }
            }
        }
        return Mth.smoothstep(Math.clamp((weight / 16.0F - 0.33F) / 0.50F, 0.0F, 1.0F));
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        return this;
    }

    @Override
    public Interval range() {
        return Interval.of(0.0F, 1.0F);
    }

    @Override
    public int domainAxes() {
        return AXIS_X | AXIS_Z;
    }

    @Override
    public MapCodec<? extends DensityFunction> codec() {
        throw new UnsupportedOperationException("Nether biome density is applied at runtime");
    }
}
