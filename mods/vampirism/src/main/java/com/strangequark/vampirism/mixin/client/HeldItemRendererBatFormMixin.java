package com.strangequark.vampirism.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.strangequark.vampirism.client.BatFormPlayerRenderState;
import com.strangequark.vampirism.client.FeedingPlayerRenderState;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class HeldItemRendererBatFormMixin {
    @Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void quarkmod_vampirism$hideFirstPersonHandsInBatForm(float partialTicks, PoseStack matrices,
            SubmitNodeCollector collector, PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, CallbackInfo ci) {
        if (player.avatarRenderState instanceof BatFormPlayerRenderState batForm && batForm.quarkmod_vampirism$isBatForm()) {
            ci.cancel();
        }
    }

    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private void quarkmod_vampirism$applyBloodDrainFirstPersonPose(PlayerRenderState player,
            FirstPersonHandsAndItemsRenderState state, float partialTicks, float pitch, InteractionHand hand, float swing,
            ItemStack stack, float equipProgress, PoseStack matrices, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        AvatarRenderState avatar = player.avatarRenderState;
        FeedingPlayerRenderState feeding = (FeedingPlayerRenderState) avatar;
        boolean directFeeding = feeding.quarkmod_vampirism$isDirectFeeding();
        if (!directFeeding && !feeding.quarkmod_vampirism$isSiphoningBlood()) {
            return;
        }

        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? avatar.mainArm : avatar.mainArm.getOpposite();
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float pulse = Mth.sin(avatar.ageInTicks * 0.55F) * 0.02F;

        if (directFeeding) {
            matrices.translate(side * -0.12F, -0.16F + pulse, -0.22F);
            matrices.rotateDegrees(Axis.XP, -22.0F + pulse * 180.0F);
            matrices.rotateDegrees(Axis.YP, side * 20.0F);
            matrices.rotateDegrees(Axis.ZP, side * -8.0F);
        } else {

            matrices.translate(side * -0.06F, -0.08F + pulse, -0.12F);
            matrices.rotateDegrees(Axis.XP, -12.0F + pulse * 120.0F);
            matrices.rotateDegrees(Axis.YP, side * 10.0F);
            matrices.rotateDegrees(Axis.ZP, side * -4.0F);
        }
    }
}
