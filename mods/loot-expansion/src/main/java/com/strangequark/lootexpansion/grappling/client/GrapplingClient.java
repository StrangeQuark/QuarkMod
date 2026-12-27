package com.strangequark.lootexpansion.grappling.client;

import com.strangequark.lootexpansion.grappling.entity.GrapplingHookEntity;
import com.strangequark.lootexpansion.grappling.entity.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public final class GrapplingClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererProvider<GrapplingHookEntity> hookRenderer = GrapplingHookEntityRenderer::new;
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.GRAPPLING_HOOK), hookRenderer);
    }
}
