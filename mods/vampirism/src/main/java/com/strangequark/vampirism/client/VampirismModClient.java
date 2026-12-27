package com.strangequark.vampirism.client;

import com.strangequark.vampirism.entity.ModEntities;
import com.strangequark.vampirism.entity.VampireEntity;
import com.strangequark.vampirism.entity.VampiricBatEntity;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public class VampirismModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererProvider<VampireEntity> vampireRenderer = VampireEntityRenderer::new;
        EntityRendererProvider<VampiricBatEntity> batRenderer = VampiricBatEntityRenderer::new;
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.VAMPIRE), vampireRenderer);
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.VAMPIRIC_BAT), batRenderer);
        PlayerBatFormClient.register();
    }
}
