package com.strangequark.vampirism.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.strangequark.vampirism.VampirismMod;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;

public class VampirePlayerEyesFeatureRenderer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final RenderType EYES = RenderTypes.eyes(VampirismMod.id("textures/entity/player_vampire_eyes.png"));

    private final ModelPart eyes;

    public VampirePlayerEyesFeatureRenderer(RenderLayerParent<AvatarRenderState, PlayerModel> context, ModelPart root) {
        super(context);
        this.eyes = root.getChild("head");
        this.eyes.loadPose(PartPose.ZERO);
        this.eyes.getChild("hat").visible = false;
    }

    @Override
    public void submit(PoseStack matrices, SubmitNodeCollector collector, int light,
                       AvatarRenderState state, float limbAngle, float limbDistance) {
        if (!((VampirePlayerRenderState) state).quarkmod_vampirism$isVampire() || state.isInvisible) {
            return;
        }

        matrices.pushPose();
        this.getParentModel().head.translateAndRotate(matrices);
        collector.submitModelPart(this.eyes, matrices, EYES, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, null);
        matrices.popPose();
    }
}
