package com.strangequark.netherexpansion.world;

import com.strangequark.netherexpansion.NetherExpansionMod;
import net.fabricmc.fabric.api.biome.v1.NetherBiomes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;

public final class CinderPlains {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, NetherExpansionMod.id("cinder_plains"));

    private CinderPlains() {
    }

    public static void register() {
        NetherBiomes.addNetherBiome(BIOME, Climate.parameters(0.26F, -0.30F, 0.0F, 0.0F, 0.0F, 0.0F, 0.14F));
    }
}
