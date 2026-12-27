package com.strangequark.ancientexpansion.mixin;

import com.strangequark.ancientexpansion.enchantment.AncientEnchantmentLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.class)
public abstract class AbstractBlockWorldbreakerMixin {
    @Inject(method = "getDestroyProgress", at = @At("HEAD"), cancellable = true)
    private void quarkmod_ancientexpansion$worldbreakerBreaksNormallyUnbreakableBlocks(
            BlockState state,
            Player player,
            BlockGetter world,
            BlockPos pos,
            CallbackInfoReturnable<Float> cir
    ) {
        if (state.getDestroySpeed(world, pos) == -1.0F && AncientEnchantmentLogic.canWorldbreak(player, state)) {
            cir.setReturnValue(AncientEnchantmentLogic.worldbreakerMiningDelta(state, player));
        }
    }
}
