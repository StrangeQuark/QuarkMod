package com.strangequark.vampirism.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.strangequark.vampirism.client.BatFormPlayerRenderState;
import com.strangequark.vampirism.entity.VampiricBatEntity;
import net.minecraft.client.model.ambient.BatModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.BatRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererBatFormMixin {
    @Unique
    private BatModel quarkmod_vampirism$playerBatModel;

    @Shadow
    protected abstract void setupRotations(LivingEntityRenderState state, PoseStack matrices, float bodyYaw, float baseHeight);

    @Inject(method = "<init>", at = @At("TAIL"))
    private void quarkmod_vampirism$initBatModel(EntityRendererProvider.Context context, EntityModel<?> model, float shadowRadius, CallbackInfo ci) {
        if ((Object) this instanceof AvatarRenderer) {
            this.quarkmod_vampirism$playerBatModel = new BatModel(context.bakeLayer(ModelLayers.BAT));
        }
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("HEAD"), cancellable = true)
    private void quarkmod_vampirism$renderPlayerAsBat(
            LivingEntityRenderState state,
            PoseStack matrices,
            SubmitNodeCollector collector,
            CameraRenderState camera,
            CallbackInfo ci
    ) {
        if (!(state instanceof BatFormPlayerRenderState batFormState) || !batFormState.quarkmod_vampirism$isBatForm()) {
            return;
        }

        if (this.quarkmod_vampirism$playerBatModel == null) {
            return;
        }

        ci.cancel();
        BatRenderState batState = batFormState.quarkmod_vampirism$getBatRenderState();
        matrices.pushPose();
        float baseScale = state.scale;
        matrices.scale(baseScale, baseScale, baseScale);
        this.setupRotations(state, matrices, state.bodyRot, baseScale);
        matrices.scale(-1.0F, -1.0F, 1.0F);
        matrices.scale(2.0F, 2.0F, 2.0F);
        matrices.translate(0.0F, -1.501F, 0.0F);

        collector.submitModel(this.quarkmod_vampirism$playerBatModel, batState, matrices,
                VampiricBatEntity.TEXTURE, state.lightCoords, LivingEntityRenderer.getOverlayCoords(state, 0.0F),
                state.outlineColor);
        collector.submitModel(this.quarkmod_vampirism$playerBatModel, batState, matrices,
                RenderTypes.eyes(VampiricBatEntity.EYES_TEXTURE), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        matrices.popPose();
    }
}
