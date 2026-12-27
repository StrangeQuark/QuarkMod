package com.strangequark.dreamdimension.mixin;

import com.strangequark.dreamdimension.ethereal.EtherealEvents;
import com.strangequark.dreamdimension.item.ModItems;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityEtherealDamageMixin {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.FEET,
            EquipmentSlot.LEGS,
            EquipmentSlot.CHEST,
            EquipmentSlot.HEAD
    };

    @Shadow
    public abstract ItemStack getItemBySlot(EquipmentSlot slot);

    @Shadow
    protected abstract void doHurtEquipment(DamageSource source, float amount, EquipmentSlot... slots);

    @Inject(method = "applyItemBlocking", at = @At("HEAD"), cancellable = true)
    private void quarkmod$preventEtherealDamageShieldMitigation(
            ServerLevel world,
            DamageSource source,
            float amount,
            CallbackInfoReturnable<Optional<Float>> cir
    ) {
        if (EtherealEvents.isEtherealDamageSource(source)) {
            cir.setReturnValue(Optional.empty());
        }
    }

    @Inject(method = "getDamageAfterArmorAbsorb", at = @At("HEAD"), cancellable = true)
    private void quarkmod$applyOnlyEtherealArmorToEtherealDamage(
            DamageSource source,
            float amount,
            CallbackInfoReturnable<Float> cir
    ) {
        if (!EtherealEvents.isEtherealDamageSource(source) || source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            return;
        }

        float armor = 0.0F;
        float toughness = 0.0F;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = getItemBySlot(slot);
            int armorValue = ModItems.getEtherealArmorValue(slot, stack);
            if (armorValue > 0) {
                armor += armorValue;
                toughness += ModItems.getEtherealArmorToughness(slot, stack);
                doHurtEquipment(source, amount, slot);
            }
        }

        LivingEntity entity = (LivingEntity) (Object) this;
        cir.setReturnValue(CombatRules.getDamageAfterAbsorb(entity, amount, source, armor, toughness));
    }

    @Inject(method = "getDamageAfterMagicAbsorb", at = @At("HEAD"), cancellable = true)
    private void quarkmod$preventNonArmorEtherealDamageMitigation(
            DamageSource source,
            float amount,
            CallbackInfoReturnable<Float> cir
    ) {
        if (EtherealEvents.isEtherealDamageSource(source)) {
            cir.setReturnValue(amount);
        }
    }
}
