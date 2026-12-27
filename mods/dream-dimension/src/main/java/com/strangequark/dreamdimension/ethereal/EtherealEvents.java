package com.strangequark.dreamdimension.ethereal;

import com.strangequark.dreamdimension.DreamDimensionMod;
import com.strangequark.dreamdimension.block.ModBlocks;
import com.strangequark.dreamdimension.item.ModItems;
import com.strangequark.dreamdimension.world.DreamDimensionEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;

public final class EtherealEvents {
    private static final String ETHEREAL_MOB_TAG = "quarkmod.ethereal";
    private static final String ETHEREAL_ROLL_TAG = "quarkmod.ethereal_checked";
    private static final String ETHEREAL_PROJECTILE_TAG = "quarkmod.ethereal_projectile";
    private static final String ETHEREAL_NBT_KEY = "quarkmod_ethereal";
    private static final String ETHEREAL_BASE_TYPE_NBT_KEY = "quarkmod_ethereal_base_type";
    private static final String ETHEREAL_VARIANT_NBT_KEY = "quarkmod_ethereal_variant";
    private static final String ETHEREAL_NAME_PREFIX = "Ethereal ";
    private static final double ETHEREAL_SPAWN_CHANCE = 0.08D;
    private static final int ETHEREAL_AURA_INTERVAL_TICKS = 60;
    private static final float ETHEREAL_SKELETON_BOW_DROP_CHANCE = 0.125F;
    private static final float ETHEREAL_SKELETON_ARROW_DROP_CHANCE = 0.55F;
    private static final double ETHEREAL_AURA_RANGE_SQUARED = 64.0D;
    private static final Identifier ETHEREAL_HEALTH_MODIFIER = DreamDimensionMod.id("ethereal_health");
    private static final Identifier ETHEREAL_SPEED_MODIFIER = DreamDimensionMod.id("ethereal_speed");
    private static final Identifier ETHEREAL_DAMAGE_MODIFIER = DreamDimensionMod.id("ethereal_damage");
    private static final Identifier ETHEREAL_FOLLOW_RANGE_MODIFIER = DreamDimensionMod.id("ethereal_follow_range");
    private static final Identifier ETHEREAL_SCALE_MODIFIER = DreamDimensionMod.id("ethereal_scale");

