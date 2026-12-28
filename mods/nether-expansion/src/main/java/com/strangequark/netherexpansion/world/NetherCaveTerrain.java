package com.strangequark.netherexpansion.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Interval;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions.HolderHolder;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;

public record NetherCaveTerrain(DensityFunction caveDensity, DensityFunction baseTerrain) implements DensityFunction {
    public static final MapCodec<NetherCaveTerrain> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            DensityFunction.CODEC.fieldOf("cave_density").forGetter(NetherCaveTerrain::caveDensity),
            DensityFunction.CODEC.fieldOf("base_terrain").forGetter(NetherCaveTerrain::baseTerrain)
    ).apply(instance, NetherCaveTerrain::new));

    static final ResourceKey<DensityFunction> OVERWORLD_TERRAIN =
            ResourceKey.create(Registries.DENSITY_FUNCTION, Identifier.withDefaultNamespace("overworld/sloped_cheese"));

    public DensityFunction carve(DensityFunction terrain) {
        // Keep vanilla's cave, blending, and structure functions, but feed them the Nether's base density.
        return new DfRewriteRule() {
            @Override
            public DensityFunction rewrite(DensityFunction function) {
                if (function instanceof HolderHolder holder && holder.function().is(OVERWORLD_TERRAIN)) {
                    return terrain;
                }
                return function.rewriteChildren(this);
            }
        }.rewrite(caveDensity);
    }

    @Override
    public DensitySampler compileSampler(CompileContext context) {
        return carve(baseTerrain).compileSampler(context);
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        return new NetherCaveTerrain(caveDensity, rule.rewrite(baseTerrain));
    }

    @Override
    public Interval range() {
        return Interval.INFINITE;
    }

    @Override
    public int domainAxes() {
        return ALL_AXES;
    }

    @Override
    public MapCodec<NetherCaveTerrain> codec() {
        return CODEC;
    }
}
