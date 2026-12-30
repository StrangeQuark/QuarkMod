package com.strangequark.netherexpansion.world;

import com.strangequark.netherexpansion.NetherExpansionMod;
import net.fabricmc.fabric.api.biome.v1.NetherBiomes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;

public final class NetherBiomesRegistry {
    public static final ResourceKey<Biome> ASHWOOD_GROVES = biome("ashwood_groves");
    public static final ResourceKey<Biome> SOULREED_MARSHES = biome("soulreed_marshes");
    public static final ResourceKey<Biome> CINDER_DUNES = biome("cinder_dunes");
    public static final ResourceKey<Biome> IRONROOT_CLIFFS = biome("ironroot_cliffs");
    public static final ResourceKey<Biome> GRAVEFEN = biome("gravefen");

    private NetherBiomesRegistry() {
    }

    public static void register() {
        add(ASHWOOD_GROVES, 0.36F, 0.28F, 0.14F);
        add(SOULREED_MARSHES, -0.30F, 0.32F, 0.16F);
        add(CINDER_DUNES, 0.33F, -0.58F, 0.15F);
        add(IRONROOT_CLIFFS, -0.41F, -0.31F, 0.16F);
        add(GRAVEFEN, -0.29F, -0.025F, 0.125F);
    }

    private static void add(ResourceKey<Biome> biome, float temperature, float humidity, float offset) {
        NetherBiomes.addNetherBiome(biome, Climate.parameters(temperature, humidity, 0.0F, 0.0F, 0.0F, 0.0F, offset));
    }

    private static ResourceKey<Biome> biome(String name) {
        return ResourceKey.create(Registries.BIOME, NetherExpansionMod.id(name));
    }
}
