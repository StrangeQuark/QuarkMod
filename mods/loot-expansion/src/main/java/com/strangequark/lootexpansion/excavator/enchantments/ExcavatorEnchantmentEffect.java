package com.strangequark.lootexpansion.excavator.enchantments;

import com.mojang.serialization.MapCodec;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public record ExcavatorEnchantmentEffect() implements EnchantmentEntityEffect {
    public static final MapCodec<ExcavatorEnchantmentEffect> CODEC = MapCodec.unit(ExcavatorEnchantmentEffect::new);

    public static final Set<Block> INCOMPATIBLE_BLOCKS = Set.of(
            // --- Unmineable in Survival ---
            Blocks.BEDROCK, Blocks.BARRIER, Blocks.COMMAND_BLOCK, Blocks.CHAIN_COMMAND_BLOCK,
            Blocks.REPEATING_COMMAND_BLOCK, Blocks.STRUCTURE_BLOCK, Blocks.JIGSAW,
            Blocks.END_PORTAL, Blocks.END_PORTAL_FRAME, Blocks.NETHER_PORTAL, Blocks.END_GATEWAY,
            Blocks.LIGHT, Blocks.STRUCTURE_VOID, Blocks.MOVING_PISTON, Blocks.PISTON_HEAD,
            Blocks.FIRE, Blocks.SOUL_FIRE, Blocks.POWDER_SNOW,

            // --- Functional / Optional Hard Blocks ---
            Blocks.TRIAL_SPAWNER, Blocks.VAULT, Blocks.SPAWNER,

            // --- Very Hard Blocks ---
            Blocks.REINFORCED_DEEPSLATE, Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN,
            Blocks.RESPAWN_ANCHOR, Blocks.ANCIENT_DEBRIS, Blocks.NETHERITE_BLOCK,
            Blocks.ENCHANTING_TABLE, Blocks.ENDER_CHEST
    );

    @Override
    public void apply(ServerLevel world, int level, EnchantedItemInUse context, Entity user, Vec3 pos) {
        if (!(user instanceof Player player)) {
            return;
        }

        mine3x3(world, BlockPos.containing(pos), player);
    }

    @Override
    public MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }

    public static void mine3x3(ServerLevel world, BlockPos center, Player player) {
        HitResult hitResult = player.pick(5.0, 0.0f, false);
        if (!(hitResult instanceof BlockHitResult blockHitResult)) {
            return;
        }

        Direction facing = blockHitResult.getDirection();

        BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();

        switch (facing) {
            case UP, DOWN -> {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dz == 0)
                            continue;

                        mutablePos.set(center.getX() + dx, center.getY(), center.getZ() + dz);
                        if (!world.isEmptyBlock(mutablePos) && !INCOMPATIBLE_BLOCKS.contains(world.getBlockState(mutablePos).getBlock())) {
                            world.destroyBlock(mutablePos, true, player);
                        }
                    }
                }
            }
            case NORTH, SOUTH -> {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        if (dx == 0 && dy == 0)
                            continue;

                        mutablePos.set(center.getX() + dx, center.getY() + dy, center.getZ());
                        if (!world.isEmptyBlock(mutablePos) && !INCOMPATIBLE_BLOCKS.contains(world.getBlockState(mutablePos).getBlock())) {
                            world.destroyBlock(mutablePos, true, player);
                        }
                    }
                }
            }
            case EAST, WEST -> {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dy == 0 && dz == 0)
                            continue;

                        mutablePos.set(center.getX(), center.getY() + dy, center.getZ() + dz);
                        if (!world.isEmptyBlock(mutablePos) && !INCOMPATIBLE_BLOCKS.contains(world.getBlockState(mutablePos).getBlock())) {
                            world.destroyBlock(mutablePos, true, player);
                        }
                    }
                }
            }
        }
    }
}
