package com.strangequark.vampirism.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.strangequark.vampirism.vampire.CoffinSleepHandler;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.ClockTimeMarker;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerLevel.class)
public abstract class ServerWorldCoffinSleepMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/clock/ServerClockManager;moveToTimeMarker(Lnet/minecraft/core/Holder;Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/world/clock/ServerClockManager$MoveResult;"))
    private ServerClockManager.MoveResult wakeCoffinSleepersAtNight(ServerClockManager manager, Holder<WorldClock> clock,
                                                                   ResourceKey<ClockTimeMarker> marker, Operation<ServerClockManager.MoveResult> original) {
        ServerLevel world = (ServerLevel) (Object) this;
        if (world.players().stream().anyMatch(CoffinSleepHandler::isCoffinSleeper)) {
            manager.setTotalTicks(clock, CoffinSleepHandler.nextNightTime(manager.getInstance(clock).totalTicks()));
            return ServerClockManager.MoveResult.MOVED;
        }
        return original.call(manager, clock, marker);
    }
}
