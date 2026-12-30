package com.strangequark.netherexpansion.entity;

import com.strangequark.netherexpansion.NetherExpansionMod;
import com.strangequark.netherexpansion.block.NetherBiomeBlocks;
import com.strangequark.netherexpansion.block.NetherBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.cow.CowVariant;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class NetherCow extends Cow {
    private static final List<ResourceKey<CowVariant>> COAT_VARIANTS = List.of(
            variantKey("ember"),
            variantKey("ash"),
            variantKey("copper")
    );

    public NetherCow(EntityType<? extends NetherCow> type, Level level) {
        super(type, level);
        ResourceKey<CowVariant> variant = COAT_VARIANTS.get(getRandom().nextInt(COAT_VARIANTS.size()));
        setVariant(registryAccess().lookupOrThrow(Registries.COW_VARIANT).getOrThrow(variant));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
                                        @Nullable SpawnGroupData groupData) {
        Holder<CowVariant> coat = getVariant();
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, groupData);
        setVariant(coat);
        return result;
    }

    @Override
    public @Nullable Cow getBreedOffspring(ServerLevel level, AgeableMob partner) {
        NetherCow calf = NetherEntities.NETHER_COW.create(level, EntitySpawnReason.BREEDING);
        if (calf != null && partner instanceof NetherCow other) {
            calf.setVariant(getRandom().nextBoolean() ? getVariant() : other.getVariant());
        }
        return calf;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(NetherBiomeBlocks.SOULREED.asItem()) || super.isFood(stack);
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return level.getBlockState(pos.below()).is(NetherBlocks.CINDER_GRASS) ? 10.0F : super.getWalkTargetValue(pos, level);
    }

    private static ResourceKey<CowVariant> variantKey(String path) {
        return ResourceKey.create(Registries.COW_VARIANT, NetherExpansionMod.id("nether_cow/" + path));
    }
}