    private EtherealEvents() {
    }

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register(EtherealEvents::maybeMarkDreamMob);
        ServerLivingEntityEvents.MOB_CONVERSION.register((previous, converted, conversionContext) -> {
            if (isEtherealEntity(previous)) {
                converted.addTag(ETHEREAL_MOB_TAG);
                converted.addTag(ETHEREAL_ROLL_TAG);
                setupEtherealMob(converted);
                return;
            }
            maybeMarkDreamMob(converted, converted.level());
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(EtherealEvents::allowEtherealDamage);
        ServerLivingEntityEvents.AFTER_DAMAGE.register(EtherealEvents::applyEtherealOnHit);
        ServerLivingEntityEvents.AFTER_DEATH.register(EtherealEvents::dropEtherealSkeletonLoot);
        ServerTickEvents.END_LEVEL_TICK.register(EtherealEvents::tickEtherealAuras);
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (player.isCreative()) {
                return true;
            }

            ItemStack tool = player.getMainHandItem();
            return canBreakEtherealBlock(state, tool);
        });
    }

    public static boolean isEtherealDamageSource(DamageSource source) {
        return isEtherealEntity(source.getEntity()) || isEtherealEntity(source.getDirectEntity()) || isEtherealProjectile(source.getDirectEntity());
    }

    public static void markEtherealProjectile(Entity projectile) {
        if (projectile == null) {
            return;
        }

        projectile.addTag(ETHEREAL_PROJECTILE_TAG);
        CustomData existingData = projectile.get(DataComponents.CUSTOM_DATA);
        CompoundTag nbt = existingData == null ? new CompoundTag() : existingData.copyTag();
        nbt.putBoolean(ETHEREAL_NBT_KEY, true);
        projectile.setComponent(DataComponents.CUSTOM_DATA, CustomData.of(nbt));
    }

    public static boolean isEtherealEntity(Entity entity) {
        if (!(entity instanceof LivingEntity)) {
            return false;
        }

        if (entity instanceof EtherealEntityAccess access && access.quarkmod$isEtherealVariant()) {
            return true;
        }

        if (entity.entityTags().contains(ETHEREAL_MOB_TAG)) {
            return true;
        }

        CustomData customData = entity.get(DataComponents.CUSTOM_DATA);
        if (customData != null && customData.copyTag().getBooleanOr(ETHEREAL_NBT_KEY, false)) {
            return true;
        }

        Component customName = entity.getCustomName();
        return customName != null && customName.getString().startsWith(ETHEREAL_NAME_PREFIX);
    }

    private static boolean isEtherealProjectile(Entity entity) {
        if (entity == null) {
            return false;
        }

        if (entity.entityTags().contains(ETHEREAL_PROJECTILE_TAG)) {
            return true;
        }

        CustomData customData = entity.get(DataComponents.CUSTOM_DATA);
        return customData != null && customData.copyTag().getBooleanOr(ETHEREAL_NBT_KEY, false);
    }

    private static void maybeMarkDreamMob(Entity entity, Level world) {
        if (!isDreamWorld(world) || !(entity instanceof Mob mob) || entity instanceof Villager) {
            return;
        }

        if (isEtherealEntity(mob)) {
            setupEtherealMob(mob);
            return;
        }

        if (mob.entityTags().contains(ETHEREAL_ROLL_TAG)) {
            return;
        }

        mob.addTag(ETHEREAL_ROLL_TAG);
        if (mob.getRandom().nextDouble() >= ETHEREAL_SPAWN_CHANCE) {
            return;
        }

        mob.addTag(ETHEREAL_MOB_TAG);
        setupEtherealMob(mob);
    }

    private static void setupEtherealMob(Mob mob) {
        boolean gainedHealth = addModifierIfMissing(
                mob,
                Attributes.MAX_HEALTH,
                ETHEREAL_HEALTH_MODIFIER,
                0.75D
        );
        addModifierIfMissing(mob, Attributes.MOVEMENT_SPEED, ETHEREAL_SPEED_MODIFIER, 0.15D);
        addModifierIfMissing(mob, Attributes.ATTACK_DAMAGE, ETHEREAL_DAMAGE_MODIFIER, 0.35D);
        addModifierIfMissing(mob, Attributes.FOLLOW_RANGE, ETHEREAL_FOLLOW_RANGE_MODIFIER, 0.35D);
        boolean gainedScale = addModifierIfMissing(mob, Attributes.SCALE, ETHEREAL_SCALE_MODIFIER, 0.12D);

        if (gainedHealth) {
            mob.setHealth(mob.getMaxHealth());
        }

        if (gainedScale) {
            mob.refreshDimensions();
        }

        applyEtherealNbtData(mob);
        if (mob instanceof EtherealEntityAccess access) {
            access.quarkmod$setEtherealVariant(true);
        }
        mob.removeEffect(MobEffects.GLOWING);
        mob.setGlowingTag(false);
        if (mob.getCustomName() == null) {
            mob.setCustomName(Component.literal(ETHEREAL_NAME_PREFIX).append(mob.getType().getDescription()));
            mob.setCustomNameVisible(false);
        }
    }

    private static void applyEtherealNbtData(Mob mob) {
        CustomData existingData = mob.get(DataComponents.CUSTOM_DATA);
        CompoundTag nbt = existingData == null ? new CompoundTag() : existingData.copyTag();
        nbt.putBoolean(ETHEREAL_NBT_KEY, true);
        nbt.putString(ETHEREAL_BASE_TYPE_NBT_KEY, EntityType.getKey(mob.getType()).toString());
        nbt.putInt(ETHEREAL_VARIANT_NBT_KEY, Math.floorMod(mob.getUUID().hashCode(), 4));
        mob.setComponent(DataComponents.CUSTOM_DATA, CustomData.of(nbt));
    }

    private static boolean addModifierIfMissing(
            Mob mob,
            Holder<Attribute> attribute,
            Identifier id,
            double value
    ) {
        AttributeInstance attributeInstance = mob.getAttribute(attribute);
        if (attributeInstance == null || attributeInstance.hasModifier(id)) {
            return false;
        }

        attributeInstance.addPermanentModifier(new AttributeModifier(
                id,
                value,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        ));
        return true;
    }

    private static boolean allowEtherealDamage(LivingEntity entity, DamageSource source, float amount) {
        if (!isEtherealEntity(entity)) {
            return true;
        }

        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return true;
        }

        if (isEtherealProjectile(source.getDirectEntity())) {
            return true;
        }

        ItemStack weapon = source.getWeaponItem();
        return ModItems.isEtherealWeaponOrTool(weapon);
    }

    private static void applyEtherealOnHit(
            LivingEntity entity,
            DamageSource source,
            float baseDamageTaken,
            float damageTaken,
            boolean blocked
    ) {
        if (blocked || !isEtherealDamageSource(source) || isEtherealEntity(entity)) {
            return;
        }

        Entity attacker = source.getEntity();
        entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, true, true), attacker);
        entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, 1, false, true, true), attacker);
    }

    private static void dropEtherealSkeletonLoot(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof AbstractSkeleton skeleton) || !isEtherealEntity(entity) || !(entity.level() instanceof ServerLevel world)) {
            return;
        }

        if (skeleton.getRandom().nextFloat() < ETHEREAL_SKELETON_BOW_DROP_CHANCE) {
            ItemStack bow = new ItemStack(ModItems.ETHEREAL_BOW);
            bow.setDamageValue(skeleton.getRandom().nextIntBetweenInclusive(0, bow.getMaxDamage() / 2));
            skeleton.spawnAtLocation(world, bow);
        }

        if (skeleton.getRandom().nextFloat() < ETHEREAL_SKELETON_ARROW_DROP_CHANCE) {
            skeleton.spawnAtLocation(world, new ItemStack(ModItems.ETHEREAL_ARROW, skeleton.getRandom().nextIntBetweenInclusive(2, 6)));
        }
    }

    private static void tickEtherealAuras(ServerLevel world) {
        if (!isDreamWorld(world) || world.getGameTime() % ETHEREAL_AURA_INTERVAL_TICKS != 0L) {
            return;
        }

        for (Mob mob : world.getEntities(
                EntityTypeTest.forClass(Mob.class),
                mob -> mob.isAlive() && isEtherealEntity(mob)
        )) {
            LivingEntity target = mob.getTarget();
            if (target == null
                    || !target.isAlive()
                    || isEtherealEntity(target)
                    || mob.distanceToSqr(target) > ETHEREAL_AURA_RANGE_SQUARED) {
                continue;
            }

            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0, false, true, true), mob);
            target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30, 0, false, true, true), mob);
            world.sendParticles(
                    ParticleTypes.END_ROD,
                    target.getX(),
                    target.getY() + target.getBbHeight() * 0.5D,
                    target.getZ(),
                    14,
                    0.35D,
                    0.45D,
                    0.35D,
                    0.015D
            );
            mob.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F, 1.5F);
        }
    }

    private static boolean canBreakEtherealBlock(BlockState state, ItemStack tool) {
        if (state.is(ModBlocks.ETHEREAL_PICKAXE_MINEABLE) && !ModItems.isEtherealPickaxe(tool)) {
            return false;
        }
        return !state.is(ModBlocks.ETHEREAL_AXE_MINEABLE) || ModItems.isEtherealAxe(tool);
    }

    private static boolean isDreamWorld(Level world) {
        return world instanceof ServerLevel && world.dimension().equals(DreamDimensionEvents.DREAM_WORLD);
    }
}
