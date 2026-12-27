package com.strangequark.dreamdimension.village;

import com.google.common.collect.ImmutableSet;
import com.strangequark.dreamdimension.DreamDimensionMod;
import com.strangequark.dreamdimension.world.DreamDimensionEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import java.util.List;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.world.item.trading.TradeSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

public final class DreamVillagers {
    public static final ResourceKey<VillagerProfession> SOMNOLOGIST = key("somnologist");
    public static final ResourceKey<VillagerProfession> LUCID_CARTOGRAPHER = key("lucid_cartographer");
    public static final ResourceKey<VillagerProfession> ECHO_SEER = key("echo_seer");
    public static final ResourceKey<VillagerProfession> STARGAZER = key("stargazer");
    public static final ResourceKey<VillagerProfession> MEMORY_WEAVER = key("memory_weaver");
    public static final ResourceKey<VillagerProfession> MENDER_OF_WAKING = key("mender_of_waking");
    public static final ResourceKey<VillagerProfession> DRIFT_GARDENER = key("drift_gardener");

    private static final int DREAM_VILLAGER_LEVEL = 2;
    private static final double TARGET_CLEAR_RADIUS = 128.0D;
    private static final List<ResourceKey<VillagerProfession>> DREAM_PROFESSIONS = List.of(
            SOMNOLOGIST,
            LUCID_CARTOGRAPHER,
            ECHO_SEER,
            STARGAZER,
            MEMORY_WEAVER,
            MENDER_OF_WAKING,
            DRIFT_GARDENER
    );
    private static final Set<ResourceKey<VillagerProfession>> DREAM_PROFESSION_SET = Set.copyOf(DREAM_PROFESSIONS);

    private DreamVillagers() {
    }

    public static void register() {
        DreamVillageWorkstations.register();
        registerProfessions();
        registerEvents();
    }

    private static void registerProfessions() {
        registerProfession(SOMNOLOGIST, DreamVillageWorkstations.SOMNARIUM_POI, SoundEvents.VILLAGER_WORK_CLERIC);
        registerProfession(LUCID_CARTOGRAPHER, DreamVillageWorkstations.LUCID_CHARTING_TABLE_POI, SoundEvents.VILLAGER_WORK_CARTOGRAPHER);
        registerProfession(ECHO_SEER, DreamVillageWorkstations.ECHO_LECTERN_POI, SoundEvents.VILLAGER_WORK_LIBRARIAN);
        registerProfession(STARGAZER, DreamVillageWorkstations.STARGAZER_TABLE_POI, SoundEvents.VILLAGER_WORK_LIBRARIAN);
        registerProfession(MEMORY_WEAVER, DreamVillageWorkstations.MEMORY_LOOM_POI, SoundEvents.VILLAGER_WORK_SHEPHERD);
        registerProfession(MENDER_OF_WAKING, DreamVillageWorkstations.WAKING_ANVIL_POI, SoundEvents.VILLAGER_WORK_TOOLSMITH);
        registerProfession(DRIFT_GARDENER, DreamVillageWorkstations.DRIFT_COMPOSTER_POI, SoundEvents.VILLAGER_WORK_FARMER);
    }

    private static void registerProfession(
            ResourceKey<VillagerProfession> key,
            ResourceKey<PoiType> workstationKey,
            SoundEvent workSound
    ) {
        Predicate<Holder<PoiType>> workstation = poi -> poi.is(workstationKey);
        var tradeSets = new Int2ObjectOpenHashMap<ResourceKey<TradeSet>>();
        for (int level = 1; level <= 3; level++) {
            tradeSets.put(level, tradeSet(key, level));
        }
        Registry.register(
                BuiltInRegistries.VILLAGER_PROFESSION,
                key.identifier(),
                new VillagerProfession(
                        Component.translatable(Util.makeDescriptionId("entity.minecraft.villager", key.identifier())),
                        workstation,
                        workstation,
                        ImmutableSet.of(),
                        ImmutableSet.of(),
                        workSound,
                        tradeSets
                )
        );
    }

