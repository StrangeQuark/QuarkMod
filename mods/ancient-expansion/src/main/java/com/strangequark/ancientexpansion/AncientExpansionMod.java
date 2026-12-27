package com.strangequark.ancientexpansion;

import com.strangequark.ancientexpansion.block.ModBlocks;
import com.strangequark.ancientexpansion.enchantment.AncientEnchantmentLogic;
import com.strangequark.ancientexpansion.item.ModItems;
import com.strangequark.ancientexpansion.loot.AncientExpansionLootTables;
import com.strangequark.ancientexpansion.network.EchoProspectorPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AncientExpansionMod implements ModInitializer {
    public static final String MOD_ID = "quarkmod_ancient_expansion";
    public static final String REGISTRY_NAMESPACE = "quarkmod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(REGISTRY_NAMESPACE, path);
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.clientboundPlay().register(EchoProspectorPayload.ID, EchoProspectorPayload.CODEC);
        ModBlocks.registerModBlocks();
        ModItems.registerModItems();
        AncientExpansionLootTables.register();
        AncientEnchantmentLogic.register();
        LOGGER.info("QuarkMod Ancient Expansion init success");
    }
}
