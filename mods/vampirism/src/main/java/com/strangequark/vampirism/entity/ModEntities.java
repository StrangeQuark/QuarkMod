package com.strangequark.vampirism.entity;

import com.strangequark.vampirism.VampirismMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;

public final class ModEntities {
    private static final double VAMPIRE_MAX_HEALTH = 40.0D;
    private static final double VAMPIRE_MOVEMENT_SPEED = 0.45D;
    private static final double VAMPIRE_ATTACK_DAMAGE = 9.0D;

    public static final EntityType<VampireEntity> VAMPIRE = registerVampire();
    public static final EntityType<VampiricBatEntity> VAMPIRIC_BAT = registerVampiricBat();

    private ModEntities() {
    }

    public static void registerModEntities() {
        FabricDefaultAttributeRegistry.register(VAMPIRE, createVampireAttributes());
        FabricDefaultAttributeRegistry.register(VAMPIRIC_BAT, createVampiricBatAttributes());
    }

    private static AttributeSupplier.Builder createVampireAttributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, VAMPIRE_MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, VAMPIRE_MOVEMENT_SPEED)
                .add(Attributes.ATTACK_DAMAGE, VAMPIRE_ATTACK_DAMAGE);
    }

    private static AttributeSupplier.Builder createVampiricBatAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, VAMPIRE_MAX_HEALTH);
    }

    private static EntityType<VampireEntity> registerVampire() {
        Identifier id = VampirismMod.id("vampire");
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id);
        EntityType<VampireEntity> type = EntityType.Builder
                .of(VampireEntity::new, MobCategory.MONSTER)
                .sized(0.6F, 1.95F)
                .eyeHeight(1.74F)
                .clientTrackingRange(8)
                .build(key);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type);
    }

    private static EntityType<VampiricBatEntity> registerVampiricBat() {
        Identifier id = VampirismMod.id("vampiric_bat");
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id);
        EntityType<VampiricBatEntity> type = EntityType.Builder
                .of(VampiricBatEntity::new, MobCategory.MONSTER)
                .sized(0.75F, 0.75F)
                .eyeHeight(0.375F)
                .clientTrackingRange(8)
                .build(key);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type);
    }
}
