package com.strangequark.vampirism.entity;

import com.strangequark.vampirism.VampirismMod;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.village.ReputationEventType;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class VampireEntity extends Zombie {
    public static final Identifier DEFAULT_SKIN = VampirismMod.id("textures/entity/vampire.png");
    private static final String SKIN_KEY = "Skin";
    private static final String SPAWN_AS_BAT_KEY = "SpawnAsBat";
    private static final String CONVERSION_TIME_KEY = "ConversionTime";
    private static final String CONVERSION_PLAYER_KEY = "ConversionPlayer";
    private static final float BAT_TRANSFORM_HEALTH_FRACTION = 0.2F;
    private static final float SPAWN_AS_BAT_CHANCE = 0.2F;
    private static final int PASSIVE_HEAL_INTERVAL_TICKS = 20;
    private static final float PASSIVE_HEAL_AMOUNT = 1.0F;
    private static final int BASE_CONVERSION_DELAY_TICKS = 3600;
    private static final int RANDOM_CONVERSION_DELAY_TICKS = 2401;
    private static final int DEFAULT_CONVERSION_TIME = -1;
    private static final int CONVERSION_BLOCK_SEARCH_RADIUS = 4;
    private static final int MAX_CONVERSION_SPEED_BLOCKS = 14;
    private static final EntityDataAccessor<String> SKIN =
            SynchedEntityData.defineId(VampireEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> CONVERTING =
            SynchedEntityData.defineId(VampireEntity.class, EntityDataSerializers.BOOLEAN);

    private boolean spawnAsBat;
    private int conversionTimer = DEFAULT_CONVERSION_TIME;
    @Nullable
    private UUID converter;

    public VampireEntity(EntityType<? extends VampireEntity> entityType, Level world) {
        super(entityType, world);
    }

    public Identifier getSkinTexture() {
        Identifier skin = Identifier.tryParse(this.getEntityData().get(SKIN));
        return skin == null ? DEFAULT_SKIN : skin;
    }

    public void setSkinTexture(Identifier skin) {
        this.getEntityData().set(SKIN, skin.toString());
    }

    @Override
    protected boolean convertsInWater() {
        return false;
    }

    @Override
    public boolean canBreakDoors() {
        return false;
    }

    @Override
    public void setCanBreakDoors(boolean canBreakDoors) {
        super.setCanBreakDoors(false);
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide() && this.isAlive() && this.isConverting()) {
            this.conversionTimer -= this.getConversionRate();
            if (this.conversionTimer <= 0) {
                this.finishConversion((ServerLevel) this.level());
            }
        }

        super.tick();
    }

    @Override
    protected void customServerAiStep(ServerLevel world) {
        super.customServerAiStep(world);

        if (this.isConverting()) {
            return;
        }

        if (this.spawnAsBat) {
            this.spawnAsBat = false;
            this.transformIntoBat(null);
            return;
        }

        if (this.shouldTransformIntoBat()) {
            this.transformIntoBat(this.getFleeThreat());
            return;
        }

        this.passiveHeal();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData entityData) {
        SpawnGroupData initializedData = super.finalizeSpawn(world, difficulty, spawnReason, entityData);
        if (spawnReason != EntitySpawnReason.CONVERSION && this.getRandom().nextFloat() < SPAWN_AS_BAT_CHANCE) {
            this.spawnAsBat = true;
        }
        return initializedData;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SKIN, DEFAULT_SKIN.toString());
        builder.define(CONVERTING, false);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput view) {
        super.addAdditionalSaveData(view);
        view.putString(SKIN_KEY, this.getSkinTexture().toString());
        view.putBoolean(SPAWN_AS_BAT_KEY, this.spawnAsBat);
        view.putInt(CONVERSION_TIME_KEY, this.isConverting() ? this.conversionTimer : DEFAULT_CONVERSION_TIME);
        view.storeNullable(CONVERSION_PLAYER_KEY, UUIDUtil.CODEC, this.converter);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput view) {
        super.readAdditionalSaveData(view);
        Identifier skin = Identifier.tryParse(view.getStringOr(SKIN_KEY, DEFAULT_SKIN.toString()));
        this.setSkinTexture(skin == null ? DEFAULT_SKIN : skin);
        this.spawnAsBat = view.getBooleanOr(SPAWN_AS_BAT_KEY, false);

        int conversionTime = view.getIntOr(CONVERSION_TIME_KEY, DEFAULT_CONVERSION_TIME);
        if (conversionTime != DEFAULT_CONVERSION_TIME) {
            UUID conversionPlayer = view.read(CONVERSION_PLAYER_KEY, UUIDUtil.CODEC).orElse(null);
            this.setConverting(conversionPlayer, conversionTime);
        } else {
            this.getEntityData().set(CONVERTING, false);
            this.conversionTimer = DEFAULT_CONVERSION_TIME;
            this.converter = null;
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);
        if (!itemStack.is(Items.GOLDEN_APPLE)) {
            return super.mobInteract(player, hand);
        }

        if (!this.hasEffect(MobEffects.WEAKNESS)) {
            return InteractionResult.CONSUME;
        }

        itemStack.consume(1, player);
        if (!this.level().isClientSide()) {
            this.setConverting(player.getUUID(), this.random.nextInt(RANDOM_CONVERSION_DELAY_TICKS) + BASE_CONVERSION_DELAY_TICKS);
        }

        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public boolean convertVillagerToZombieVillager(ServerLevel world, Villager villager) {
        return false;
    }

    public boolean isConverting() {
        return this.getEntityData().get(CONVERTING);
    }

    private void setConverting(@Nullable UUID uuid, int delay) {
        this.converter = uuid;
        this.conversionTimer = delay;
        this.spawnAsBat = false;
        this.getEntityData().set(CONVERTING, true);
        this.removeEffect(MobEffects.WEAKNESS);
        this.addEffect(new MobEffectInstance(MobEffects.STRENGTH, delay, Math.min(this.level().getDifficulty().getId() - 1, 0)));
        this.level().broadcastEntityEvent(this, EntityEvent.ZOMBIE_CONVERTING);
    }

    @Override
    public void handleEntityEvent(byte status) {
        if (status == EntityEvent.ZOMBIE_CONVERTING) {
            if (!this.isSilent()) {
                this.level()
                        .playLocalSound(
                                this.getX(),
                                this.getEyeY(),
                                this.getZ(),
                                SoundEvents.ZOMBIE_VILLAGER_CURE,
                                this.getSoundSource(),
                                1.0F + this.random.nextFloat(),
                                this.random.nextFloat() * 0.7F + 0.3F,
                                false
                        );
            }
        } else {
            super.handleEntityEvent(status);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return !this.isConverting() && super.removeWhenFarAway(distanceSquared);
    }

    private boolean shouldTransformIntoBat() {
        if (!this.isAlive() || this.getHealth() > this.getMaxHealth() * BAT_TRANSFORM_HEALTH_FRACTION) {
            return false;
        }

        return this.getTarget() != null || this.getLastHurtByMob() != null || this.getLastAttacker() != null;
    }

    private void passiveHeal() {
        if (this.tickCount % PASSIVE_HEAL_INTERVAL_TICKS == 0 && this.isAlive() && this.getHealth() < this.getMaxHealth()) {
            this.setHealth(Math.min(this.getMaxHealth(), this.getHealth() + PASSIVE_HEAL_AMOUNT));
        }
    }

    private LivingEntity getFleeThreat() {
        LivingEntity threat = this.getTarget();
        if (threat == null) {
            threat = this.getLastHurtByMob();
        }
        if (threat == null) {
            threat = this.getLastAttacker();
        }
        return threat;
    }

    private void transformIntoBat(LivingEntity threat) {
        final LivingEntity fleeThreat = threat;
        float remainingHealth = this.getHealth();
        ConversionParams context = ConversionParams.single(this, false, true);
        this.convertTo(ModEntities.VAMPIRIC_BAT, context, EntitySpawnReason.CONVERSION, bat -> {
            bat.setHealth(Math.max(1.0F, Math.min(bat.getMaxHealth(), remainingHealth)));
            bat.setResting(false);
            if (fleeThreat != null) {
                bat.startFleeingFrom(fleeThreat);
            }
        });
    }

    private void finishConversion(ServerLevel world) {
        this.convertTo(EntityTypes.VILLAGER, ConversionParams.single(this, false, false), EntitySpawnReason.CONVERSION, villager -> {
            for (EquipmentSlot equipmentSlot : this.dropPreservedEquipment(
                    world,
                    stack -> !EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)
            )) {
                SlotAccess stackReference = villager.getSlot(equipmentSlot.getIndex() + 300);
                stackReference.set(this.getItemBySlot(equipmentSlot));
            }

            villager.finalizeSpawn(world, world.getCurrentDifficultyAt(villager.blockPosition()), EntitySpawnReason.CONVERSION, null);
            villager.refreshBrain(world);
            if (this.converter != null) {
                Player player = world.getPlayerByUUID(this.converter);
                if (player instanceof ServerPlayer) {
                    world.onReputationEvent(ReputationEventType.ZOMBIE_VILLAGER_CURED, player, villager);
                }
            }

            villager.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0));
            if (!this.isSilent()) {
                world.levelEvent(null, LevelEvent.SOUND_ZOMBIE_CONVERTED, this.blockPosition(), 0);
            }
        });
    }

    private int getConversionRate() {
        int rate = 1;
        if (this.random.nextFloat() < 0.01F) {
            int checkedBlocks = 0;
            BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();

            for (int x = (int) this.getX() - CONVERSION_BLOCK_SEARCH_RADIUS;
                 x < (int) this.getX() + CONVERSION_BLOCK_SEARCH_RADIUS && checkedBlocks < MAX_CONVERSION_SPEED_BLOCKS;
                 x++) {
                for (int y = (int) this.getY() - CONVERSION_BLOCK_SEARCH_RADIUS;
                     y < (int) this.getY() + CONVERSION_BLOCK_SEARCH_RADIUS && checkedBlocks < MAX_CONVERSION_SPEED_BLOCKS;
                     y++) {
                    for (int z = (int) this.getZ() - CONVERSION_BLOCK_SEARCH_RADIUS;
                         z < (int) this.getZ() + CONVERSION_BLOCK_SEARCH_RADIUS && checkedBlocks < MAX_CONVERSION_SPEED_BLOCKS;
                         z++) {
                        BlockState blockState = this.level().getBlockState(mutable.set(x, y, z));
                        if (blockState.is(Blocks.IRON_BARS) || blockState.getBlock() instanceof BedBlock) {
                            if (this.random.nextFloat() < 0.3F) {
                                rate++;
                            }

                            checkedBlocks++;
                        }
                    }
                }
            }
        }

        return rate;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ZOMBIE_VILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ZOMBIE_VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ZOMBIE_VILLAGER_DEATH;
    }
}
