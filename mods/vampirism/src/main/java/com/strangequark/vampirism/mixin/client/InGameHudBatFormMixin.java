package com.strangequark.vampirism.mixin.client;

import com.strangequark.vampirism.VampirismMod;
import com.strangequark.vampirism.vampire.VampireData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class InGameHudBatFormMixin {
    @Unique
    private static final Identifier BLOOD_EMPTY_TEXTURE = VampirismMod.id("hud/blood_empty");
    @Unique
    private static final Identifier BLOOD_HALF_TEXTURE = VampirismMod.id("hud/blood_half");
    @Unique
    private static final Identifier BLOOD_FULL_TEXTURE = VampirismMod.id("hud/blood_full");

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private RandomSource healthExtractionRandom;

    @Shadow
    private int tickCount;

    @Inject(method = "extractItemHotbar", at = @At("HEAD"), cancellable = true)
    private void quarkmod_vampirism$hideHotbarInBatForm(GuiGraphicsExtractor context, CallbackInfo ci) {
        if (quarkmod_vampirism$shouldHideItemHud()) {
            ci.cancel();
        }
    }

    @Inject(method = "extractSelectedItemName", at = @At("HEAD"), cancellable = true)
    private void quarkmod_vampirism$hideHeldItemTooltipInBatForm(GuiGraphicsExtractor context, CallbackInfo ci) {
        if (quarkmod_vampirism$shouldHideItemHud()) {
            ci.cancel();
        }
    }

    @Inject(method = "extractFood", at = @At("HEAD"), cancellable = true)
    private void quarkmod_vampirism$renderBloodHud(GuiGraphicsExtractor context, Player player, int top, int right, CallbackInfo ci) {
        if (!VampireData.isVampire(player)) {
            return;
        }

        FoodData hungerManager = player.getFoodData();
        int blood = hungerManager.getFoodLevel();

        for (int index = 0; index < 10; index++) {
            int y = top;
            if (hungerManager.getSaturationLevel() <= 0.0F && this.tickCount % (blood * 3 + 1) == 0) {
                y = top + (this.healthExtractionRandom.nextInt(3) - 1);
            }

            int x = right - index * 8 - 9;
            context.blitSprite(GuiPipeline.TEXTURED, BLOOD_EMPTY_TEXTURE, x, y, 9, 9);
            if (index * 2 + 1 < blood) {
                context.blitSprite(GuiPipeline.TEXTURED, BLOOD_FULL_TEXTURE, x, y, 9, 9);
            }

            if (index * 2 + 1 == blood) {
                context.blitSprite(GuiPipeline.TEXTURED, BLOOD_HALF_TEXTURE, x, y, 9, 9);
            }
        }

        ci.cancel();
    }

    @Unique
    private boolean quarkmod_vampirism$shouldHideItemHud() {
        return this.minecraft.player != null && VampireData.isBatForm(this.minecraft.player);
    }
}
