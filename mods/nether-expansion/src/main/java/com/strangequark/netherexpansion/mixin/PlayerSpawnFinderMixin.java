package com.strangequark.netherexpansion.mixin;

import com.strangequark.netherexpansion.NetherExpansionMod;
import com.strangequark.netherexpansion.world.NetherSpawn;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.PlayerSpawnFinder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerSpawnFinder.class)
public abstract class PlayerSpawnFinderMixin {
    @Inject(method = "getLevelRespawnPos", at = @At("HEAD"), cancellable = true)
    private static void useSafeNetherSpawnColumn(ServerLevel level, int x, int z, CallbackInfoReturnable<BlockPos> cir) {
        if (level.dimension() == Level.NETHER
                && level.getRespawnData().dimension() == Level.NETHER
                && level.getGameRules().get(NetherExpansionMod.START_IN_NETHER)) {
            cir.setReturnValue(NetherSpawn.findRespawnInColumn(level, x, z));
        }
    }
}
