package com.strangequark.ancientexpansion.enchantment;

import com.strangequark.ancientexpansion.item.ModItems;
import com.strangequark.ancientexpansion.network.EchoProspectorPayload;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;

public final class AncientEnchantmentLogic {
    private static final int ECHO_HORIZONTAL_RADIUS = 20;
    private static final int ECHO_VERTICAL_RADIUS = 20;
    private static final int ECHO_COOLDOWN_TICKS = 20 * 30;
    private static final int ECHO_MARKER_LIFETIME_TICKS = 20 * 12;
    private static final int ECHO_MARKER_LIMIT = 256;
    private static final int END_PORTAL_CLEANUP_RADIUS = 5;
    private static final int END_PORTAL_CLEANUP_LIMIT = 64;
    private static final String ECHO_MARKER_TAG = "quarkmod_ancient_expansion_echo_marker";
    private static final float RELIC_EFFICIENCY_SPEED_PER_BLOCK = 0.75F;
    private static final int RELIC_EFFICIENCY_MAX_STREAK = 4096;
    private static final String WARBOUND_KILL_PROGRESS_KEY = "quarkmod_warbound_kill_progress";
    private static final String WARBOUND_CHARGES_KEY = "quarkmod_warbound_charges";
    private static final int WARBOUND_KILLS_PER_CHARGE = 100;
    private static final int WARBOUND_MAX_CHARGES = 10;
    private static final int WARBOUND_PULSE_COOLDOWN_TICKS = 20 * 5;
    private static final float ANCIENT_SWORD_BASE_ATTACK_DAMAGE_MODIFIER = 3.0F;
    private static final float ANCIENT_SWORD_ATTACK_SPEED_MODIFIER = -2.4F;
    private static final float WARBOUND_ATTACK_DAMAGE_PER_CHARGE = 1.0F;
    private static final float WARBOUND_PULSE_DAMAGE = 10.0F;
    private static final double WARBOUND_PULSE_RADIUS = 4.5D;
    private static final float SOUL_SIPHON_HEAL_AMOUNT = 4.0F;
    private static final float TROPHY_RITE_HEAD_DROP_CHANCE = 0.2F;
    private static final Set<ResourceKey<Enchantment>> ANCIENT_PICKAXE_ONLY_ENCHANTMENTS = Set.of(
            ModEnchantments.RELIC_EFFICIENCY,
            ModEnchantments.ECHO_PROSPECTOR,
            ModEnchantments.WORLDBREAKER
    );
    private static final Set<ResourceKey<Enchantment>> ANCIENT_SWORD_ONLY_ENCHANTMENTS = Set.of(
            ModEnchantments.WARBOUND,
            ModEnchantments.SOUL_SIPHON,
            ModEnchantments.TROPHY_RITE
    );
    private static final Set<Block> WORLDBREAKER_EXCLUDED_BLOCKS = Set.of(
            Blocks.AIR,
            Blocks.CAVE_AIR,
            Blocks.VOID_AIR,
            Blocks.WATER,
            Blocks.LAVA,
            Blocks.BUBBLE_COLUMN,
            Blocks.FIRE,
            Blocks.SOUL_FIRE,
            Blocks.PISTON_HEAD,
            Blocks.MOVING_PISTON,
            Blocks.NETHER_PORTAL,
            Blocks.END_PORTAL,
            Blocks.END_GATEWAY,
            Blocks.BARRIER,
            Blocks.LIGHT,
            Blocks.STRUCTURE_VOID,
            Blocks.COMMAND_BLOCK,
            Blocks.REPEATING_COMMAND_BLOCK,
            Blocks.CHAIN_COMMAND_BLOCK,
            Blocks.STRUCTURE_BLOCK,
            Blocks.JIGSAW,
            Blocks.TEST_BLOCK,
            Blocks.TEST_INSTANCE_BLOCK
    );
    private static final Set<Block> EXPLICIT_VALUABLE_BLOCKS = Set.of(
            Blocks.ANCIENT_DEBRIS,
            Blocks.RAW_COPPER_BLOCK,
            Blocks.RAW_IRON_BLOCK,
            Blocks.RAW_GOLD_BLOCK,
            Blocks.COPPER_BLOCK.weathering().unaffected(),
            Blocks.IRON_BLOCK,
            Blocks.GOLD_BLOCK,
            Blocks.DIAMOND_BLOCK,
            Blocks.EMERALD_BLOCK,
            Blocks.LAPIS_BLOCK,
            Blocks.REDSTONE_BLOCK,
            Blocks.NETHERITE_BLOCK,
            Blocks.AMETHYST_BLOCK,
            Blocks.BUDDING_AMETHYST,
            Blocks.SPAWNER,
            Blocks.TRIAL_SPAWNER,
            Blocks.VAULT
    );
    private static final List<BlockPos> ECHO_SCAN_OFFSETS = createEchoScanOffsets();
    private static final ConcurrentMap<UUID, MiningStreak> RELIC_EFFICIENCY_STREAKS = new ConcurrentHashMap<>();

