package com.strangequark.dreamdimension.world;

import com.strangequark.dreamdimension.DreamDimensionMod;
import com.strangequark.dreamdimension.effect.ModStatusEffects;
import com.strangequark.dreamdimension.network.DreamTransitionPayload;
import com.strangequark.dreamdimension.state.DreamReturnLocation;
import com.strangequark.dreamdimension.state.DreamState;
import com.strangequark.dreamdimension.state.ModAttachments;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class DreamDimensionEvents {
    public static final ResourceKey<Level> DREAM_WORLD = ResourceKey.create(Registries.DIMENSION, DreamDimensionMod.id("dream"));
    private static final TagKey<Structure> DREAM_VILLAGES = TagKey.create(Registries.STRUCTURE, DreamDimensionMod.id("dream_villages"));

    private static final int DREAM_LANDING_X = 0;
    private static final int DREAM_LANDING_Y = 96;
    private static final int DREAM_LANDING_Z = 0;
    private static final BlockPos DREAM_BED_SEARCH_ORIGIN = new BlockPos(DREAM_LANDING_X, DREAM_LANDING_Y, DREAM_LANDING_Z);
    private static final int DREAM_VILLAGE_LOCATE_RADIUS = 128;
    private static final int DREAM_VILLAGE_BED_SEARCH_RADIUS = 192;
    private static final int DREAM_VILLAGE_GENERATION_RADIUS = 8;
    private static final int DREAM_NO_VILLAGE_BED_SEARCH_RADIUS = 128;
    private static final int DREAM_NO_VILLAGE_BED_SCAN_RADIUS = 2;
    private static final int DREAM_BED_SCAN_BELOW_SURFACE = 32;
    private static final int DREAM_BED_SCAN_ABOVE_SURFACE = 8;
    private static final int LANDING_ISLAND_RADIUS = 7;
    private static final int DREAM_TRANSITION_TICKS = 80;
    private static final long DREAM_SOUND_INTERVAL = 170L;
    private static final Map<UUID, PendingDreamTransition> PENDING_DREAM_TRANSITIONS = new HashMap<>();
    private static final AttributeModifier DREAM_GRAVITY_MODIFIER = new AttributeModifier(
            DreamDimensionMod.id("dream_half_gravity"),
            -0.5D,
            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
    );

    private DreamDimensionEvents() {
    }

    public static boolean hasPendingDreamTransition(LivingEntity entity) {
        return entity instanceof Player player
                && !player.level().isClientSide()
                && PENDING_DREAM_TRANSITIONS.containsKey(player.getUUID());
    }

    private static void playSoundToPlayer(ServerPlayer player, net.minecraft.sounds.SoundEvent sound, SoundSource source, float volume, float pitch) {
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.Holder.direct(sound), source,
                player.getX(), player.getY(), player.getZ(), volume, pitch, player.getRandom().nextLong()));
    }

    public static void registerEvents() {
        UseBlockCallback.EVENT.register(DreamDimensionEvents::onUseBlock);
        EntitySleepEvents.ALLOW_BED.register((entity, sleepingPos, state, vanillaResult) ->
                hasPendingDreamTransition(entity) ? net.fabricmc.fabric.api.util.EventResult.ALLOW : net.fabricmc.fabric.api.util.EventResult.PASS
        );
        EntitySleepEvents.ALLOW_SETTING_SPAWN.register((player, sleepingPos) -> !isDreamWorld(player.level()));
        EntitySleepEvents.ALLOW_RESETTING_TIME.register(player ->
                !isDreamWorld(player.level()) && !hasPendingDreamTransition(player)
        );

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (!alive && isDreamWorld(oldPlayer.level())) {
                returnFromDreamDeath(newPlayer);
            }
        });

        ServerPlayerEvents.JOIN.register(player -> {
            DreamState state = ModAttachments.getDreamState(player);
            if (isDreamWorld(player.level()) && state.returnLocation().isEmpty()) {
                returnFromDream(player, state);
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(DreamDimensionEvents::tickPlayers);
        ServerTickEvents.END_LEVEL_TICK.register(DreamDimensionEvents::tickDreamAmbience);
    }

    private static InteractionResult onUseBlock(Player player, Level world, InteractionHand hand, BlockHitResult hitResult) {
        BlockState state = world.getBlockState(hitResult.getBlockPos());
        if (!(state.getBlock() instanceof BedBlock)) {
            return InteractionResult.PASS;
        }

        if (isDreamWorld(world)) {
            if (world.isClientSide()) {
                return InteractionResult.SUCCESS;
            }

            if (player instanceof ServerPlayer serverPlayer) {
                startDreamExit(serverPlayer, normalizeTransitionBedPos(serverPlayer.level(), hitResult.getBlockPos()));
            }
            return InteractionResult.SUCCESS;
        }

        if (world.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }

        if (!serverPlayer.hasEffect(ModStatusEffects.DREAM_READINESS)) {
            return InteractionResult.PASS;
        }

        startDreamEntry(serverPlayer, normalizeTransitionBedPos(serverPlayer.level(), hitResult.getBlockPos()));
        return InteractionResult.SUCCESS;
    }

    private static BlockPos normalizeTransitionBedPos(ServerLevel world, BlockPos bedPos) {
        return normalizeBedPos(world, bedPos).orElse(bedPos);
    }

    private static void startDreamEntry(ServerPlayer player, BlockPos bedPos) {
        if (PENDING_DREAM_TRANSITIONS.containsKey(player.getUUID())) {
            return;
        }

        ServerLevel dreamWorld = player.level().getServer().getLevel(DREAM_WORLD);
        if (dreamWorld == null) {
            player.sendOverlayMessage(Component.translatable("message.quarkmod.dream_dimension_missing"));
            return;
        }

        DreamReturnLocation returnLocation = DreamReturnLocation.of(
                player.level().dimension(),
                player.position(),
                player.getYRot(),
                player.getXRot()
        );

        PENDING_DREAM_TRANSITIONS.put(
                player.getUUID(),
                PendingDreamTransition.enter(returnLocation, player.getYRot(), player.getXRot())
        );
        startDreamTransition(player, bedPos);
        sendDreamTransition(player);
    }

    private static void startDreamExit(ServerPlayer player, BlockPos bedPos) {
        if (PENDING_DREAM_TRANSITIONS.containsKey(player.getUUID())) {
            return;
        }

        PENDING_DREAM_TRANSITIONS.put(player.getUUID(), PendingDreamTransition.exit());
        startDreamTransition(player, bedPos);
        sendDreamTransition(player);
    }

    private static void startDreamTransition(ServerPlayer player, BlockPos bedPos) {
        player.stopRiding();
        player.removeVehicle();
        player.closeContainer();
        player.startSleeping(bedPos);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0D;
    }

    private static void sendDreamTransition(ServerPlayer player) {
        sendDreamTransition(player, -DREAM_TRANSITION_TICKS);
    }

    private static void sendDreamTransition(ServerPlayer player, int durationTicks) {
        if (ServerPlayNetworking.canSend(player, DreamTransitionPayload.ID)) {
            ServerPlayNetworking.send(player, new DreamTransitionPayload(durationTicks));
        }
    }

    private static void finishDreamEntry(ServerPlayer player, DreamReturnLocation returnLocation, DreamSpawnTarget target) {
        ServerLevel dreamWorld = player.level().getServer().getLevel(DREAM_WORLD);
        if (dreamWorld == null) {
            cancelDreamTransition(player);
            player.sendOverlayMessage(Component.translatable("message.quarkmod.dream_dimension_missing"));
            return;
        }

        DreamState dreamState = ModAttachments.getDreamState(player);
        ModAttachments.setDreamState(player, dreamState.withReturnLocation(returnLocation));
        player.removeEffect(ModStatusEffects.DREAM_READINESS);
        wakeFromTransitionBed(player);

        ServerPlayer teleported = teleport(player, dreamWorld, target.position(), target.yaw(), target.pitch());
        ModAttachments.setDreamState(teleported, ModAttachments.getDreamState(teleported).withReturnLocation(returnLocation));
        DreamInventorySwapper.activateDreamInventory(teleported);
        applyDreamGravity(teleported);
        spawnDreamBurst(dreamWorld, teleported.position().add(0.0D, 1.0D, 0.0D));
        playSoundToPlayer(teleported, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.AMBIENT, 0.6F, 0.55F);
        clearDreamTransition(teleported);
    }

    private static void returnFromDream(ServerPlayer player, DreamState dreamState) {
        ReturnTarget target = dreamState.returnLocation()
                .flatMap(location -> resolveReturnTarget(player.level().getServer(), location))
                .orElseGet(() -> fallbackReturnTarget(player));

        finishReturnFromDream(player, target);
    }

    private static void finishReturnFromDream(ServerPlayer player, ReturnTarget target) {
        wakeFromTransitionBed(player);
        ServerPlayer teleported = teleport(player, target.world(), target.position(), target.yaw(), target.pitch());
        removeDreamGravity(teleported);
        DreamInventorySwapper.deactivateDreamInventory(teleported);
        ModAttachments.clearDreamState(teleported);
        playSoundToPlayer(teleported, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 0.55F, 1.35F);
        clearDreamTransition(teleported);
    }

    private static void returnFromDreamDeath(ServerPlayer player) {
        TeleportTransition respawnTarget = player.findRespawnPositionAndUseSpawnBlock(true, TeleportTransition.DO_NOTHING);
        finishDreamDeathRespawn(player, new ReturnTarget(
                respawnTarget.newLevel(),
                respawnTarget.position(),
                respawnTarget.yRot(),
                respawnTarget.xRot()
        ));
    }

    private static void finishDreamDeathRespawn(ServerPlayer player, ReturnTarget target) {
        ServerPlayer teleported = teleport(player, target.world(), target.position(), target.yaw(), target.pitch());
        removeDreamGravity(teleported);
        DreamInventorySwapper.deactivateDreamInventory(teleported);
        ModAttachments.clearDreamState(teleported);
        clearDreamTransition(teleported);
    }

    private static void cancelDreamTransition(ServerPlayer player) {
        wakeFromTransitionBed(player);
        clearDreamTransition(player);
    }

    private static void clearDreamTransition(ServerPlayer player) {
        sendDreamTransition(player, 0);
    }

    private static void wakeFromTransitionBed(ServerPlayer player) {
        if (player.isSleeping()) {
            player.stopSleepInBed(true, false);
        }
    }

    private static Optional<ReturnTarget> resolveReturnTarget(MinecraftServer server, DreamReturnLocation location) {
        ServerLevel world = server.getLevel(location.dimensionKey());
        if (world == null || isDreamWorld(world) || !world.getWorldBorder().isWithinBounds(location.pos())) {
            return Optional.empty();
        }

        Vec3 position = location.pos();
        BlockPos feet = BlockPos.containing(position);
        if (!isSafeStandPosition(world, feet)) {
            return Optional.empty();
        }

        return Optional.of(new ReturnTarget(world, position, location.yaw(), location.pitch()));
    }

    private static ReturnTarget fallbackReturnTarget(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        ServerLevel spawnWorld = server.findRespawnDimension();
        if (isDreamWorld(spawnWorld)) {
            spawnWorld = server.overworld();
        }
        var respawn = spawnWorld.getRespawnData();
        BlockPos spawn = player.adjustSpawnLocation(spawnWorld, respawn.pos());
        return new ReturnTarget(spawnWorld, Vec3.atBottomCenterOf(spawn), respawn.yaw(), 0.0F);
    }

    private static ServerPlayer teleport(ServerPlayer player, ServerLevel world, Vec3 position, float yaw, float pitch) {
        player.stopRiding();
        player.removeVehicle();

        ServerPlayer teleported = player.teleport(new TeleportTransition(
                world,
                position,
                Vec3.ZERO,
                yaw,
                pitch,
                Set.<Relative>of(),
                TeleportTransition.DO_NOTHING
        ));
        teleported.setDeltaMovement(Vec3.ZERO);
        teleported.fallDistance = 0.0D;
        teleported.clearFire();
        return teleported;
    }

    private static DreamSpawnTarget resolveDreamSpawn(ServerLevel world, float fallbackYaw, float fallbackPitch) {
        return findNearestDreamBed(world, DREAM_BED_SEARCH_ORIGIN)
                .flatMap(bed -> resolveBedSpawn(world, bed))
                .orElseGet(() -> {
                    BlockPos landingFeet = prepareDreamLanding(world);
                    return new DreamSpawnTarget(Vec3.atBottomCenterOf(landingFeet), fallbackYaw, fallbackPitch);
                });
    }

    private static Optional<BlockPos> findNearestDreamBed(ServerLevel world, BlockPos origin) {
        BlockPos villagePos = world.findNearestMapStructure(DREAM_VILLAGES, origin, DREAM_VILLAGE_LOCATE_RADIUS, false);
        if (villagePos == null) {
            return findNearestBedBlockInChunkRings(world, origin, DREAM_NO_VILLAGE_BED_SCAN_RADIUS)
                    .or(() -> findKnownDreamBed(world, origin, DREAM_NO_VILLAGE_BED_SEARCH_RADIUS));
        }

        return findNearestBedBlockInChunkRings(world, villagePos, DREAM_VILLAGE_GENERATION_RADIUS)
                .or(() -> findKnownDreamBed(world, villagePos, DREAM_VILLAGE_BED_SEARCH_RADIUS));
    }

    private static Optional<BlockPos> findKnownDreamBed(ServerLevel world, BlockPos origin, int radius) {
        PoiManager pointOfInterestStorage = world.getPoiManager();
        pointOfInterestStorage.ensureLoadedAndValid(world, origin, radius);

        return pointOfInterestStorage.getInRange(
                        DreamDimensionEvents::isHomePointOfInterest,
                        origin,
                        radius,
                        PoiManager.Occupancy.ANY
                )
                .map(PoiRecord::getPos)
                .flatMap(pos -> normalizeBedPos(world, pos).stream())
                .distinct()
                .filter(pos -> resolveBedSpawn(world, pos).isPresent())
                .min(Comparator.comparingDouble(pos -> pos.distSqr(origin)));
    }

    private static boolean isHomePointOfInterest(Holder<PoiType> pointOfInterestType) {
        return pointOfInterestType.is(PoiTypes.HOME);
    }

    private static Optional<BlockPos> normalizeBedPos(ServerLevel world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BedBlock)) {
            return Optional.empty();
        }

        Direction facing = state.getValue(BedBlock.FACING);
        BedPart part = state.getValue(BedBlock.PART);
        BlockPos head = part == BedPart.HEAD ? pos : pos.relative(facing);
        BlockPos foot = part == BedPart.FOOT ? pos : pos.relative(facing.getOpposite());

        BlockState headState = world.getBlockState(head);
        BlockState footState = world.getBlockState(foot);
        if (!(headState.getBlock() instanceof BedBlock) || !(footState.getBlock() instanceof BedBlock)) {
            return Optional.empty();
        }
        if (headState.getValue(BedBlock.PART) != BedPart.HEAD || footState.getValue(BedBlock.PART) != BedPart.FOOT) {
            return Optional.empty();
        }
        if (headState.getValue(BedBlock.FACING) != facing || footState.getValue(BedBlock.FACING) != facing) {
            return Optional.empty();
        }

        return Optional.of(head);
    }

    private static Optional<DreamSpawnTarget> resolveBedSpawn(ServerLevel world, BlockPos bedPos) {
        BlockState state = world.getBlockState(bedPos);
        if (!(state.getBlock() instanceof BedBlock)) {
            return Optional.empty();
        }

        Direction facing = state.getValue(BedBlock.FACING);
        float yaw = facing.toYRot();
        return BedBlock.findStandUpPosition(EntityTypes.PLAYER, world, bedPos, facing, yaw)
                .map(position -> new DreamSpawnTarget(position, yaw, 0.0F));
    }

    private static Optional<BlockPos> findNearestBedBlockInChunkRings(ServerLevel world, BlockPos center, int chunkRadius) {
        ChunkPos centerChunk = ChunkPos.containing(center);
        BedBlockSearchResult bestFallback = new BedBlockSearchResult();

        for (int radius = 0; radius <= chunkRadius; radius++) {
            BedBlockSearchResult ringResult = new BedBlockSearchResult();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }

                    int chunkX = centerChunk.x() + dx;
                    int chunkZ = centerChunk.z() + dz;
                    world.getChunk(chunkX, chunkZ);
                    ringResult.merge(findNearestBedBlockInChunk(world, chunkX, chunkZ, center));
                }
            }

            if (ringResult.preferredBed().isPresent()) {
                return ringResult.preferredBed();
            }

            bestFallback.acceptFallback(ringResult);
        }

        return bestFallback.fallbackBed();
    }

    private static BedBlockSearchResult findNearestBedBlockInChunk(ServerLevel world, int chunkX, int chunkZ, BlockPos center) {
        BedBlockSearchResult result = new BedBlockSearchResult();
        int minWorldY = world.getMinY();
        int maxWorldY = world.getMinY() + world.getHeight() - 1;
        int startX = chunkX << 4;
        int startZ = chunkZ << 4;
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();

        for (int localX = 0; localX < 16; localX++) {
            int x = startX + localX;
            for (int localZ = 0; localZ < 16; localZ++) {
                int z = startZ + localZ;
                int surfaceY = Math.clamp(
                        world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z),
                        minWorldY,
                        maxWorldY
                );
                int minY = Math.max(minWorldY, surfaceY - DREAM_BED_SCAN_BELOW_SURFACE);
                int maxY = Math.min(maxWorldY, surfaceY + DREAM_BED_SCAN_ABOVE_SURFACE);

                for (int y = maxY; y >= minY; y--) {
                    mutable.set(x, y, z);
                    BlockState state = world.getBlockState(mutable);
                    if (!(state.getBlock() instanceof BedBlock) || state.getValue(BedBlock.PART) != BedPart.HEAD) {
                        continue;
                    }

                    Optional<BlockPos> normalized = normalizeBedPos(world, mutable.immutable());
                    if (normalized.isEmpty() || resolveBedSpawn(world, normalized.get()).isEmpty()) {
                        continue;
                    }

                    BlockPos bed = normalized.get();
                    result.accept(bed, !state.is(Blocks.BED.pick(net.minecraft.world.item.DyeColor.WHITE)), bed.distSqr(center));
                }
            }
        }

        return result;
    }

    private static BlockPos prepareDreamLanding(ServerLevel world) {
        world.getChunk(DREAM_LANDING_X >> 4, DREAM_LANDING_Z >> 4);

        BlockPos feet = new BlockPos(DREAM_LANDING_X, DREAM_LANDING_Y + 1, DREAM_LANDING_Z);
        if (!isSafeStandPosition(world, feet)) {
            buildLandingIsland(world, feet.below());
        }

        return feet;
    }

    private static void buildLandingIsland(ServerLevel world, BlockPos surfaceCenter) {
        for (int dx = -LANDING_ISLAND_RADIUS; dx <= LANDING_ISLAND_RADIUS; dx++) {
            for (int dz = -LANDING_ISLAND_RADIUS; dz <= LANDING_ISLAND_RADIUS; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > LANDING_ISLAND_RADIUS + 0.25D) {
                    continue;
                }

                int edgeDrop = Math.max(0, Mth.floor(distance - 3.5D));
                int surfaceY = surfaceCenter.getY() - edgeDrop;
                int depth = Math.max(2, LANDING_ISLAND_RADIUS - Mth.floor(distance));
                BlockPos columnTop = new BlockPos(surfaceCenter.getX() + dx, surfaceY, surfaceCenter.getZ() + dz);

                for (int y = surfaceY - depth; y <= surfaceY; y++) {
                    BlockState blockState = y == surfaceY
                            ? Blocks.GRASS_BLOCK.defaultBlockState()
                            : y >= surfaceY - 2 ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState();
                    world.setBlock(new BlockPos(columnTop.getX(), y, columnTop.getZ()), blockState, Block.UPDATE_ALL);
                }

                for (int y = surfaceY + 1; y <= surfaceY + 4; y++) {
                    world.setBlock(new BlockPos(columnTop.getX(), y, columnTop.getZ()), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }

        placeFloorLight(world, surfaceCenter.offset(3, 0, 0));
        placeFloorLight(world, surfaceCenter.offset(-3, 0, 0));
        placeFloorLight(world, surfaceCenter.offset(0, 0, 3));
        placeFloorLight(world, surfaceCenter.offset(0, 0, -3));
    }

    private static void placeFloorLight(ServerLevel world, BlockPos pos) {
        world.setBlock(pos, Blocks.SEA_LANTERN.defaultBlockState(), Block.UPDATE_ALL);
        world.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        world.setBlock(pos.above(2), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    private static boolean isSafeStandPosition(ServerLevel world, BlockPos feet) {
        if (feet.getY() <= world.getMinY() || feet.getY() + 1 >= world.getMinY() + world.getHeight()) {
            return false;
        }

        BlockPos floor = feet.below();
        return world.getBlockState(floor).isRedstoneConductor(world, floor)
                && !world.getBlockState(feet).isSolid()
                && !world.getBlockState(feet.above()).isSolid();
    }

    private static void tickPlayers(MinecraftServer server) {
        tickDreamTransitions(server);

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            boolean inDreamWorld = isDreamWorld(player.level());
            DreamInventorySwapper.alignWithWorld(player, inDreamWorld);

            if (inDreamWorld) {
                applyDreamGravity(player);
            } else {
                removeDreamGravity(player);
            }
        }
    }

    private static void tickDreamTransitions(MinecraftServer server) {
        Iterator<Map.Entry<UUID, PendingDreamTransition>> iterator = PENDING_DREAM_TRANSITIONS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, PendingDreamTransition> entry = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            PendingDreamTransition transition = entry.getValue();
            if (player == null || !transition.isStillValid(player)) {
                if (player != null) {
                    cancelDreamTransition(player);
                }
                iterator.remove();
                continue;
            }

            transition.resolveTarget(player);
            transition.ticksRemaining--;
            if (transition.ticksRemaining > 0) {
                continue;
            }

            iterator.remove();
            transition.finish(player);
        }
    }

    private static void tickDreamAmbience(ServerLevel world) {
        if (!isDreamWorld(world)) {
            return;
        }

        long time = world.getGameTime();
        for (ServerPlayer player : world.players()) {
            if ((time + player.getId() * 17L) % DREAM_SOUND_INTERVAL == 0L) {
                playDreamAmbience(world, player);
            }
        }
    }

    private static void playDreamAmbience(ServerLevel world, ServerPlayer player) {
        float pitch = 0.55F + world.getRandom().nextFloat() * 0.75F;
        switch (world.getRandom().nextInt(5)) {
            case 0 -> playSoundToPlayer(player, SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 0.22F, pitch);
            case 1 -> playSoundToPlayer(player, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 0.18F, 0.65F + pitch);
            case 2 -> playSoundToPlayer(player, SoundEvents.ALLAY_AMBIENT_WITH_ITEM, SoundSource.AMBIENT, 0.12F, 0.45F + pitch);
            case 3 -> playSoundToPlayer(player, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.AMBIENT, 0.12F, 0.7F + pitch);
            default -> playSoundToPlayer(player, SoundEvents.FIREFLY_BUSH_IDLE, SoundSource.AMBIENT, 0.16F, 0.8F + pitch);
        }
    }

    private static void spawnDreamBurst(ServerLevel world, Vec3 pos) {
        world.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y, pos.z, 80, 1.4D, 1.1D, 1.4D, 0.06D);
        world.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 36, 1.0D, 0.7D, 1.0D, 0.02D);
        world.sendParticles(ParticleTypes.ENCHANT, pos.x, pos.y, pos.z, 48, 1.2D, 0.8D, 1.2D, 0.04D);
    }

    private static void applyDreamGravity(ServerPlayer player) {
        AttributeInstance gravity = player.getAttribute(Attributes.GRAVITY);
        if (gravity != null && !gravity.hasModifier(DREAM_GRAVITY_MODIFIER.id())) {
            gravity.addTransientModifier(DREAM_GRAVITY_MODIFIER);
        }
    }

    private static void removeDreamGravity(ServerPlayer player) {
        AttributeInstance gravity = player.getAttribute(Attributes.GRAVITY);
        if (gravity != null) {
            gravity.removeModifier(DREAM_GRAVITY_MODIFIER.id());
        }
    }

    private static boolean isDreamWorld(Level world) {
        return world.dimension().equals(DREAM_WORLD);
    }

    private enum DreamTransitionKind {
        ENTER,
        EXIT
    }

    private static final class PendingDreamTransition {
        private final DreamTransitionKind kind;
        private final DreamReturnLocation returnLocation;
        private final float fallbackYaw;
        private final float fallbackPitch;
        private int ticksRemaining = DREAM_TRANSITION_TICKS;
        private boolean targetResolved;
        private DreamSpawnTarget dreamTarget;
        private ReturnTarget returnTarget;

        private PendingDreamTransition(
                DreamTransitionKind kind,
                DreamReturnLocation returnLocation,
                float fallbackYaw,
                float fallbackPitch
        ) {
            this.kind = kind;
            this.returnLocation = returnLocation;
            this.fallbackYaw = fallbackYaw;
            this.fallbackPitch = fallbackPitch;
        }

        private static PendingDreamTransition enter(
                DreamReturnLocation returnLocation,
                float fallbackYaw,
                float fallbackPitch
        ) {
            return new PendingDreamTransition(DreamTransitionKind.ENTER, returnLocation, fallbackYaw, fallbackPitch);
        }

        private static PendingDreamTransition exit() {
            return new PendingDreamTransition(DreamTransitionKind.EXIT, null, 0.0F, 0.0F);
        }

        private boolean isStillValid(ServerPlayer player) {
            if (isDreamWorld(player.level()) != (kind == DreamTransitionKind.EXIT)) {
                return false;
            }
            return player.isAlive() && player.isSleeping();
        }

        private void resolveTarget(ServerPlayer player) {
            if (targetResolved) {
                return;
            }

            targetResolved = true;
            if (kind == DreamTransitionKind.ENTER) {
                ServerLevel dreamWorld = player.level().getServer().getLevel(DREAM_WORLD);
                dreamTarget = dreamWorld == null ? null : resolveDreamSpawn(dreamWorld, fallbackYaw, fallbackPitch);
            } else {
                DreamState dreamState = ModAttachments.getDreamState(player);
                returnTarget = dreamState.returnLocation()
                        .flatMap(location -> resolveReturnTarget(player.level().getServer(), location))
                        .orElseGet(() -> fallbackReturnTarget(player));
            }
        }

        private void finish(ServerPlayer player) {
            if (kind == DreamTransitionKind.ENTER) {
                DreamSpawnTarget target = dreamTarget;
                if (target == null) {
                    ServerLevel dreamWorld = player.level().getServer().getLevel(DREAM_WORLD);
                    if (dreamWorld == null) {
                        cancelDreamTransition(player);
                        player.sendOverlayMessage(Component.translatable("message.quarkmod.dream_dimension_missing"));
                        return;
                    }
                    target = resolveDreamSpawn(dreamWorld, fallbackYaw, fallbackPitch);
                }

                finishDreamEntry(player, returnLocation, target);
            } else {
                finishReturnFromDream(player, returnTarget == null ? fallbackReturnTarget(player) : returnTarget);
            }
        }
    }

    private record DreamSpawnTarget(Vec3 position, float yaw, float pitch) {
    }

    private record ReturnTarget(ServerLevel world, Vec3 position, float yaw, float pitch) {
    }

    private static final class BedBlockSearchResult {
        private BlockPos preferredBed;
        private double preferredDistance = Double.MAX_VALUE;
        private BlockPos fallbackBed;
        private double fallbackDistance = Double.MAX_VALUE;

        private void accept(BlockPos bedPos, boolean preferred, double distance) {
            if (preferred) {
                if (distance < preferredDistance) {
                    preferredBed = bedPos;
                    preferredDistance = distance;
                }
            } else if (distance < fallbackDistance) {
                fallbackBed = bedPos;
                fallbackDistance = distance;
            }
        }

        private void merge(BedBlockSearchResult other) {
            if (other.preferredBed != null) {
                accept(other.preferredBed, true, other.preferredDistance);
            }
            acceptFallback(other);
        }

        private void acceptFallback(BedBlockSearchResult other) {
            if (other.fallbackBed != null) {
                accept(other.fallbackBed, false, other.fallbackDistance);
            }
        }

        private Optional<BlockPos> preferredBed() {
            return Optional.ofNullable(preferredBed);
        }

        private Optional<BlockPos> fallbackBed() {
            return Optional.ofNullable(fallbackBed);
        }
    }

}
