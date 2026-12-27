package com.strangequark.vampirism.mixin;

import com.strangequark.vampirism.vampire.VampireData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IronGolem.class)
public abstract class IronGolemEntityVampireTargetMixin extends AbstractGolem {
    protected IronGolemEntityVampireTargetMixin(EntityType<? extends AbstractGolem> entityType, Level world) {
        super(entityType, world);
    }

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void quarkmod_vampirism$targetVampirePlayers(CallbackInfo ci) {
        IronGolem golem = (IronGolem) (Object) this;
        this.targetSelector.addGoal(
                3,
                new NearestAttackableTargetGoal<>(
                        golem,
                        Player.class,
                        10,
                        true,
                        false,
                        (target, world) -> target instanceof Player player && VampireData.isVampire(player)
                )
        );
    }
}
