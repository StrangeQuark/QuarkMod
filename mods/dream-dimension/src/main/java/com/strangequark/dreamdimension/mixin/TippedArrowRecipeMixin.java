package com.strangequark.dreamdimension.mixin;

import com.strangequark.dreamdimension.potion.ModPotions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ImbueRecipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ImbueRecipe.class)
public abstract class TippedArrowRecipeMixin {
    @Shadow
    @Final
    private ItemStackTemplate result;

    @Inject(
            method = "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void quarkmod$preventDreamTippedArrowMatch(
            CraftingInput input,
            Level world,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (hasDreamPotionCenter(input)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "assemble(Lnet/minecraft/world/item/crafting/CraftingInput;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void quarkmod$preventDreamTippedArrowCraft(
            CraftingInput input,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        if (hasDreamPotionCenter(input)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }

    @Unique
    private boolean hasDreamPotionCenter(CraftingInput input) {
        return result.item().value() == Items.TIPPED_ARROW
                && input.width() == 3
                && input.height() == 3
                && ModPotions.isDreamPotionFamily(input.getItem(1, 1));
    }
}
