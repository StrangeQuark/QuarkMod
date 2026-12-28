package com.strangequark.netherexpansion.client;

import com.strangequark.netherexpansion.NetherExpansionMod;
import com.strangequark.netherexpansion.entity.NetherEntities;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.animal.cow.Cow;

public final class NetherExpansionClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Registry.register(BuiltInClientRegistries.SPRITE_SOURCE_TYPE, NetherExpansionMod.id("netherrack_ores"), NetherrackOreSprites.CODEC);
        EntityRendererProvider<Cow> renderer = CowRenderer::new;
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(NetherEntities.NETHER_COW), renderer);
    }
}
