package com.strangequark.vampirism.mixin;

import com.strangequark.vampirism.vampire.CoffinSleepHandler;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Player.class)
public abstract class PlayerEntityCoffinSleepMixin {
    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;stopSleepInBed(ZZ)V"
            )
    )
    private void quarkmod_vampirism$keepCoffinSleepersAsleepDuringDay(Player player, boolean skipSleepTimer, boolean updateSleepingPlayers) {
        if (CoffinSleepHandler.shouldSuppressDayWake(player)) {
            return;
        }

        player.stopSleepInBed(skipSleepTimer, updateSleepingPlayers);
    }
}
