package com.strangequark.vampirism.mixin;

import com.strangequark.vampirism.vampire.PlayerBatForm;
import com.strangequark.vampirism.vampire.VampireData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LevelEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class GoldenAppleVampirePlayerCureMixin {
    @Inject(method = "finishUsingItem", at = @At("HEAD"))
    private void quarkmod_vampirism$cureVampirePlayerWithGoldenApple(
            ItemStack stack,
            Level world,
            LivingEntity user,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        if (!(world instanceof ServerLevel serverWorld)
                || !stack.is(Items.GOLDEN_APPLE)
                || !(user instanceof ServerPlayer player)
                || !VampireData.isVampire(player)
                || !player.hasEffect(MobEffects.WEAKNESS)) {
            return;
        }

        PlayerBatForm.setBatForm(player, false);
        VampireData.setVampire(player, false);
        player.removeEffect(MobEffects.WEAKNESS);
        serverWorld.levelEvent(null, LevelEvent.SOUND_ZOMBIE_CONVERTED, BlockPos.containing(player.position()), 0);
    }
}
