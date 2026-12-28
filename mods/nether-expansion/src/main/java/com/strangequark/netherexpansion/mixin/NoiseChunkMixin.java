package com.strangequark.netherexpansion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.strangequark.netherexpansion.world.NetherAquifer;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.densityfunction.DensitySamplerSet;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NoiseChunk.class)
public abstract class NoiseChunkMixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/Aquifer$Config;create("
                    + "Lnet/minecraft/world/level/levelgen/densityfunction/DensitySamplerSet;"
                    + "Lnet/minecraft/world/level/levelgen/PositionalRandomFactory;"
                    + "Lnet/minecraft/world/level/levelgen/densityfunction/DensityVolume;"
                    + "Lnet/minecraft/world/level/levelgen/Aquifer$FluidPicker;)Lnet/minecraft/world/level/levelgen/Aquifer;"))
    private Aquifer createNetherAquifer(Aquifer.Config config, DensitySamplerSet samplers, PositionalRandomFactory random,
                                        DensityVolume volume, Aquifer.FluidPicker picker, Operation<Aquifer> original) {
        if (picker instanceof NetherAquifer nether) {
            return nether.restoreLava(original.call(config, samplers, random, volume, nether.aquiferPicker()));
        }
        return original.call(config, samplers, random, volume, picker);
    }
}
