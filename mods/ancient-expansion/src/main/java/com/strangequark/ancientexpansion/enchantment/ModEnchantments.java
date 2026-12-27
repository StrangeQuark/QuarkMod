package com.strangequark.ancientexpansion.enchantment;

import com.strangequark.ancientexpansion.AncientExpansionMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;

public final class ModEnchantments {
    public static final ResourceKey<Enchantment> RELIC_EFFICIENCY = key("relic_efficiency");
    public static final ResourceKey<Enchantment> ECHO_PROSPECTOR = key("echo_prospector");
    public static final ResourceKey<Enchantment> WORLDBREAKER = key("worldbreaker");
    public static final ResourceKey<Enchantment> WARBOUND = key("warbound");
    public static final ResourceKey<Enchantment> SOUL_SIPHON = key("soul_siphon");
    public static final ResourceKey<Enchantment> TROPHY_RITE = key("trophy_rite");

    private ModEnchantments() {
    }

    private static ResourceKey<Enchantment> key(String path) {
        return ResourceKey.create(Registries.ENCHANTMENT, AncientExpansionMod.id(path));
    }
}
