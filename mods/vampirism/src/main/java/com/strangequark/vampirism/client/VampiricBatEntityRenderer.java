package com.strangequark.vampirism.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.strangequark.vampirism.entity.VampiricBatEntity;
import net.minecraft.client.model.ambient.BatModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.BatRenderState;
import net.minecraft.resources.Identifier;

public class VampiricBatEntityRenderer extends MobRenderer<VampiricBatEntity, BatRenderState, BatModel> {
    private static final float SCALE = 2.0F;
    private static final RenderType EYES = net.minecraft.client.renderer.rendertype.RenderTypes.eyes(VampiricBatEntity.EYES_TEXTURE);

    public VampiricBatEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new BatModel(context.bakeLayer(ModelLayers.BAT)), 0.5F);
        this.addLayer(new VampiricBatEyesFeatureRenderer(this));
    }

    @Override
    public BatRenderState createRenderState() {
        return new BatRenderState();
    }

    @Override
    public void extractRenderState(VampiricBatEntity entity, BatRenderState state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.isResting = entity.isResting();
        state.flyAnimationState.copyFrom(entity.flyAnimationState);
        state.restAnimationState.copyFrom(entity.restAnimationState);
    }

    @Override
    public Identifier getTextureLocation(BatRenderState state) {
        return VampiricBatEntity.TEXTURE;
    }

    @Override
    protected void scale(BatRenderState state, PoseStack matrices) {
        matrices.scale(SCALE, SCALE, SCALE);
    }

    private static class VampiricBatEyesFeatureRenderer extends EyesLayer<BatRenderState, BatModel> {
        private VampiricBatEyesFeatureRenderer(RenderLayerParent<BatRenderState, BatModel> context) {
            super(context);
        }

        @Override
        public RenderType renderType() {
            return EYES;
        }
    }
}
