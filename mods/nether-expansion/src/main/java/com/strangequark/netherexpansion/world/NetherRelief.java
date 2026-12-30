package com.strangequark.netherexpansion.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Interval;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

record NetherRelief(Identifier seed, double xScale, double zScale) implements DensityFunction {
    private static final NormalNoise NOISE = NormalNoise.createParity(-6, 1.0, 0.55, 0.2);

    @Override
    public DensitySampler compileSampler(CompileContext context) {
        Noise noise = NOISE.create(context.createRandom(seed));
        return new DensitySampler() {
            @Override
            public float sampleValue(SamplerContext context, int x, int y, int z) {
                return (float) Math.clamp(noise.get(x * xScale, z * zScale), -1.0, 1.0);
            }

            @Override
            public void sampleVolume(SamplerContext context, DensityBuffer buffer, DensityVolume volume) {
                DensitySampler.sampleVolumeNaive(context, buffer, volume, this);
            }
        };
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        return this;
    }

    @Override
    public Interval range() {
        return Interval.ofSymmetric(1.0F);
    }

    @Override
    public int domainAxes() {
        return AXIS_X | AXIS_Z;
    }

    @Override
    public MapCodec<? extends DensityFunction> codec() {
        throw new UnsupportedOperationException("Nether surface relief is applied at runtime");
    }
}
