package com.strangequark.vampirism.entity;

import com.strangequark.vampirism.VampirismMod;
import com.strangequark.vampirism.vampire.VampireData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class VampiricBatEntity extends Bat {
    public static final Identifier TEXTURE = VampirismMod.id("textures/entity/vampiric_bat.png");
    public static final Identifier EYES_TEXTURE = VampirismMod.id("textures/entity/vampiric_bat_eyes.png");

    private static final String FLEE_TICKS_KEY = "FleeTicks";
    private static final String FLEE_FROM_X_KEY = "FleeFromX";
    private static final String FLEE_FROM_Y_KEY = "FleeFromY";
    private static final String FLEE_FROM_Z_KEY = "FleeFromZ";
    private static final int FLEE_DURATION_TICKS = 200;
    private static final double FLEE_PUSH = 0.16D;
    private static final double FLEE_LIFT = 0.09D;
    private static final double PURSUE_RANGE = 32.0D;
    private static final double ATTACK_TRANSFORM_DISTANCE = 4.0D;
    private static final double PURSUE_PUSH = 0.12D;
    public static final double MOVEMENT_DAMPING = 0.85D;
    public static final double MAX_HORIZONTAL_SPEED = 0.75D;
    public static final double MAX_DOWNWARD_SPEED = 0.2D;
    public static final double MAX_UPWARD_SPEED = 0.45D;
    private static final float ATTACK_HEALTH_FRACTION = 0.5F;
    private static final int PASSIVE_HEAL_INTERVAL_TICKS = 20;
    private static final float PASSIVE_HEAL_AMOUNT = 1.0F;

    private int fleeTicks;
    private Vec3 fleeFrom = Vec3.ZERO;

    public VampiricBatEntity(EntityType<? extends Bat> entityType, Level world) {
        super(entityType, world);
    }

    public void startFleeingFrom(LivingEntity threat) {
        this.fleeTicks = FLEE_DURATION_TICKS;
        this.fleeFrom = threat == null ? this.position().subtract(this.getLookAngle()) : threat.position();
        this.setResting(false);
        this.applyFleeVelocity();
    }

    @Override
    protected void customServerAiStep(ServerLevel world) {
        super.customServerAiStep(world);

        if (this.fleeTicks <= 0) {
            this.passiveHeal();
            this.pursueNearbyPlayer(world);
            return;
        }

        this.fleeTicks--;
        this.setResting(false);
        this.applyFleeVelocity();
        this.passiveHeal();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput view) {
        super.addAdditionalSaveData(view);
        view.putInt(FLEE_TICKS_KEY, this.fleeTicks);
        view.putDouble(FLEE_FROM_X_KEY, this.fleeFrom.x);
        view.putDouble(FLEE_FROM_Y_KEY, this.fleeFrom.y);
        view.putDouble(FLEE_FROM_Z_KEY, this.fleeFrom.z);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput view) {
        super.readAdditionalSaveData(view);
        this.fleeTicks = view.getIntOr(FLEE_TICKS_KEY, 0);
        this.fleeFrom = new Vec3(
                view.getDoubleOr(FLEE_FROM_X_KEY, this.getX()),
                view.getDoubleOr(FLEE_FROM_Y_KEY, this.getY()),
                view.getDoubleOr(FLEE_FROM_Z_KEY, this.getZ())
        );
    }

    private void applyFleeVelocity() {
        Vec3 away = this.position().subtract(this.fleeFrom.x, this.getY(), this.fleeFrom.z);
        if (away.horizontalDistanceSqr() < 1.0E-4D) {
            away = this.getLookAngle();
        }

        away = new Vec3(away.x, 0.0D, away.z).normalize();
        Vec3 velocity = this.getDeltaMovement()
                .scale(MOVEMENT_DAMPING)
                .add(away.scale(FLEE_PUSH))
                .add(0.0D, FLEE_LIFT, 0.0D);

        double horizontalSpeed = velocity.horizontalDistance();
        if (horizontalSpeed > MAX_HORIZONTAL_SPEED) {
            double scale = MAX_HORIZONTAL_SPEED / horizontalSpeed;
            velocity = new Vec3(velocity.x * scale, velocity.y, velocity.z * scale);
        }

        this.setDeltaMovement(
                velocity.x,
                Math.clamp(velocity.y, -MAX_DOWNWARD_SPEED, MAX_UPWARD_SPEED),
                velocity.z
        );
    }

    private void pursueNearbyPlayer(ServerLevel world) {
        if (this.getHealth() <= this.getMaxHealth() * ATTACK_HEALTH_FRACTION) {
            return;
        }

        ServerPlayer target = this.findClosestTargetPlayer(world);
        if (target == null) {
            return;
        }

        this.setResting(false);
        if (this.distanceToSqr(target) <= ATTACK_TRANSFORM_DISTANCE * ATTACK_TRANSFORM_DISTANCE) {
            this.transformIntoVampire(target);
            return;
        }

        this.applyPursuitVelocity(target);
    }

    private ServerPlayer findClosestTargetPlayer(ServerLevel world) {
        ServerPlayer closest = null;
        double closestDistance = PURSUE_RANGE * PURSUE_RANGE;

        for (ServerPlayer player : world.getPlayers(this::canPursuePlayer)) {
            double distance = this.distanceToSqr(player);
            if (distance < closestDistance) {
                closest = player;
                closestDistance = distance;
            }
        }

        return closest;
    }

    private boolean canPursuePlayer(ServerPlayer player) {
        return player.isAlive()
                && !player.isCreative()
                && !player.isSpectator()
                && !VampireData.isVampire(player);
    }

    private void applyPursuitVelocity(ServerPlayer target) {
        Vec3 targetPos = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        Vec3 direction = targetPos.subtract(this.position());
        if (direction.lengthSqr() < 1.0E-4D) {
            return;
        }

        direction = direction.normalize();
        Vec3 velocity = this.getDeltaMovement()
                .scale(MOVEMENT_DAMPING)
                .add(direction.scale(PURSUE_PUSH));

        double horizontalSpeed = velocity.horizontalDistance();
        if (horizontalSpeed > MAX_HORIZONTAL_SPEED) {
            double scale = MAX_HORIZONTAL_SPEED / horizontalSpeed;
            velocity = new Vec3(velocity.x * scale, velocity.y, velocity.z * scale);
        }

        this.setDeltaMovement(
                velocity.x,
                Math.clamp(velocity.y, -MAX_DOWNWARD_SPEED, MAX_UPWARD_SPEED),
                velocity.z
        );
    }

    private void passiveHeal() {
        if (this.tickCount % PASSIVE_HEAL_INTERVAL_TICKS == 0 && this.isAlive() && this.getHealth() < this.getMaxHealth()) {
            this.setHealth(Math.min(this.getMaxHealth(), this.getHealth() + PASSIVE_HEAL_AMOUNT));
        }
    }

    private void transformIntoVampire(ServerPlayer target) {
        float remainingHealth = this.getHealth();
        ConversionParams context = ConversionParams.single(this, false, true);
        this.convertTo(ModEntities.VAMPIRE, context, EntitySpawnReason.CONVERSION, vampire -> {
            vampire.setHealth(Math.max(1.0F, Math.min(vampire.getMaxHealth(), remainingHealth)));
            vampire.setTarget(target);
            vampire.setAggressive(true);
        });
    }
}
