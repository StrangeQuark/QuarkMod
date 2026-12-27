package com.strangequark.ancientexpansion.mixin;

import com.strangequark.ancientexpansion.enchantment.AncientEnchantmentLogic;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerEntityAncientPickaxeMixin {
    @Inject(method = "hasCorrectToolForDrops", at = @At("HEAD"), cancellable = true)
    private void quarkmod_ancientexpansion$worldbreakerCanHarvest(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        Player player = (Player) (Object) this;
        if (AncientEnchantmentLogic.canWorldbreak(player, state)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
    private void quarkmod_ancientexpansion$relicEfficiencySpeedsRepeatedBlocks(BlockState state, CallbackInfoReturnable<Float> cir) {
        Player player = (Player) (Object) this;
        float bonus = AncientEnchantmentLogic.relicEfficiencyBonus(player, state);
        if (bonus > 0.0F) {
            cir.setReturnValue(cir.getReturnValueF() + bonus);
        }
    }
}
