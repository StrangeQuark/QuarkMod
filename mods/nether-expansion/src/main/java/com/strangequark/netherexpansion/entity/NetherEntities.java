package com.strangequark.netherexpansion.entity;

import com.strangequark.netherexpansion.NetherExpansionMod;
import com.strangequark.netherexpansion.block.NetherBlocks;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.Heightmap;

public final class NetherEntities {
    private static final SpawnPlacementType NETHER_COW_GROUND = new SpawnPlacementType() {
        @Override
        public boolean isSpawnPositionOk(LevelReader level, BlockPos pos, EntityType<?> type) {
            return SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(level, pos, type);
        }

        @Override
        public BlockPos adjustSpawnPosition(LevelReader level, BlockPos pos) {
            // A worldgen heightmap can return the grass block itself.
            if (level.getBlockState(pos).is(NetherBlocks.CINDER_GRASS)) {
                return pos.above();
            }
            return SpawnPlacementTypes.ON_GROUND.adjustSpawnPosition(level, pos);
        }
    };
    private static final ResourceKey<EntityType<?>> NETHER_COW_KEY = ResourceKey.create(Registries.ENTITY_TYPE, NetherExpansionMod.id("nether_cow"));
    public static final EntityType<NetherCow> NETHER_COW = Registry.register(BuiltInRegistries.ENTITY_TYPE, NETHER_COW_KEY,
            EntityType.Builder.of(NetherCow::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.4F)
                    .eyeHeight(1.3F)
                    .clientTrackingRange(10)
                    .build(NETHER_COW_KEY));

    private NetherEntities() {
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(NETHER_COW, Cow.createAttributes());
        SpawnPlacements.register(NETHER_COW, NETHER_COW_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> level.getBlockState(pos.below()).is(NetherBlocks.CINDER_GRASS));

        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, NetherExpansionMod.id("nether_cow_spawn_egg"));
        Item egg = Registry.register(BuiltInRegistries.ITEM, eggKey, new SpawnEggItem(new Item.Properties().setId(eggKey).spawns(NETHER_COW)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> entries.accept(egg));
    }
}
