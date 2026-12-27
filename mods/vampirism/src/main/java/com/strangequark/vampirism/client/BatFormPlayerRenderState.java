package com.strangequark.vampirism.client;

import net.minecraft.client.renderer.entity.state.BatRenderState;

public interface BatFormPlayerRenderState {
    boolean quarkmod_vampirism$isBatForm();

    void quarkmod_vampirism$setBatForm(boolean batForm);

    BatRenderState quarkmod_vampirism$getBatRenderState();
}
