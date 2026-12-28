package com.strangequark.netherexpansion.mixin;

import com.google.common.base.Suppliers;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.strangequark.netherexpansion.world.CinderPlainsDensity.Terrain;
import com.strangequark.netherexpansion.world.NetherAquifer;
import net.minecraft.core.Holder;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class CinderPlainsTerrainMixin {
    @Unique
    private Supplier<@Nullable Terrain> quarkmod$cinderTerrain;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void prepareCinderTerrain(BiomeSource biomes, Holder<NoiseGeneratorSettings> holder, CallbackInfo ci) {
        // Density function holders are bound after world presets construct their generators.
        quarkmod$cinderTerrain = Suppliers.memoize(() -> Terrain.forGenerator(biomes, holder.value()));
    }

    @WrapOperation(method = "createNoiseChunk", at = @At(value = "NEW",
            target = "(Lnet/minecraft/world/level/levelgen/RandomState;"
                    + "Lnet/minecraft/world/level/levelgen/densityfunction/DensityVolume;"
                    + "Lnet/minecraft/util/context/ContextMap;"
                    + "Lnet/minecraft/world/level/levelgen/densityfunction/DensityFunction;"
                    + "Lnet/minecraft/world/level/levelgen/Aquifer$Config;"
                    + "Lnet/minecraft/world/level/levelgen/Aquifer$FluidPicker;)Lnet/minecraft/world/level/levelgen/NoiseChunk;"))
    private NoiseChunk useOpenNetherTerrain(RandomState random, DensityVolume volume, ContextMap fields, DensityFunction density,
                                            Aquifer.@Nullable Config aquifer, Aquifer.FluidPicker picker, Operation<NoiseChunk> original) {
        Terrain terrain = quarkmod$cinderTerrain.get();
        if (terrain == null) {
            return original.call(random, volume, fields, density, aquifer, picker);
        }
        return original.call(random, volume, fields, terrain.density(), terrain.aquifer(),
                new NetherAquifer(picker, random.verticalAnchors().seaLevel()));
    }
}
