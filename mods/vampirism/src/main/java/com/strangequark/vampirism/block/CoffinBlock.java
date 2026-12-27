package com.strangequark.vampirism.block;

import com.strangequark.vampirism.vampire.CoffinSleepHandler;
import com.strangequark.vampirism.vampire.VampireData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class CoffinBlock extends BedBlock {
    public CoffinBlock(DyeColor color, BlockBehaviour.Properties settings) {
        super(color, settings);
    }

    @Override
    public BedRule getBedRule(Level level, BlockPos pos) {
        BedRule rule = super.getBedRule(level, pos);
        if (!rule.canSetSpawn(level) || rule.destroyOnUse()) {
            return rule;
        }
        return new BedRule(BedRule.Rule.ALWAYS, rule.canSetSpawn(), false, rule.destroyOnLeave(), rule.errorMessage());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS_SERVER;
        }

        BlockPos headPos = getHeadPos(state, pos);
        BlockState headState = world.getBlockState(headPos);
        if (!headState.is(this)) {
            return InteractionResult.CONSUME;
        }

        if (!getBedRule(world, headPos).canSetSpawn(world)) {
            explodeCoffin(world, headPos, headState);
            return InteractionResult.SUCCESS_SERVER;
        }

        if (!VampireData.isVampire(player)) {
            player.sendOverlayMessage(Component.translatable("block.quarkmod.coffin.not_vampire"));
            return InteractionResult.SUCCESS_SERVER;
        }

        if (!(player instanceof ServerPlayer serverPlayer) || !(world instanceof ServerLevel serverWorld)) {
            return InteractionResult.SUCCESS_SERVER;
        }

        if (!CoffinSleepHandler.isDaySleepTime(serverWorld)) {
            CoffinSleepHandler.setSpawnPoint(serverPlayer, serverWorld, headPos);
            player.sendOverlayMessage(Component.translatable("block.quarkmod.coffin.day_only"));
            return InteractionResult.SUCCESS_SERVER;
        }

        return super.useWithoutItem(state, world, pos, player, hit);
    }

    private static BlockPos getHeadPos(BlockState state, BlockPos pos) {
        if (state.getValue(PART) == BedPart.HEAD) {
            return pos;
        }

        return pos.relative(state.getValue(FACING));
    }

    private void explodeCoffin(Level world, BlockPos headPos, BlockState headState) {
        world.removeBlock(headPos, false);
        Direction facing = headState.getValue(FACING);
        BlockPos footPos = headPos.relative(facing.getOpposite());
        if (world.getBlockState(footPos).is(this)) {
            world.removeBlock(footPos, false);
        }

        Vec3 center = Vec3.atCenterOf(headPos);
        world.explode(null, world.damageSources().badRespawnPointExplosion(center), null, center, 5.0F, true, Level.ExplosionInteraction.BLOCK);
    }
}
