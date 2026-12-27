package com.strangequark.vampirism.vampire;

import net.minecraft.server.level.ServerPlayer;

public interface NewPlayerVampireStarter {
    boolean quarkmod_vampirism$shouldStartAsVampire();

    void quarkmod_vampirism$setShouldStartAsVampire(boolean shouldStartAsVampire);

    static boolean shouldStartAsVampire(ServerPlayer player) {
        return player instanceof NewPlayerVampireStarter starter && starter.quarkmod_vampirism$shouldStartAsVampire();
    }

    static void clear(ServerPlayer player) {
        if (player instanceof NewPlayerVampireStarter starter) {
            starter.quarkmod_vampirism$setShouldStartAsVampire(false);
        }
    }
}
