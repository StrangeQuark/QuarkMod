package com.strangequark.lootexpansion.grappling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.strangequark.lootexpansion.grappling.entity.GrapplingHookEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

public class GrapplingHookEntityRenderer extends EntityRenderer<GrapplingHookEntity, GrapplingHookEntityRenderState> {
    private static final int LINE_SEGMENTS = 16;
    private static final int ROPE_COLOR = 0xFF3A2A1A;
    private static final float HOOK_SCALE = 0.45F;
    private final ItemModelResolver itemModelManager;

    public GrapplingHookEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemModelManager = context.getItemModelResolver();
        this.shadowRadius = 0.0F;
    }

    @Override
    public void submit(GrapplingHookEntityRenderState state, PoseStack matrices, SubmitNodeCollector collector, CameraRenderState camera) {
        matrices.pushPose();
        if (state.hooked) {
            Vec3 normal = state.anchorSide.getUnitVec3();
            matrices.translate(normal.x * 0.06D, normal.y * 0.06D, normal.z * 0.06D);
        }
        matrices.rotate(Axis.YP.rotationDegrees(state.yaw - 90.0F));
        matrices.rotate(Axis.ZP.rotationDegrees(state.pitch));
        matrices.scale(HOOK_SCALE, HOOK_SCALE, HOOK_SCALE);
        state.itemRenderState.submit(matrices, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        matrices.popPose();

        if (state.hasLine) {
            Vec3 line = state.lineToOwner;
            collector.submitCustomGeometry(matrices, RenderTypes.lines(), (pose, vertices) -> renderLine(line, pose, vertices));
        }

        super.submit(state, matrices, collector, camera);
    }

    @Override
    public GrapplingHookEntityRenderState createRenderState() {
        return new GrapplingHookEntityRenderState();
    }

    @Override
    public void extractRenderState(GrapplingHookEntity entity, GrapplingHookEntityRenderState state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        this.itemModelManager.updateForNonLiving(state.itemRenderState, entity.getItem(), ItemDisplayContext.GROUND, entity);
        state.hooked = entity.isHooked();

        if (entity.isHooked()) {
            Direction side = entity.getAnchorSide();
            state.anchorSide = side;
            state.yaw = side.getAxis().isHorizontal() ? side.toYRot() : entity.getYRot(tickDelta);
            state.pitch = side == Direction.UP ? -90.0F : side == Direction.DOWN ? 90.0F : 0.0F;
        } else {
            state.anchorSide = Direction.UP;
            state.yaw = entity.getYRot(tickDelta);
            state.pitch = entity.getXRot(tickDelta);
        }

        Entity owner = entity.getOwner();
        if (owner == null && entity.getHookOwnerId() != -1) {
            owner = entity.level().getEntity(entity.getHookOwnerId());
        }
        if (owner == null) {
            state.hasLine = false;
            state.lineToOwner = Vec3.ZERO;
            return;
        }

        Vec3 hookPos = entity.getPosition(tickDelta).add(0.0D, entity.getBbHeight() * 0.45D, 0.0D);
        Vec3 ownerPos = owner.getRopeHoldPosition(tickDelta);
        state.lineToOwner = ownerPos.subtract(hookPos);
        state.hasLine = true;
    }

    @Override
    protected boolean affectedByCulling(GrapplingHookEntity entity) {
        return false;
    }

    private static void renderLine(Vec3 line, PoseStack.Pose pose, VertexConsumer vertices) {
        float sag = Math.clamp((float) line.length() * 0.015F, 0.02F, 0.16F);
        Vec3 start = Vec3.ZERO;
        for (int segment = 1; segment <= LINE_SEGMENTS; segment++) {
            float progress = (float) segment / LINE_SEGMENTS;
            Vec3 end = line.scale(progress).add(0.0, -sag * Mth.sin(progress * Mth.PI), 0.0);
            Vec3 tangent = end.subtract(start).normalize();
            ropeVertex(vertices, pose, start, tangent);
            ropeVertex(vertices, pose, end, tangent);
            start = end;
        }
    }

    private static void ropeVertex(VertexConsumer vertices, PoseStack.Pose pose, Vec3 pos, Vec3 tangent) {
        vertices.addVertex(pose, (float) pos.x, (float) pos.y, (float) pos.z)
                .setColor(ROPE_COLOR)
                .setNormal(pose, (float) tangent.x, (float) tangent.y, (float) tangent.z)
                .setLineWidth(2.0F);
    }
}
