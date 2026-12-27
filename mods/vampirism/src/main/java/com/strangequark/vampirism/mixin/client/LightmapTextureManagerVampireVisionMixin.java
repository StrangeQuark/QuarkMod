package com.strangequark.vampirism.mixin.client;

import com.strangequark.vampirism.vampire.VampireData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapTextureManagerVampireVisionMixin {
    @Unique
    private static final float VAMPIRE_NIGHT_VISION_STRENGTH = 0.1F;

    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "extract", at = @At("TAIL"))
    private void quarkmod_vampirism$applyPartialVampireNightVision(LightmapRenderState state, float partialTicks, CallbackInfo ci) {
        if (this.minecraft.player != null && VampireData.isVampire(this.minecraft.player)) {
            state.nightVisionEffectIntensity = Math.max(state.nightVisionEffectIntensity, VAMPIRE_NIGHT_VISION_STRENGTH);
        }
    }
}
