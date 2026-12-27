package com.strangequark.vampirism.mixin;

import com.mojang.serialization.Dynamic;
import net.minecraft.util.datafix.fixes.GameRuleRegistryFix;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRuleRegistryFix.class)
public abstract class LegacyVampirismGameRuleMixin {
    @Inject(method = "lambda$makeRule$2", at = @At("RETURN"), cancellable = true)
    private static void quarkmod_vampirism$renameStartAsVampireRule(Dynamic<?> oldRules, CallbackInfoReturnable<Dynamic<?>> cir) {
        cir.setReturnValue(cir.getReturnValue().renameAndFixField(
                "quarkmodStartAsVampire",
                "quarkmod:start_as_vampire",
                value -> value.createBoolean(Boolean.parseBoolean(value.asString("false")))
        ));
    }
}
