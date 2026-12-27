package com.strangequark.vampirism.mixin.client;

import com.strangequark.vampirism.vampire.BloodDrainClientState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class ClientPlayerEntityDrainSwingMixin {
    @Inject(method = "swing", at = @At("HEAD"), cancellable = true)
    private void quarkmod_vampirism$suppressDrainSwing(InteractionHand hand, SwingAnimation animation, boolean sendToSwingingEntity, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof LocalPlayer && BloodDrainClientState.consumeSwingSuppression()) {
            cir.setReturnValue(false);
        }
    }
}
