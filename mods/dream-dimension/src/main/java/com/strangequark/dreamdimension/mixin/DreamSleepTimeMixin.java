package com.strangequark.dreamdimension.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.strangequark.dreamdimension.world.DreamDimensionEvents;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
public abstract class DreamSleepTimeMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/attribute/BedRule;canSleep(Lnet/minecraft/world/level/Level;)Z"))
    private boolean allowDreamSleep(boolean canSleep) {
        return canSleep || DreamDimensionEvents.hasPendingDreamTransition((Player) (Object) this);
    }
}
