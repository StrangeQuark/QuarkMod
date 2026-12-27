package com.strangequark.vampirism.mixin.client;

import com.strangequark.vampirism.client.BatFormPlayerRenderState;
import com.strangequark.vampirism.client.FeedingPlayerRenderState;
import com.strangequark.vampirism.client.VampirePlayerRenderState;
import net.minecraft.client.renderer.entity.state.BatRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
public abstract class PlayerEntityRenderStateBatFormMixin implements BatFormPlayerRenderState, FeedingPlayerRenderState, VampirePlayerRenderState {
    @Unique
    private boolean quarkmod_vampirism$batForm;

    @Unique
    private boolean quarkmod_vampirism$vampire;

    @Unique
    private boolean quarkmod_vampirism$directFeeding;

    @Unique
    private boolean quarkmod_vampirism$siphoningBlood;

    @Unique
    private final BatRenderState quarkmod_vampirism$batRenderState = new BatRenderState();

    @Override
    public boolean quarkmod_vampirism$isBatForm() {
        return this.quarkmod_vampirism$batForm;
    }

    @Override
    public void quarkmod_vampirism$setBatForm(boolean batForm) {
        this.quarkmod_vampirism$batForm = batForm;
    }

    @Override
    public BatRenderState quarkmod_vampirism$getBatRenderState() {
        return this.quarkmod_vampirism$batRenderState;
    }

    @Override
    public boolean quarkmod_vampirism$isVampire() {
        return this.quarkmod_vampirism$vampire;
    }

    @Override
    public void quarkmod_vampirism$setVampire(boolean vampire) {
        this.quarkmod_vampirism$vampire = vampire;
    }

    @Override
    public boolean quarkmod_vampirism$isDirectFeeding() {
        return this.quarkmod_vampirism$directFeeding;
    }

    @Override
    public void quarkmod_vampirism$setDirectFeeding(boolean directFeeding) {
        this.quarkmod_vampirism$directFeeding = directFeeding;
    }

    @Override
    public boolean quarkmod_vampirism$isSiphoningBlood() {
        return this.quarkmod_vampirism$siphoningBlood;
    }

    @Override
    public void quarkmod_vampirism$setSiphoningBlood(boolean siphoningBlood) {
        this.quarkmod_vampirism$siphoningBlood = siphoningBlood;
    }
}
