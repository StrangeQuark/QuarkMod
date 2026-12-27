package com.strangequark.dreamdimension.mixin.client;

import com.strangequark.dreamdimension.DreamDimensionMod;
import com.strangequark.dreamdimension.client.EtherealRenderStateAccess;
import com.strangequark.dreamdimension.ethereal.EtherealEvents;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererEtherealMixin<S extends LivingEntityRenderState> {
    private static final Identifier ETHEREAL_MOB_TEXTURE = DreamDimensionMod.id("textures/entity/ethereal_mob.png");

    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("RETURN")
    )
    private void quarkmod$updateEtherealRenderState(
            LivingEntity entity,
            LivingEntityRenderState state,
            float tickProgress,
            CallbackInfo ci
    ) {
        boolean ethereal = EtherealEvents.isEtherealEntity(entity);
        ((EtherealRenderStateAccess) state).quarkmod$setEthereal(ethereal);
    }

    @Inject(
            method = "getRenderType(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;ZZZ)Lnet/minecraft/client/renderer/rendertype/RenderType;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void quarkmod$getEtherealRenderLayer(
            LivingEntityRenderState state,
            boolean visible,
            boolean translucent,
            boolean outline,
            CallbackInfoReturnable<RenderType> cir
    ) {
        if (((EtherealRenderStateAccess) state).quarkmod$isEthereal() && visible) {
            cir.setReturnValue(net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucentEmissive(ETHEREAL_MOB_TEXTURE));
        }
    }

    @Inject(
            method = "getModelTint(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)I",
            at = @At("HEAD"),
            cancellable = true
    )
    private void quarkmod$getEtherealMixColor(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
        if (((EtherealRenderStateAccess) state).quarkmod$isEthereal()) {
            int alpha = 205 + Math.clamp((int) (Mth.sin(state.ageInTicks * 0.16F) * 24.0F), -24, 24);
            cir.setReturnValue(alpha << 24 | 0xE8FEFF);
        }
    }
}