    private static void registerEvents() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (world instanceof ServerLevel serverWorld && isDreamWorld(serverWorld) && entity instanceof Villager villager) {
                makeDreamVillager(villager, serverWorld);
            }
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (isDreamVillager(entity) && isMobDamage(source)) {
                return false;
            }
            return true;
        });

        ServerTickEvents.END_LEVEL_TICK.register(DreamVillagers::clearMobTargets);
    }

    private static void makeDreamVillager(Villager villager, ServerLevel world) {
        if (!isDreamProfession(villager)) {
            ResourceKey<VillagerProfession> profession = findNearbyWorkstationProfession(villager)
                    .orElseGet(() -> deterministicProfession(villager));
            villager.setVillagerData(villager.getVillagerData().withProfession(professionEntry(profession)));
        }

        VillagerData data = villager.getVillagerData();
        if (data.level() < DREAM_VILLAGER_LEVEL) {
            villager.setVillagerData(data.withLevel(DREAM_VILLAGER_LEVEL));
        }

        villager.setVillagerXp(Math.max(villager.getVillagerXp(), VillagerData.getMinXpPerLevel(DREAM_VILLAGER_LEVEL)));
        villager.setPersistenceRequired();
        villager.refreshBrain(world);
    }

    private static Optional<ResourceKey<VillagerProfession>> findNearbyWorkstationProfession(Villager villager) {
        BlockPos origin = villager.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-10, -4, -10), origin.offset(10, 4, 10))) {
            Optional<ResourceKey<VillagerProfession>> profession = DreamVillageWorkstations.professionFor(
                    villager.level().getBlockState(pos).getBlock()
            );
            if (profession.isPresent()) {
                return profession;
            }
        }
        return Optional.empty();
    }

    private static ResourceKey<VillagerProfession> deterministicProfession(Villager villager) {
        return DREAM_PROFESSIONS.get(Math.floorMod(villager.getUUID().hashCode(), DREAM_PROFESSIONS.size()));
    }

    private static Holder<VillagerProfession> professionEntry(ResourceKey<VillagerProfession> profession) {
        return BuiltInRegistries.VILLAGER_PROFESSION.wrapAsHolder(BuiltInRegistries.VILLAGER_PROFESSION.getValueOrThrow(profession));
    }

    private static boolean isDreamVillager(LivingEntity entity) {
        return entity instanceof Villager villager
                && isDreamWorld(villager.level())
                && isDreamProfession(villager);
    }

    private static boolean isDreamProfession(Villager villager) {
        Optional<ResourceKey<VillagerProfession>> professionKey = villager.getVillagerData().profession().unwrapKey();
        return professionKey.isPresent() && DREAM_PROFESSION_SET.contains(professionKey.get());
    }

    private static boolean isMobDamage(DamageSource source) {
        return source.getEntity() instanceof Mob || source.getDirectEntity() instanceof Mob;
    }

    private static void clearMobTargets(ServerLevel world) {
        if (!isDreamWorld(world)) {
            return;
        }

        for (ServerPlayer player : world.players()) {
            AABB box = player.getBoundingBox().inflate(TARGET_CLEAR_RADIUS);
            for (Mob mob : world.getEntitiesOfClass(Mob.class, box, mob -> isDreamVillager(mob.getTarget()))) {
                mob.setTarget(null);
            }
        }
    }

    private static boolean isDreamWorld(Level world) {
        return world.dimension().equals(DreamDimensionEvents.DREAM_WORLD);
    }

    private static ResourceKey<VillagerProfession> key(String path) {
        return ResourceKey.create(Registries.VILLAGER_PROFESSION, DreamDimensionMod.id(path));
    }

    private static ResourceKey<TradeSet> tradeSet(ResourceKey<VillagerProfession> profession, int level) {
        return ResourceKey.create(Registries.TRADE_SET, DreamDimensionMod.id(profession.identifier().getPath() + "/level_" + level));
    }
}
