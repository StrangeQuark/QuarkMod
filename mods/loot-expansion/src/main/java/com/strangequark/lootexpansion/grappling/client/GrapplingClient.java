package com.strangequark.lootexpansion.grappling.client;

import com.strangequark.lootexpansion.grappling.entity.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public final class GrapplingClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.GRAPPLING_HOOK, GrapplingHookEntityRenderer::new);
    }
}
