package com.strangequark.lootexpansion.grappling.entity;

import com.strangequark.lootexpansion.LootExpansionMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    public static final EntityType<GrapplingHookEntity> GRAPPLING_HOOK = registerGrapplingHook();

    private ModEntities() {
    }

    public static void registerModEntities() {
    }

    private static EntityType<GrapplingHookEntity> registerGrapplingHook() {
        Identifier id = LootExpansionMod.id("grappling_hook");
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id);
        EntityType<GrapplingHookEntity> type = EntityType.Builder
                .<GrapplingHookEntity>of(GrapplingHookEntity::new, MobCategory.MISC)
                .sized(0.25F, 0.25F)
                .clientTrackingRange(8)
                .updateInterval(2)
                .build(key);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type);
    }
}
