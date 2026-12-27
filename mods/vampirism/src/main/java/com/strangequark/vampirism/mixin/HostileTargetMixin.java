package com.strangequark.vampirism.mixin;

import com.strangequark.vampirism.vampire.BloodDrainReactions;
import com.strangequark.vampirism.vampire.VampireData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;

@Mixin(Mob.class)
public abstract class HostileTargetMixin {
    private static final Set<EntityType<?>> VAMPIRE_HOSTILE_EXCEPTIONS = Set.of(
            EntityTypes.WITHER,
            EntityTypes.ENDER_DRAGON,
            EntityTypes.WARDEN,
            EntityTypes.ELDER_GUARDIAN,
            EntityTypes.SHULKER,
            EntityTypes.GUARDIAN,
            EntityTypes.BREEZE,
            EntityTypes.CREAKING,
            EntityTypes.PILLAGER,
            EntityTypes.VINDICATOR,
            EntityTypes.EVOKER,
            EntityTypes.ILLUSIONER,
            EntityTypes.RAVAGER,
            EntityTypes.VEX,
            EntityTypes.ENDERMAN,
            EntityTypes.PIGLIN,
            EntityTypes.PIGLIN_BRUTE,
            EntityTypes.ZOMBIFIED_PIGLIN,
            EntityTypes.BLAZE,
            EntityTypes.WITHER_SKELETON
    );

    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void quarkmod_vampirism$ignoreVampirePlayers(LivingEntity target, CallbackInfo ci) {
        if (!(target instanceof Player player) || !VampireData.isVampire(player) || !((Object) this instanceof Mob mob)) {
            return;
        }

        if (player instanceof ServerPlayer serverPlayer && BloodDrainReactions.isRetaliatingAgainst(mob, serverPlayer)) {
            return;
        }

        if (VAMPIRE_HOSTILE_EXCEPTIONS.contains(mob.getType())) {
            return;
        }

        if (mob instanceof Monster || mob instanceof Enemy) {
            ci.cancel();
        }
    }
}
