package com.strangequark.dreamdimension.effect;

import com.strangequark.dreamdimension.DreamDimensionMod;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;

public final class ModStatusEffects {
    public static final Holder<MobEffect> DREAM_READINESS = Registry.registerForHolder(
            BuiltInRegistries.MOB_EFFECT,
            ResourceKey.create(Registries.MOB_EFFECT, DreamDimensionMod.id("dream_readiness")),
            new DreamReadinessStatusEffect()
    );

    private ModStatusEffects() {
    }

    public static void registerStatusEffects() {
    }
}
