package com.strangequark.vampirism.mixin.client;

import com.strangequark.vampirism.client.FeedingPlayerRenderState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class BipedEntityModelFeedingPoseMixin {
    @Shadow
    @Final
    public ModelPart head;

    @Shadow
    @Final
    public ModelPart body;

    @Shadow
    @Final
    public ModelPart rightArm;

    @Shadow
    @Final
    public ModelPart leftArm;

    @Shadow
    @Final
    public ModelPart rightLeg;

    @Shadow
    @Final
    public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void quarkmod_vampirism$applyFeedingPose(HumanoidRenderState state, CallbackInfo ci) {
        if (!(state instanceof FeedingPlayerRenderState feedingState)) {
            return;
        }

        boolean directFeeding = feedingState.quarkmod_vampirism$isDirectFeeding();
        boolean siphoningBlood = feedingState.quarkmod_vampirism$isSiphoningBlood();
        if (!directFeeding && !siphoningBlood) {
            return;
        }

        float breath = Mth.sin(state.ageInTicks * 0.42F) * 0.035F;
        float pull = Mth.sin(state.ageInTicks * 1.2F) * 0.025F;
        float lean = directFeeding ? 0.7F : 0.48F;

        this.body.xRot = lean + breath;
        this.body.yRot *= 0.35F;
        this.body.y += 1.2F;
        this.body.z -= 0.7F;

        float headPitchOffset = directFeeding ? 0.72F : 0.38F;
        this.head.xRot = Math.clamp(this.head.xRot + headPitchOffset + pull, 0.38F, 1.08F);
        this.head.yRot *= 0.35F;
        this.head.y += 0.9F;
        this.head.z -= 1.0F;

        if (directFeeding) {
            this.rightArm.xRot = -1.15F + breath;
            this.rightArm.yRot = -0.42F;
            this.rightArm.zRot = 0.16F;

            this.leftArm.xRot = -1.1F - breath;
            this.leftArm.yRot = 0.42F;
            this.leftArm.zRot = -0.16F;
        } else {
            this.rightArm.xRot = -1.28F + breath;
            this.rightArm.yRot = -0.22F;
            this.rightArm.zRot = 0.04F;

            this.leftArm.xRot = -1.16F - breath;
            this.leftArm.yRot = 0.22F;
            this.leftArm.zRot = -0.04F;
        }

        this.rightArm.y += 0.7F;
        this.rightArm.z -= 0.9F;
        this.leftArm.y += 0.7F;
        this.leftArm.z -= 0.9F;

        this.rightLeg.xRot *= 0.2F;
        this.rightLeg.yRot = 0.08F;
        this.rightLeg.zRot = 0.04F;
        this.leftLeg.xRot *= 0.2F;
        this.leftLeg.yRot = -0.08F;
        this.leftLeg.zRot = -0.04F;
    }
}
