package com.strangequark.vampirism.mixin;

import com.strangequark.vampirism.vampire.VampireData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.VillagerHostilesSensor;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VillagerHostilesSensor.class)
public abstract class VillagerHostilesSensorVampireMixin {
    private static final double VAMPIRE_PLAYER_DANGER_RANGE = 8.0D;

    @Inject(method = "isMatchingEntity", at = @At("HEAD"), cancellable = true)
    private void quarkmod_vampirism$treatVampirePlayersAsHostile(
            ServerLevel world,
            LivingEntity entity,
            LivingEntity target,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (target instanceof Player player
                && VampireData.isVampire(player)
                && target.distanceToSqr(entity) <= VAMPIRE_PLAYER_DANGER_RANGE * VAMPIRE_PLAYER_DANGER_RANGE) {
            cir.setReturnValue(true);
        }
    }
}