    private AncientEnchantmentLogic() {
    }

    public static void register() {
        PlayerBlockBreakEvents.AFTER.register(AncientEnchantmentLogic::afterBlockBreak);
        ServerLivingEntityEvents.AFTER_DEATH.register(AncientEnchantmentLogic::afterEntityDeath);
        ServerTickEvents.END_LEVEL_TICK.register(AncientEnchantmentLogic::clearExpiredEchoMarkers);
    }

    public static boolean hasEnchantment(ItemStack stack, ResourceKey<Enchantment> enchantment) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (isAncientPickaxeOnlyEnchantment(enchantment) && !ModItems.isAncientPickaxe(stack)) {
            return false;
        }
        if (isAncientSwordOnlyEnchantment(enchantment) && !ModItems.isAncientSword(stack)) {
            return false;
        }

        return EnchantmentHelper.getEnchantmentsForCrafting(stack)
                .keySet()
                .stream()
                .map(Holder::unwrapKey)
                .flatMap(Optional::stream)
                .anyMatch(enchantment::equals);
    }

    public static boolean hasInvalidAncientEnchantments(ItemStack stack) {
        if (stack == null
                || stack.isEmpty()
                || stack.is(net.minecraft.world.item.Items.ENCHANTED_BOOK)) {
            return false;
        }

        if (ModItems.isAncientSword(stack)) {
            return EnchantmentHelper.getEnchantmentsForCrafting(stack)
                    .keySet()
                    .stream()
                    .map(Holder::unwrapKey)
                    .anyMatch(key -> key.filter(ANCIENT_SWORD_ONLY_ENCHANTMENTS::contains).isEmpty());
        }

        if (ModItems.isAncientPickaxe(stack)) {
            return EnchantmentHelper.getEnchantmentsForCrafting(stack)
                    .keySet()
                    .stream()
                    .anyMatch(AncientEnchantmentLogic::isAncientSwordOnlyEnchantment);
        }

        return EnchantmentHelper.getEnchantmentsForCrafting(stack)
                .keySet()
                .stream()
                .anyMatch(AncientEnchantmentLogic::isAncientItemOnlyEnchantment);
    }

    public static boolean isAncientPickaxeOnlyEnchantment(ResourceKey<Enchantment> enchantment) {
        return ANCIENT_PICKAXE_ONLY_ENCHANTMENTS.contains(enchantment);
    }

    public static boolean isAncientSwordOnlyEnchantment(ResourceKey<Enchantment> enchantment) {
        return ANCIENT_SWORD_ONLY_ENCHANTMENTS.contains(enchantment);
    }

    private static boolean isAncientPickaxeOnlyEnchantment(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey()
                .filter(ANCIENT_PICKAXE_ONLY_ENCHANTMENTS::contains)
                .isPresent();
    }

    private static boolean isAncientSwordOnlyEnchantment(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey()
                .filter(ANCIENT_SWORD_ONLY_ENCHANTMENTS::contains)
                .isPresent();
    }

    private static boolean isAncientItemOnlyEnchantment(Holder<Enchantment> enchantment) {
        return isAncientPickaxeOnlyEnchantment(enchantment) || isAncientSwordOnlyEnchantment(enchantment);
    }

    public static boolean releaseWarboundPulse(ServerLevel world, ServerPlayer player, ItemStack stack) {
        if (!ModItems.isAncientSword(stack) || !hasEnchantment(stack, ModEnchantments.WARBOUND)) {
            return false;
        }

        int charges = warboundCharges(stack);
        if (charges <= 0) {
            return false;
        }
        if (player.getCooldowns().isOnCooldown(stack)) {
            return true;
        }

        setWarboundCharges(stack, charges - 1);
        syncWarboundAttributes(stack);
        player.getCooldowns().addCooldown(stack, WARBOUND_PULSE_COOLDOWN_TICKS);

        DamageSource damageSource = player.damageSources().playerAttack(player);
        AABB box = player.getBoundingBox().inflate(WARBOUND_PULSE_RADIUS);
        for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class, box, target -> isWarboundPulseTarget(player, target))) {
            Vec3 knockback = target.position().subtract(player.position());
            if (target.hurtServer(world, damageSource, WARBOUND_PULSE_DAMAGE)) {
                target.knockback(0.8D, -knockback.x, -knockback.z, damageSource, WARBOUND_PULSE_DAMAGE);
            }
        }

        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.65F);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.35F, 1.4F);
        world.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX(), player.getY(0.5D), player.getZ(), 8, 1.8D, 0.2D, 1.8D, 0.0D);
        world.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY(0.5D), player.getZ(), 48, 2.2D, 0.7D, 2.2D, 0.08D);
        return true;
    }

    public static void syncWarboundAttributes(ItemStack stack) {
        if (!ModItems.isAncientSword(stack)) {
            return;
        }

        int charges = hasEnchantment(stack, ModEnchantments.WARBOUND) ? warboundCharges(stack) : 0;
        ItemAttributeModifiers attributes = ancientSwordAttributes(charges);
        if (!attributes.equals(stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY))) {
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes);
        }
    }

    public static boolean isWarboundBarVisible(ItemStack stack) {
        return ModItems.isAncientSword(stack) && hasEnchantment(stack, ModEnchantments.WARBOUND);
    }

    public static int warboundItemBarStep(ItemStack stack) {
        if (warboundCharges(stack) >= WARBOUND_MAX_CHARGES) {
            return 13;
        }
        return Math.clamp(Math.round((float) warboundKillProgress(stack) * 13.0F / WARBOUND_KILLS_PER_CHARGE), 1, 13);
    }

    public static int warboundItemBarColor(ItemStack stack) {
        float chargeRatio = (float) warboundCharges(stack) / WARBOUND_MAX_CHARGES;
        return Mth.hsvToRgb(0.58F + chargeRatio * 0.22F, 0.85F, 1.0F);
    }

    public static void appendWarboundTooltip(ItemStack stack, Consumer<Component> textConsumer) {
        if (!ModItems.isAncientSword(stack) || !hasEnchantment(stack, ModEnchantments.WARBOUND)) {
            return;
        }

        textConsumer.accept(Component.translatable(
                "tooltip.quarkmod.warbound_charges",
                warboundCharges(stack),
                WARBOUND_MAX_CHARGES
        ).withStyle(ChatFormatting.DARK_AQUA));
        if (warboundCharges(stack) < WARBOUND_MAX_CHARGES) {
            textConsumer.accept(Component.translatable(
                    "tooltip.quarkmod.warbound_progress",
                    warboundKillProgress(stack),
                    WARBOUND_KILLS_PER_CHARGE
            ).withStyle(ChatFormatting.GRAY));
        }
    }

    public static boolean canWorldbreak(Player player, BlockState state) {
        return player != null
                && state != null
                && ModItems.isAncientPickaxe(player.getMainHandItem())
                && hasEnchantment(player.getMainHandItem(), ModEnchantments.WORLDBREAKER)
                && !WORLDBREAKER_EXCLUDED_BLOCKS.contains(state.getBlock());
    }

    public static float worldbreakerMiningDelta(BlockState state, Player player) {
        float hardness = worldbreakerHardness(state);
        return player.getDestroySpeed(state) / hardness / 30.0F;
    }

    public static float relicEfficiencyBonus(Player player, BlockState state) {
        ItemStack stack = player.getMainHandItem();
        if (!ModItems.isAncientPickaxe(stack) || !hasEnchantment(stack, ModEnchantments.RELIC_EFFICIENCY)) {
            return 0.0F;
        }

        MiningStreak streak = RELIC_EFFICIENCY_STREAKS.get(player.getUUID());
        Identifier blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (streak == null || !streak.blockId().equals(blockId)) {
            return 0.0F;
        }

        int cappedStreak = Math.min(streak.count(), RELIC_EFFICIENCY_MAX_STREAK);
        return cappedStreak * RELIC_EFFICIENCY_SPEED_PER_BLOCK;
    }

    public static boolean emitEchoProspectorPulse(ServerLevel world, ServerPlayer player, ItemStack stack) {
        if (!ModItems.isAncientPickaxe(stack) || !hasEnchantment(stack, ModEnchantments.ECHO_PROSPECTOR)) {
            return false;
        }
        if (player.getCooldowns().isOnCooldown(stack)) {
            return true;
        }

        List<BlockPos> markers = new ArrayList<>(ECHO_MARKER_LIMIT);
        BlockPos center = player.blockPosition();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (BlockPos offset : ECHO_SCAN_OFFSETS) {
            if (markers.size() >= ECHO_MARKER_LIMIT) {
                break;
            }

            pos.set(center.getX() + offset.getX(), center.getY() + offset.getY(), center.getZ() + offset.getZ());
            if (pos.getY() < world.getMinY() || pos.getY() > world.getMaxY() || !world.hasChunkAt(pos)) {
                continue;
            }

            BlockState state = world.getBlockState(pos);
            if (isValuableBlock(state)) {
                markers.add(pos.immutable());
            }
        }

        if (ServerPlayNetworking.canSend(player, EchoProspectorPayload.ID)) {
            ServerPlayNetworking.send(player, new EchoProspectorPayload(markers));
        }
        playSoundToPlayer(player, SoundEvents.SCULK_CLICKING, SoundSource.PLAYERS, 0.7F, 1.35F);
        playSoundToPlayer(player, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.35F, 0.65F);
        player.getCooldowns().addCooldown(stack, ECHO_COOLDOWN_TICKS);
        return true;
    }

    private static List<BlockPos> createEchoScanOffsets() {
        List<BlockPos> offsets = new ArrayList<>();
        long horizontalRadiusSquared = (long) ECHO_HORIZONTAL_RADIUS * ECHO_HORIZONTAL_RADIUS;
        long verticalRadiusSquared = (long) ECHO_VERTICAL_RADIUS * ECHO_VERTICAL_RADIUS;
        long ellipsoidLimit = horizontalRadiusSquared * verticalRadiusSquared;

        for (int y = -ECHO_VERTICAL_RADIUS; y <= ECHO_VERTICAL_RADIUS; y++) {
            for (int x = -ECHO_HORIZONTAL_RADIUS; x <= ECHO_HORIZONTAL_RADIUS; x++) {
                for (int z = -ECHO_HORIZONTAL_RADIUS; z <= ECHO_HORIZONTAL_RADIUS; z++) {
                    long horizontalDistanceSquared = (long) x * x + (long) z * z;
                    long verticalDistanceSquared = (long) y * y;
                    if (horizontalDistanceSquared * verticalRadiusSquared + verticalDistanceSquared * horizontalRadiusSquared <= ellipsoidLimit) {
                        offsets.add(new BlockPos(x, y, z));
                    }
                }
            }
        }

        offsets.sort(Comparator
                .comparingInt(AncientEnchantmentLogic::echoOffsetDistanceSquared)
                .thenComparingInt(offset -> offset.getY() < 0 ? 1 : 0));
        return List.copyOf(offsets);
    }

    private static int echoOffsetDistanceSquared(BlockPos offset) {
        return offset.getX() * offset.getX() + offset.getY() * offset.getY() + offset.getZ() * offset.getZ();
    }

    private static void afterEntityDeath(LivingEntity entity, DamageSource source) {
        if (!(entity.level() instanceof ServerLevel world) || !(source.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ItemStack stack = player.getMainHandItem();
        if (!ModItems.isAncientSword(stack)) {
            return;
        }

        if (hasEnchantment(stack, ModEnchantments.WARBOUND)) {
            addWarboundKill(world, player, stack);
        }
        if (hasEnchantment(stack, ModEnchantments.SOUL_SIPHON)) {
            player.heal(SOUL_SIPHON_HEAL_AMOUNT);
        }
        if (hasEnchantment(stack, ModEnchantments.TROPHY_RITE)) {
            dropTrophyRiteHead(world, entity);
        }
    }

    private static boolean isWarboundPulseTarget(ServerPlayer player, LivingEntity target) {
        return target != player
                && target.isAlive()
                && target.isAttackable()
                && !target.isSpectator()
                && !player.isAlliedTo(target);
    }

    private static void addWarboundKill(ServerLevel world, ServerPlayer player, ItemStack stack) {
        int charges = warboundCharges(stack);
        int progress = warboundKillProgress(stack);
        if (charges >= WARBOUND_MAX_CHARGES) {
            setWarboundData(stack, 0, WARBOUND_MAX_CHARGES);
            syncWarboundAttributes(stack);
            return;
        }

        progress++;
        if (progress >= WARBOUND_KILLS_PER_CHARGE) {
            progress = 0;
            charges++;
            playSoundToPlayer(player, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.8F, 0.7F + charges * 0.05F);
            world.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY(0.5D), player.getZ(), 36, 0.7D, 0.5D, 0.7D, 0.08D);
        }

        setWarboundData(stack, progress, charges);
        syncWarboundAttributes(stack);
    }

    private static void dropTrophyRiteHead(ServerLevel world, LivingEntity entity) {
        if (!world.getGameRules().get(GameRules.MOB_DROPS) || world.getRandom().nextFloat() >= TROPHY_RITE_HEAD_DROP_CHANCE) {
            return;
        }

        Item head = trophyHeadFor(entity.getType());
        if (head != null) {
            entity.spawnAtLocation(world, new ItemStack(head));
        }
    }

    @Nullable
    private static Item trophyHeadFor(EntityType<?> type) {
        if (type == EntityTypes.SKELETON) {
            return Items.SKELETON_SKULL;
        }
        if (type == EntityTypes.WITHER_SKELETON) {
            return Items.WITHER_SKELETON_SKULL;
        }
        if (type == EntityTypes.ZOMBIE) {
            return Items.ZOMBIE_HEAD;
        }
        if (type == EntityTypes.CREEPER) {
            return Items.CREEPER_HEAD;
        }
        if (type == EntityTypes.PIGLIN) {
            return Items.PIGLIN_HEAD;
        }
        if (type == EntityTypes.ENDER_DRAGON) {
            return Items.DRAGON_HEAD;
        }
        return null;
    }

    private static int warboundKillProgress(ItemStack stack) {
        return Math.clamp(warboundData(stack).getIntOr(WARBOUND_KILL_PROGRESS_KEY, 0), 0, WARBOUND_KILLS_PER_CHARGE - 1);
    }

    private static int warboundCharges(ItemStack stack) {
        return Math.clamp(warboundData(stack).getIntOr(WARBOUND_CHARGES_KEY, 0), 0, WARBOUND_MAX_CHARGES);
    }

    private static CompoundTag warboundData(ItemStack stack) {
        CustomData component = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return component.copyTag();
    }

    private static void setWarboundCharges(ItemStack stack, int charges) {
        setWarboundData(stack, warboundKillProgress(stack), charges);
    }

    private static void setWarboundData(ItemStack stack, int progress, int charges) {
        int clampedCharges = Math.clamp(charges, 0, WARBOUND_MAX_CHARGES);
        int clampedProgress = clampedCharges >= WARBOUND_MAX_CHARGES
                ? 0
                : Math.clamp(progress, 0, WARBOUND_KILLS_PER_CHARGE - 1);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, nbt -> {
            if (clampedProgress > 0) {
                nbt.putInt(WARBOUND_KILL_PROGRESS_KEY, clampedProgress);
            } else {
                nbt.remove(WARBOUND_KILL_PROGRESS_KEY);
            }

            if (clampedCharges > 0) {
                nbt.putInt(WARBOUND_CHARGES_KEY, clampedCharges);
            } else {
                nbt.remove(WARBOUND_CHARGES_KEY);
            }
        });
    }

    private static ItemAttributeModifiers ancientSwordAttributes(int charges) {
        return ItemAttributeModifiers.builder()
                .add(
                        Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(
                                Item.BASE_ATTACK_DAMAGE_ID,
                                ANCIENT_SWORD_BASE_ATTACK_DAMAGE_MODIFIER + Math.clamp(charges, 0, WARBOUND_MAX_CHARGES) * WARBOUND_ATTACK_DAMAGE_PER_CHARGE,
                                AttributeModifier.Operation.ADD_VALUE
                        ),
                        EquipmentSlotGroup.MAINHAND
                )
                .add(
                        Attributes.ATTACK_SPEED,
                        new AttributeModifier(
                                Item.BASE_ATTACK_SPEED_ID,
                                ANCIENT_SWORD_ATTACK_SPEED_MODIFIER,
                                AttributeModifier.Operation.ADD_VALUE
                        ),
                        EquipmentSlotGroup.MAINHAND
                )
                .build();
    }

    private static void afterBlockBreak(Level world, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        if (!(world instanceof ServerLevel serverWorld)) {
            return;
        }

        updateRelicEfficiencyStreak(player, state);
        removeEndPortalWhenFrameBreaks(serverWorld, pos, state);
        dropWorldbreakerBlock(serverWorld, player, pos, state, blockEntity);
    }

    private static void updateRelicEfficiencyStreak(Player player, BlockState state) {
        ItemStack stack = player.getMainHandItem();
        if (!ModItems.isAncientPickaxe(stack) || !hasEnchantment(stack, ModEnchantments.RELIC_EFFICIENCY)) {
            RELIC_EFFICIENCY_STREAKS.remove(player.getUUID());
            return;
        }

        Identifier blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        RELIC_EFFICIENCY_STREAKS.compute(player.getUUID(), (uuid, streak) -> {
            if (streak != null && streak.blockId().equals(blockId)) {
                return new MiningStreak(blockId, streak.count() + 1);
            }
            return new MiningStreak(blockId, 1);
        });
    }

    private static void dropWorldbreakerBlock(
            ServerLevel world,
            Player player,
            BlockPos pos,
            BlockState state,
            @Nullable BlockEntity blockEntity
    ) {
        ItemStack stack = player.getMainHandItem();
        if (!ModItems.isAncientPickaxe(stack)
                || !hasEnchantment(stack, ModEnchantments.WORLDBREAKER)
                || !canWorldbreak(player, state)
                || player.preventsBlockDrops()) {
            return;
        }

        if (state.is(Blocks.SPAWNER)) {
            dropSpawnerSpawnEgg(world, pos, blockEntity);
        }

        List<ItemStack> vanillaDrops = Block.getDrops(state, world, pos, blockEntity, player, stack);
        if (!vanillaDrops.isEmpty()) {
            return;
        }

        Item item = state.getBlock().asItem();
        if (item != net.minecraft.world.item.Items.AIR) {
            Block.popResource(world, pos, new ItemStack(item));
        }
    }

    private static void dropSpawnerSpawnEgg(ServerLevel world, BlockPos pos, @Nullable BlockEntity blockEntity) {
        if (!(blockEntity instanceof SpawnerBlockEntity spawnerBlockEntity)) {
            return;
        }

        Entity renderedEntity = spawnerBlockEntity.getSpawner().getOrCreateDisplayEntity(world, pos);
        if (renderedEntity == null) {
            return;
        }

        SpawnEggItem.byId(renderedEntity.getType()).ifPresent(egg -> Block.popResource(world, pos, new ItemStack(egg.value())));
    }

    private static void removeEndPortalWhenFrameBreaks(ServerLevel world, BlockPos framePos, BlockState brokenState) {
        if (!brokenState.is(Blocks.END_PORTAL_FRAME)) {
            return;
        }

        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        BlockPos.MutableBlockPos scanPos = new BlockPos.MutableBlockPos();
        for (int y = framePos.getY() - 1; y <= framePos.getY() + 1; y++) {
            for (int x = framePos.getX() - END_PORTAL_CLEANUP_RADIUS; x <= framePos.getX() + END_PORTAL_CLEANUP_RADIUS; x++) {
                for (int z = framePos.getZ() - END_PORTAL_CLEANUP_RADIUS; z <= framePos.getZ() + END_PORTAL_CLEANUP_RADIUS; z++) {
                    scanPos.set(x, y, z);
                    if (world.getBlockState(scanPos).is(Blocks.END_PORTAL)) {
                        BlockPos seed = scanPos.immutable();
                        queue.add(seed);
                        visited.add(seed);
                    }
                }
            }
        }

        int removed = 0;
        while (!queue.isEmpty() && removed < END_PORTAL_CLEANUP_LIMIT) {
            BlockPos portalPos = queue.removeFirst();
            if (!world.getBlockState(portalPos).is(Blocks.END_PORTAL)) {
                continue;
            }

            world.setBlock(portalPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            removed++;

            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos neighbor = portalPos.relative(direction);
                if (visited.add(neighbor) && isWithinEndPortalCleanupRange(framePos, neighbor)) {
                    queue.add(neighbor);
                }
            }
        }
    }

    private static boolean isWithinEndPortalCleanupRange(BlockPos framePos, BlockPos portalPos) {
        return Math.abs(portalPos.getX() - framePos.getX()) <= END_PORTAL_CLEANUP_RADIUS
                && Math.abs(portalPos.getY() - framePos.getY()) <= 1
                && Math.abs(portalPos.getZ() - framePos.getZ()) <= END_PORTAL_CLEANUP_RADIUS;
    }

    private static void playSoundToPlayer(ServerPlayer player, SoundEvent sound, SoundSource source, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(Holder.direct(sound), source,
                player.getX(), player.getY(), player.getZ(), volume, pitch, player.getRandom().nextLong()));
    }

    private static boolean isValuableBlock(BlockState state) {
        Block block = state.getBlock();
        if (EXPLICIT_VALUABLE_BLOCKS.contains(block)
                || state.is(BlockItemTags.COAL_ORES.block())
                || state.is(BlockTags.COPPER_ORES)
                || state.is(BlockTags.IRON_ORES)
                || state.is(BlockTags.GOLD_ORES)
                || state.is(BlockItemTags.REDSTONE_ORES.block())
                || state.is(BlockItemTags.LAPIS_ORES.block())
                || state.is(BlockItemTags.DIAMOND_ORES.block())
                || state.is(BlockItemTags.EMERALD_ORES.block())) {
            return true;
        }

        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        String path = id.getPath();
        return path.endsWith("_ore") || path.endsWith("ore") || path.contains("_ore_");
    }

    private static void clearExpiredEchoMarkers(ServerLevel world) {
        if (world.getGameTime() % 20L != 0L) {
            return;
        }

        Set<Entity> expired = new HashSet<>();
        for (Entity entity : world.getAllEntities()) {
            if (entity.entityTags().contains(ECHO_MARKER_TAG) && entity.tickCount > ECHO_MARKER_LIFETIME_TICKS) {
                expired.add(entity);
            }
        }
        expired.forEach(Entity::discard);
    }

    private static float worldbreakerHardness(BlockState state) {
        if (state.is(Blocks.BEDROCK)) {
            return 75.0F;
        }
        if (state.is(Blocks.END_PORTAL_FRAME)) {
            return 15.0F;
        }
        return 25.0F;
    }

    private record MiningStreak(Identifier blockId, int count) {
    }
}
