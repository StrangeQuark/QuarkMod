package com.strangequark.dreamdimension.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.strangequark.dreamdimension.DreamDimensionMod;
import net.minecraft.client.Minecraft;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public class SkyRenderingMixin {
    @Unique
    private static final ResourceKey<Level> DREAM_WORLD = ResourceKey.create(Registries.DIMENSION, DreamDimensionMod.id("dream"));
    @Unique
    private static final float DREAM_MOON_SCALE = 2.0F;

    @Inject(method = "renderSun", at = @At("HEAD"), cancellable = true)
    private void hideDreamSun(RenderPass pass, float alpha, PoseStack matrices, CallbackInfo ci) {
        if (isDreamWorld()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderMoon", at = @At("HEAD"))
    private void scaleDreamMoon(
            RenderPass pass,
            MoonPhase phase,
            float alpha,
            PoseStack matrices,
            CallbackInfo ci
    ) {
        if (isDreamWorld()) {
            matrices.pushPose();
            matrices.scale(DREAM_MOON_SCALE, 1.0F, DREAM_MOON_SCALE);
        }
    }

    @Inject(method = "renderMoon", at = @At("RETURN"))
    private void restoreDreamMoonScale(
            RenderPass pass,
            MoonPhase phase,
            float alpha,
            PoseStack matrices,
            CallbackInfo ci
    ) {
        if (isDreamWorld()) {
            matrices.popPose();
        }
    }

    @Unique
    private static boolean isDreamWorld() {
        Minecraft client = Minecraft.getInstance();
        return client.level != null && client.level.dimension().equals(DREAM_WORLD);
    }
}
