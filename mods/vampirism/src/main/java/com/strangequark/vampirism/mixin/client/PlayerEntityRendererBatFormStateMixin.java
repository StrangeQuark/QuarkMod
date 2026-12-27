package com.strangequark.vampirism.mixin.client;

import com.strangequark.vampirism.client.BatFormPlayerRenderState;
import com.strangequark.vampirism.client.FeedingPlayerRenderState;
import com.strangequark.vampirism.client.VampirePlayerRenderState;
import com.strangequark.vampirism.vampire.PlayerBatForm;
import com.strangequark.vampirism.vampire.VampireData;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.BatRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AvatarRenderer.class)
public abstract class PlayerEntityRendererBatFormStateMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void quarkmod_vampirism$updateBatFormRenderState(
            Avatar avatar,
            AvatarRenderState state,
            float tickDelta,
            CallbackInfo ci
    ) {
        BatFormPlayerRenderState batFormState = (BatFormPlayerRenderState) state;
        FeedingPlayerRenderState feedingState = (FeedingPlayerRenderState) state;
        VampirePlayerRenderState vampireState = (VampirePlayerRenderState) state;
        if (!(avatar instanceof Player player)) {
            batFormState.quarkmod_vampirism$setBatForm(false);
            vampireState.quarkmod_vampirism$setVampire(false);
            feedingState.quarkmod_vampirism$setDirectFeeding(false);
            feedingState.quarkmod_vampirism$setSiphoningBlood(false);
            return;
        }
        boolean batForm = VampireData.isBatForm(player);
        batFormState.quarkmod_vampirism$setBatForm(batForm);
        vampireState.quarkmod_vampirism$setVampire(!batForm && VampireData.isVampire(player));
        feedingState.quarkmod_vampirism$setDirectFeeding(!batForm && VampireData.isDirectFeeding(player));
        feedingState.quarkmod_vampirism$setSiphoningBlood(!batForm && VampireData.isSiphoningBlood(player));

        BatRenderState batState = batFormState.quarkmod_vampirism$getBatRenderState();
        batState.ageInTicks = state.ageInTicks;
        batState.bodyRot = state.bodyRot;
        batState.yRot = state.yRot;
        batState.xRot = state.xRot;
        batState.scale = state.scale;
        batState.hasRedOverlay = state.hasRedOverlay;
        batState.isInvisible = state.isInvisible;
        batState.isInvisibleToPlayer = state.isInvisibleToPlayer;
        batState.outlineColor = state.outlineColor;
        batState.boundingBoxWidth = PlayerBatForm.WIDTH;
        batState.boundingBoxHeight = PlayerBatForm.HEIGHT;
        batState.eyeHeight = PlayerBatForm.EYE_HEIGHT;
        batState.isResting = false;
        batState.flyAnimationState.animateWhen(batForm, player.tickCount);
        batState.restAnimationState.animateWhen(false, player.tickCount);
    }

    @Inject(method = "shouldRenderLayers(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)Z", at = @At("HEAD"), cancellable = true)
    private void quarkmod_vampirism$hidePlayerFeaturesInBatForm(AvatarRenderState state, CallbackInfoReturnable<Boolean> cir) {
        if (((BatFormPlayerRenderState) state).quarkmod_vampirism$isBatForm()) {
            cir.setReturnValue(false);
        }
    }
}
