package com.strangequark.netherexpansion.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.strangequark.netherexpansion.NetherExpansionMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

@Mixin(SkyRenderer.class)
public abstract class NetherSkyMixin {
    @Shadow @Final private TextureAtlas celestialsAtlas;

    @Unique
    private GpuBuffer quarkmod$bloodMoon;

    @Shadow
    private static GpuBuffer buildCelestialQuad(String name, TextureAtlasSprite sprite) {
        throw new AssertionError();
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void createBloodMoon(TextureManager textures, AtlasManager atlases, CallbackInfo ci) {
        quarkmod$bloodMoon = buildCelestialQuad("Nether blood moon", celestialsAtlas.getSprite(NetherExpansionMod.id("blood_moon")));
    }

    @Inject(method = "close", at = @At("RETURN"))
    private void closeBloodMoon(CallbackInfo ci) {
        quarkmod$bloodMoon.close();
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SkyRenderer;renderSkyDisc("
                    + "Lcom/mojang/renderpearl/api/commands/RenderPass;Lorg/joml/Vector3fc;)V"))
    private void matchNetherSkyToFog(SkyRenderer renderer, RenderPass pass, Vector3fc skyColor, Operation<Void> original,
                                     @Local(argsOnly = true) Vector4f fogColor) {
        Vector3fc color = quarkmod$isNether() ? new Vector3f(fogColor.x(), fogColor.y(), fogColor.z()) : skyColor;
        original.call(renderer, pass, color);
    }

    @Inject(method = "renderSun", at = @At("HEAD"), cancellable = true)
    private void hideNetherSun(RenderPass pass, float rainBrightness, PoseStack pose, CallbackInfo ci) {
        if (quarkmod$isNether()) {
            ci.cancel();
        }
    }

    @WrapOperation(method = "renderMoon", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SkyRenderer;drawCelestialBody(Ljava/util/function/Supplier;"
                    + "Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"
                    + "Lcom/mojang/renderpearl/api/buffers/GpuBuffer;Lcom/mojang/renderpearl/api/buffers/GpuBuffer;I)V"))
    private void drawBloodMoon(SkyRenderer renderer, Supplier<String> label, RenderPass pass, GpuBufferSlice transforms,
                                GpuBuffer indices, GpuBuffer vertices, int baseVertex, Operation<Void> original) {
        if (quarkmod$isNether()) {
            original.call(renderer, label, pass, transforms, indices, quarkmod$bloodMoon, 0);
        } else {
            original.call(renderer, label, pass, transforms, indices, vertices, baseVertex);
        }
    }

    @Unique
    private static boolean quarkmod$isNether() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.dimension() == Level.NETHER;
    }
}
