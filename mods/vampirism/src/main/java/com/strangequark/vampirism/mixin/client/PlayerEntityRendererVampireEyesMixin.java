package com.strangequark.vampirism.mixin.client;

import com.strangequark.vampirism.client.VampirePlayerEyesFeatureRenderer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.world.entity.Avatar;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class PlayerEntityRendererVampireEyesMixin extends LivingEntityRenderer<Avatar, AvatarRenderState, PlayerModel> {
    protected PlayerEntityRendererVampireEyesMixin(EntityRendererProvider.Context context, PlayerModel model, float shadowRadius) {
        super(context, model, shadowRadius);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void quarkmod_vampirism$addVampireEyesFeature(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
        this.addLayer(new VampirePlayerEyesFeatureRenderer(this, context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER)));
    }
}
