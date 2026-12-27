package com.strangequark.vampirism.mixin;

import com.strangequark.vampirism.block.CoffinBlock;
import com.strangequark.vampirism.vampire.VampireData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractBedBlock.class)
public abstract class BedBlockVampireMixin {
    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void quarkmod_vampirism$disallowVampireBedUse(
            BlockState state,
            Level world,
            BlockPos pos,
            Player player,
            BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (state.getBlock() instanceof CoffinBlock || !VampireData.isVampire(player)) {
            return;
        }

        if (!world.isClientSide()) {
            player.sendOverlayMessage(Component.translatable("block.quarkmod.bed.vampire_forbidden"));
        }
        cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
    }
}
