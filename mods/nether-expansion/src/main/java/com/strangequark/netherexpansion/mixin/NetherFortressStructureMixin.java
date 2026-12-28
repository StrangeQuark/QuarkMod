package com.strangequark.netherexpansion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.strangequark.netherexpansion.world.CinderPlainsDensity;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.NetherFortressStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NetherFortressStructure.class)
public abstract class NetherFortressStructureMixin {
    @WrapOperation(method = "generatePieces", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/pieces/StructurePiecesBuilder;moveInsideHeights(Lnet/minecraft/util/RandomSource;II)V"))
    private static void raiseFortressAboveLava(StructurePiecesBuilder pieces, RandomSource random, int minY, int maxY,
                                               Operation<Void> original, @Local(argsOnly = true) Structure.GenerationContext context) {
        int offset = 0;
        if (context.chunkGenerator() instanceof NoiseBasedChunkGenerator generator
                && CinderPlainsDensity.usesOpenNether(generator.generatorSettings().value())) {
            offset = generator.getSeaLevel() - 32;
        }
        original.call(pieces, random, minY + offset, maxY + offset);
    }
}
