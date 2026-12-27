package com.strangequark.vampirism.client;

import com.strangequark.vampirism.entity.VampireEntity;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.resources.Identifier;

public class VampireEntityRenderer extends HumanoidMobRenderer<VampireEntity, AvatarRenderState, PlayerModel> {
    public VampireEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.addLayer(new VampirePlayerEyesFeatureRenderer(this, context.bakeLayer(ModelLayers.PLAYER)));
    }

    @Override
    public AvatarRenderState createRenderState() {
        return new AvatarRenderState();
    }

    @Override
    public void extractRenderState(VampireEntity entity, AvatarRenderState state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.skin = new PlayerSkin(new ClientAsset.ResourceTexture(entity.getSkinTexture(), entity.getSkinTexture()),
                null, null, PlayerModelType.WIDE, true);
        state.showHat = true;
        state.showJacket = true;
        state.showLeftPants = true;
        state.showRightPants = true;
        state.showLeftSleeve = true;
        state.showRightSleeve = true;
        state.showCape = false;
        ((VampirePlayerRenderState) state).quarkmod_vampirism$setVampire(true);
    }

    @Override
    public Identifier getTextureLocation(AvatarRenderState state) {
        return state.skin == null ? VampireEntity.DEFAULT_SKIN : state.skin.body().texturePath();
    }
}
