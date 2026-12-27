package com.strangequark.dreamdimension.mixin;

import com.strangequark.dreamdimension.ethereal.EtherealEntityAccess;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityEtherealVariantMixin implements EtherealEntityAccess {
    @Unique
    private static final EntityDataAccessor<Boolean> QUARKMOD_ETHEREAL_VARIANT = SynchedEntityData.defineId(
            LivingEntity.class,
            EntityDataSerializers.BOOLEAN
    );

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void quarkmod$initEtherealVariantTracker(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(QUARKMOD_ETHEREAL_VARIANT, false);
    }

    @Override
    public void quarkmod$setEtherealVariant(boolean ethereal) {
        ((LivingEntity) (Object) this).getEntityData().set(QUARKMOD_ETHEREAL_VARIANT, ethereal);
    }

    @Override
    public boolean quarkmod$isEtherealVariant() {
        return ((LivingEntity) (Object) this).getEntityData().get(QUARKMOD_ETHEREAL_VARIANT);
    }
}
