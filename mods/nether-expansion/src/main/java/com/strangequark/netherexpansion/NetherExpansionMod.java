package com.strangequark.netherexpansion;

import com.strangequark.netherexpansion.block.NetherBlocks;
import com.strangequark.netherexpansion.block.NetherBiomeBlocks;
import com.strangequark.netherexpansion.entity.NetherEntities;
import com.strangequark.netherexpansion.world.CinderPlains;
import com.strangequark.netherexpansion.world.NetherBiomesRegistry;
import com.strangequark.netherexpansion.world.NetherCaveTerrain;
import com.strangequark.netherexpansion.world.NetherGlowstone;
import com.strangequark.netherexpansion.world.NetherOres;
import com.strangequark.netherexpansion.world.NetherSpawn;
import com.strangequark.netherexpansion.world.NetherStarterAnchor;
import com.strangequark.netherexpansion.world.pyramid.ObsidianPyramid;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.worldgen.Carvers;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

public final class NetherExpansionMod implements ModInitializer {
    public static final GameRule<Boolean> START_IN_NETHER = GameRuleBuilder.forBoolean(false)
            .category(GameRuleCategory.PLAYER)
            .buildAndRegister(id("start_in_nether"));

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("quarkmod", path);
    }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, id("nether_cave_terrain"), NetherCaveTerrain.CODEC);
        NetherBlocks.register();
        NetherBiomeBlocks.register();
        NetherEntities.register();
        CinderPlains.register();
        NetherBiomesRegistry.register();
        NetherOres.register();
        NetherGlowstone.register();
        ObsidianPyramid.register();
        NetherStarterAnchor.register();
        BiomeModifications.create(id("nether_carvers"))
                .add(ModificationPhase.REPLACEMENTS, BiomeSelectors.tag(BiomeTags.IS_NETHER), context -> {
                    var generation = context.getGenerationSettings();
                    if (generation.removeCarver(Carvers.NETHER_CAVE)) {
                        generation.addCarver(Carvers.CAVE);
                        generation.addCarver(Carvers.CAVE_EXTRA_UNDERGROUND);
                        generation.addCarver(Carvers.CANYON);
                    }
                });
        ServerLifecycleEvents.SERVER_STARTED.register(NetherSpawn::setWorldSpawn);
        GameRuleEvents.changeCallback(START_IN_NETHER).register((enabled, server) -> {
            if (enabled) {
                NetherSpawn.setWorldSpawn(server);
            }
        });
    }
}
