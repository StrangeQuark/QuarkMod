package com.strangequark.ancientexpansion.item;

import com.strangequark.ancientexpansion.block.ModBlocks;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;

public class AncientFlintAndSteelItem extends Item {
    public AncientFlintAndSteelItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = world.getBlockState(pos);

        if (CampfireBlock.canLight(state) || CandleBlock.canLight(state) || CandleCakeBlock.canLight(state)) {
            playUseSound(world, player, pos);
            world.setBlock(pos, state.setValue(BlockStateProperties.LIT, true), Block.UPDATE_ALL);
            world.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            damageStack(context, player);
            return InteractionResult.SUCCESS;
        }

        BlockPos firePos = pos.relative(context.getClickedFace());
        if (!ModBlocks.ANCIENT_FIRE.canPlaceAt(world, firePos) && !FireBlock.canBePlacedAt(world, firePos, context.getHorizontalDirection())) {
            return InteractionResult.FAIL;
        }

        playUseSound(world, player, firePos);
        BlockState fireState = ModBlocks.ANCIENT_FIRE.getAncientFireState(world, firePos);
        world.setBlock(firePos, fireState, Block.UPDATE_ALL);
        world.gameEvent(player, GameEvent.BLOCK_PLACE, firePos);

        ItemStack stack = context.getItemInHand();
        if (player instanceof ServerPlayer serverPlayer) {
            CriteriaTriggers.PLACED_BLOCK.trigger(serverPlayer, firePos, stack);
        }
        damageStack(context, player);
        return InteractionResult.SUCCESS;
    }

    private static void playUseSound(Level world, Player player, BlockPos pos) {
        world.playSound(
                player,
                pos,
                SoundEvents.FLINTANDSTEEL_USE,
                SoundSource.BLOCKS,
                1.0F,
                world.getRandom().nextFloat() * 0.4F + 0.8F
        );
    }

    private static void damageStack(UseOnContext context, Player player) {
        if (player != null) {
            context.getItemInHand().hurtAndBreak(1, player, context.getHand().asEquipmentSlot());
        }
    }
}
