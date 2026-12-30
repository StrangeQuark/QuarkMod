package com.strangequark.netherexpansion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.strangequark.netherexpansion.world.NetherBiomeDensity;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RandomState.class)
public abstract class RandomStateMixin {
    @WrapOperation(method = "createForGenerator", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/NoiseGeneratorSettings;noiseRouter()Lnet/minecraft/world/level/levelgen/NoiseRouter;"))
    private static NoiseRouter matchBiomeSurfaceEstimate(NoiseGeneratorSettings settings, Operation<NoiseRouter> original,
                                                         @Local(argsOnly = true) ChunkGenerator generator) {
        NoiseRouter router = original.call(settings);
        if (NetherBiomeDensity.usesOpenNether(settings)) {
            DensityFunction surface = NetherBiomeDensity.flatten(generator.getBiomeSource(), settings).rewrite(router.chunkSurfaceLevel());
            return new NoiseRouter(router.temperature(), router.vegetation(), router.continents(), router.erosion(),
                    router.depth(), router.ridges(), surface, router.finalDensity());
        }
        return router;
    }
}
