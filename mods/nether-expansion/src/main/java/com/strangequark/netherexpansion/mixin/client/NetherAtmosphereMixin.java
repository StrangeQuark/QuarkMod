package com.strangequark.netherexpansion.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AtmosphericFogEnvironment.class)
public abstract class NetherAtmosphereMixin {
    @Inject(method = "getBaseColor", at = @At("HEAD"), cancellable = true)
    private void blendRenderDistanceIntoNightSky(ClientLevel level, Camera camera, int renderDistance, float partialTicks,
                                                 CallbackInfoReturnable<Vector3fc> cir) {
        if (level.dimension() == Level.NETHER) {
            cir.setReturnValue(camera.attributeProbe().getValue(EnvironmentAttributes.SKY_COLOR, partialTicks));
        }
    }
}
