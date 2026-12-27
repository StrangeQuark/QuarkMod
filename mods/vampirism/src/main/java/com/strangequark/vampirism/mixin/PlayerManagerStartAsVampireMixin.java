package com.strangequark.vampirism.mixin;

import com.strangequark.vampirism.vampire.NewPlayerVampireStarter;
import com.strangequark.vampirism.vampire.VampirismGameRules;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
public abstract class PlayerManagerStartAsVampireMixin {
    @Inject(method = "placeNewPlayer", at = @At("HEAD"))
    private void markNewPlayersForVampireStart(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
        if (VampirismGameRules.startAsVampire(player.level())) {
            PlayerList list = (PlayerList) (Object) this;
            ((NewPlayerVampireStarter) player).quarkmod_vampirism$setShouldStartAsVampire(
                    list.loadPlayerData(new NameAndId(cookie.gameProfile())).isEmpty()
            );
        }
    }
}
