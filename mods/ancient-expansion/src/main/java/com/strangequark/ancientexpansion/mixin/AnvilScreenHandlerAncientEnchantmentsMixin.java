package com.strangequark.ancientexpansion.mixin;

import com.strangequark.ancientexpansion.enchantment.AncientEnchantmentLogic;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilScreenHandlerAncientEnchantmentsMixin {
    @Shadow
    @Final
    private DataSlot cost;

    @Inject(method = "createResult", at = @At("TAIL"))
    private void quarkmod_ancientexpansion$rejectInvalidAncientEnchantments(CallbackInfo ci) {
        AnvilMenu handler = (AnvilMenu) (Object) this;
        ItemStack result = handler.getSlot(AnvilMenu.RESULT_SLOT).getItem();
        if (AncientEnchantmentLogic.hasInvalidAncientEnchantments(result)) {
            handler.getSlot(AnvilMenu.RESULT_SLOT).set(ItemStack.EMPTY);
            this.cost.set(0);
            handler.broadcastChanges();
        }
    }
}
