package com.strangequark.lootexpansion.grappling.entity;

import com.strangequark.lootexpansion.grappling.item.ModItems;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;

public class GrapplingHookEntity extends AbstractArrow implements ItemSupplier {
    private static final Map<UUID, Integer> ACTIVE_HOOKS = new HashMap<>();
    private static final double DEFAULT_RANGE = 10.0D;
    private static final double HAND_GRAVITY = 0.15D;
    private static final double CROSSBOW_GRAVITY = 0.155D;
    private static final double SLACK_PER_TICK = 0.25D;
    private static final double ROPE_CORRECTION = 0.08D;
    private static final double MAX_ROPE_CORRECTION = 0.12D;
    private static final double REEL_PULL = 0.2D;
    private static final double MAX_REEL_SPEED = 1.2D;
    private static final double REEL_HOLD_RADIUS = 1.0D;
    private static final double MIN_REEL_HOLD_SPEED = 0.08D;
    private static final double REEL_HOLD_CORRECTION = 0.35D;
    private static final double MAX_REEL_HOLD_SPEED = 0.32D;
    private static final double REEL_SETTLE_DISTANCE = REEL_HOLD_RADIUS;
    private static final double REEL_COLLISION_SETTLE_DISTANCE = 2.25D;
    private static final int MIN_REEL_TICKS_BEFORE_COLLISION_SETTLE = 4;
    private static final EntityDataAccessor<Boolean> HOOKED =
            SynchedEntityData.defineId(GrapplingHookEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> REELING =
            SynchedEntityData.defineId(GrapplingHookEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Direction> ANCHOR_SIDE =
            SynchedEntityData.defineId(GrapplingHookEntity.class, EntityDataSerializers.DIRECTION);
    private static final EntityDataAccessor<Integer> OWNER_ID =
            SynchedEntityData.defineId(GrapplingHookEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> HOOK_STACK =
            SynchedEntityData.defineId(GrapplingHookEntity.class, EntityDataSerializers.ITEM_STACK);

    private UseMode useMode = UseMode.HAND;
    private double maxRange = DEFAULT_RANGE;
    private boolean shouldReturnItem;
    private boolean reelTriggered;
    private boolean reelHolding;
    private int reelingTicks;
    private InteractionHand controllerHand = InteractionHand.MAIN_HAND;
    private Vec3 launchPos = Vec3.ZERO;
    private Vec3 anchorPos = Vec3.ZERO;
    private BlockPos anchorBlockPos = BlockPos.ZERO;
    private double ropeLength = DEFAULT_RANGE;
    private ItemStack sourceHookStack = ItemStack.EMPTY;
    private boolean sourceHookDamaged;

    public GrapplingHookEntity(EntityType<GrapplingHookEntity> entityType, Level world) {
        super(entityType, world);
        this.pickup = Pickup.DISALLOWED;
    }

    public GrapplingHookEntity(Level world, LivingEntity owner, ItemStack stack, ItemStack weaponStack) {
        super(ModEntities.GRAPPLING_HOOK, owner, world, stack, weaponStack);
        this.pickup = Pickup.DISALLOWED;
        this.launchPos = owner.getEyePosition();
        this.getEntityData().set(OWNER_ID, owner.getId());
        this.setHookStack(stack);
        this.setBaseDamage(0.0D);
    }

    public static void setActiveHook(Player player, GrapplingHookEntity hook) {
        ACTIVE_HOOKS.put(player.getUUID(), hook.getId());
    }

    public static GrapplingHookEntity getActiveHook(Player player) {
        if (!(player.level() instanceof ServerLevel serverWorld)) {
            return null;
        }

        Integer hookId = ACTIVE_HOOKS.get(player.getUUID());
        if (hookId == null) {
            return null;
        }

        Entity entity = serverWorld.getEntity(hookId);
        if (entity instanceof GrapplingHookEntity hook && !hook.isRemoved() && hook.getOwner() == player) {
            return hook;
        }

        ACTIVE_HOOKS.remove(player.getUUID());
        return null;
    }

    public static boolean releaseActiveHook(Player player, boolean returnItem) {
        GrapplingHookEntity hook = getActiveHook(player);
        if (hook == null) {
            return false;
        }

        hook.release(returnItem);
        return true;
    }

    public void configure(UseMode useMode, double maxRange, boolean shouldReturnItem) {
        this.configure(useMode, maxRange, shouldReturnItem, InteractionHand.MAIN_HAND);
    }

    public void configure(UseMode useMode, double maxRange, boolean shouldReturnItem, InteractionHand controllerHand) {
        this.useMode = useMode;
        this.maxRange = maxRange;
        this.shouldReturnItem = shouldReturnItem;
        this.ropeLength = maxRange;
        this.controllerHand = controllerHand;
        this.setNoGravity(false);
    }

    public void setSourceHookStack(ItemStack sourceHookStack) {
        this.sourceHookStack = ModItems.isGrapplingHook(sourceHookStack) ? sourceHookStack : ItemStack.EMPTY;
    }

    public boolean isHooked() {
        return this.getEntityData().get(HOOKED);
    }

    public boolean isReeling() {
        return this.getEntityData().get(REELING);
    }

    public boolean hasReelBeenTriggered() {
        return this.reelTriggered;
    }

    public boolean isReelCrossbowHook() {
        return this.useMode == UseMode.REEL_CROSSBOW;
    }

    public Direction getAnchorSide() {
        return this.getEntityData().get(ANCHOR_SIDE);
    }

    public int getHookOwnerId() {
        return this.getEntityData().get(OWNER_ID);
    }

    public void startReeling() {
        if (this.isHooked()) {
            this.reelTriggered = true;
            this.reelHolding = false;
            this.reelingTicks = 0;
            this.getEntityData().set(REELING, true);
            Entity owner = this.getOwner();
            if (owner != null) {
                this.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.9F, 1.0F);
            }
        }
    }

    public void release(boolean returnItem) {
        if (!this.level().isClientSide() && returnItem) {
            this.damageSourceHook();
            if (this.shouldReturnItem) {
                this.returnHookItem();
            }
        }
        this.discard();
    }

    @Override
    public void tick() {
        if (this.launchPos == Vec3.ZERO) {
            this.launchPos = this.position();
        }

        if (!this.level().isClientSide()) {
            this.claimOrDiscardDuplicate();
            if (this.isRemoved()) {
                return;
            }

            if (!this.isControllerStillHeld()) {
                this.release(true);
                return;
            }
        }

        if (!this.level().isClientSide() && !this.isHooked() && this.launchPos.distanceToSqr(this.position()) > this.maxRange * this.maxRange) {
            this.release(true);
            return;
        }

        super.tick();

        if (!this.level().isClientSide() && this.isHooked()) {
            if (this.level().getBlockState(this.anchorBlockPos).isAir()) {
                this.release(true);
                return;
            }
            this.applyTether();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult blockHitResult) {
        if (this.isHooked()) {
            return;
        }

        super.onHitBlock(blockHitResult);
        this.getEntityData().set(HOOKED, true);
        this.getEntityData().set(REELING, false);
        this.anchorPos = blockHitResult.getLocation();
        this.anchorBlockPos = blockHitResult.getBlockPos();
        this.getEntityData().set(ANCHOR_SIDE, blockHitResult.getDirection());
        this.ropeLength = Math.min(this.maxRange, this.anchorPos.distanceTo(this.getOwnerPos()));
        this.setDeltaMovement(Vec3.ZERO);
        this.setNoGravity(true);
        this.playSound(SoundEvents.CHAIN.placeSound().orElseThrow(), 0.8F, 1.35F);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return false;
    }

    @Override
    protected double getDefaultGravity() {
        if (this.isHooked()) {
            return 0.0D;
        }

        return this.useMode == UseMode.HAND ? HAND_GRAVITY : CROSSBOW_GRAVITY;
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.IRON_GRAPPLING_HOOK);
    }

    @Override
    public ItemStack getItem() {
        return this.getEntityData().get(HOOK_STACK);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HOOKED, false);
        builder.define(REELING, false);
        builder.define(ANCHOR_SIDE, Direction.UP);
        builder.define(OWNER_ID, -1);
        builder.define(HOOK_STACK, new ItemStack(ModItems.IRON_GRAPPLING_HOOK));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput view) {
        super.addAdditionalSaveData(view);
        view.putString("UseMode", this.useMode.name());
        view.putDouble("MaxRange", this.maxRange);
        view.putBoolean("ShouldReturnItem", this.shouldReturnItem);
        view.putBoolean("ReelTriggered", this.reelTriggered);
        view.putBoolean("ReelHolding", this.reelHolding);
        view.putInt("ReelingTicks", this.reelingTicks);
        view.putString("ControllerHand", this.controllerHand.name());
        view.putBoolean("Hooked", this.isHooked());
        view.putBoolean("Reeling", this.isReeling());
        view.putString("HookItem", BuiltInRegistries.ITEM.getKey(this.getItem().getItem()).toString());
        view.putDouble("LaunchX", this.launchPos.x);
        view.putDouble("LaunchY", this.launchPos.y);
        view.putDouble("LaunchZ", this.launchPos.z);
        view.putDouble("AnchorX", this.anchorPos.x);
        view.putDouble("AnchorY", this.anchorPos.y);
        view.putDouble("AnchorZ", this.anchorPos.z);
        view.putInt("AnchorBlockX", this.anchorBlockPos.getX());
        view.putInt("AnchorBlockY", this.anchorBlockPos.getY());
        view.putInt("AnchorBlockZ", this.anchorBlockPos.getZ());
        view.putString("AnchorSide", this.getAnchorSide().getSerializedName());
        view.putDouble("RopeLength", this.ropeLength);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput view) {
        super.readAdditionalSaveData(view);
        this.useMode = UseMode.byName(view.getStringOr("UseMode", UseMode.HAND.name()));
        this.maxRange = view.getDoubleOr("MaxRange", DEFAULT_RANGE);
        this.shouldReturnItem = view.getBooleanOr("ShouldReturnItem", false);
        this.reelTriggered = view.getBooleanOr("ReelTriggered", false);
        this.reelHolding = view.getBooleanOr("ReelHolding", false);
        this.reelingTicks = view.getIntOr("ReelingTicks", 0);
        this.controllerHand = readControllerHand(view);
        this.getEntityData().set(HOOKED, view.getBooleanOr("Hooked", false));
        this.getEntityData().set(REELING, view.getBooleanOr("Reeling", false));
        this.setHookStack(readHookStack(view));
        this.launchPos = new Vec3(
                view.getDoubleOr("LaunchX", this.getX()),
                view.getDoubleOr("LaunchY", this.getY()),
                view.getDoubleOr("LaunchZ", this.getZ())
        );
        this.anchorPos = new Vec3(
                view.getDoubleOr("AnchorX", this.getX()),
                view.getDoubleOr("AnchorY", this.getY()),
                view.getDoubleOr("AnchorZ", this.getZ())
        );
        this.anchorBlockPos = new BlockPos(
                view.getIntOr("AnchorBlockX", this.getBlockX()),
                view.getIntOr("AnchorBlockY", this.getBlockY()),
                view.getIntOr("AnchorBlockZ", this.getBlockZ())
        );
        Direction savedSide = Direction.byName(view.getStringOr("AnchorSide", Direction.UP.getSerializedName()));
        this.getEntityData().set(ANCHOR_SIDE, savedSide == null ? Direction.UP : savedSide);
        this.ropeLength = view.getDoubleOr("RopeLength", this.maxRange);
        this.setNoGravity(this.isHooked());
    }

    @Override
    public void onClientRemoval() {
        this.unregisterActiveHook();
        super.onClientRemoval();
    }

    private void applyTether() {
        Entity owner = this.getOwner();
        if (!(owner instanceof Player player) || player.isRemoved()) {
            this.release(false);
            return;
        }

        boolean givingSlack = player.isShiftKeyDown();
        if (givingSlack) {
            this.giveSlack();
            if (this.reelHolding) {
                this.reelHolding = false;
            }
        }

        if (this.reelHolding) {
            this.holdReeledPlayer(player);
            return;
        }

        Vec3 playerAnchor = player.getEyePosition();
        Vec3 toAnchor = this.anchorPos.subtract(playerAnchor);
        double distance = toAnchor.length();
        if (distance < 0.01D) {
            return;
        }

        Vec3 direction = toAnchor.normalize();
        Vec3 velocity = player.getDeltaMovement();
        boolean changedVelocity = false;

        if (this.isReeling()) {
            this.reelingTicks++;

            if (distance <= REEL_SETTLE_DISTANCE || this.shouldSettleAfterCollision(player, distance)) {
                settleAtAnchor(player, velocity);
                return;
            }

            double radialSpeed = velocity.dot(direction);
            if (radialSpeed < 0.0D) {
                velocity = velocity.subtract(direction.scale(radialSpeed));
                radialSpeed = 0.0D;
            }

            double pull = Math.max(0.0D, Math.min(REEL_PULL, MAX_REEL_SPEED - radialSpeed));
            if (pull > 0.0D) {
                velocity = velocity.add(direction.scale(pull));
                changedVelocity = true;
            }
        } else {
            double stretch = Math.max(0.0D, distance - this.ropeLength);
            if (stretch > 0.0D) {
                if (givingSlack) {
                    velocity = this.applySlackTether(velocity, direction, stretch);
                } else {
                    double radialSpeed = velocity.dot(direction);
                    if (radialSpeed < 0.0D) {
                        velocity = velocity.subtract(direction.scale(radialSpeed));
                    }
                    velocity = velocity.add(direction.scale(Math.min(stretch * ROPE_CORRECTION, MAX_ROPE_CORRECTION)));
                }
                changedVelocity = true;
            }
        }

        if (changedVelocity) {
            player.setDeltaMovement(velocity);
            player.syncVelocity = true;
            player.fallDistance = 0.0D;
        }
    }

    private boolean shouldSettleAfterCollision(Player player, double distance) {
        return this.reelingTicks >= MIN_REEL_TICKS_BEFORE_COLLISION_SETTLE
                && distance <= REEL_COLLISION_SETTLE_DISTANCE
                && this.isBlockedByAnchorSurface(player);
    }

    private void settleAtAnchor(Player player, Vec3 velocity) {
        this.reelHolding = this.useMode == UseMode.REEL_CROSSBOW && this.reelTriggered;
        if (this.reelHolding) {
            this.ropeLength = Math.min(this.ropeLength, REEL_HOLD_RADIUS);
        }

        if (this.isBlockedByAnchorSurface(player)) {
            velocity = this.removeVelocityIntoAnchorSurface(velocity);
        }

        player.setDeltaMovement(velocity);
        player.syncVelocity = true;
        player.fallDistance = 0.0D;
        this.getEntityData().set(REELING, false);
    }

    private void holdReeledPlayer(Player player) {
        Vec3 playerAnchor = player.getEyePosition();
        Vec3 toAnchor = this.anchorPos.subtract(playerAnchor);
        double distance = toAnchor.length();
        if (distance < 0.01D) {
            player.fallDistance = 0.0D;
            return;
        }

        Vec3 velocity = player.getDeltaMovement();
        double stretch = distance - REEL_HOLD_RADIUS;
        if (stretch > 0.0D) {
            Vec3 direction = toAnchor.normalize();
            double radialSpeed = velocity.dot(direction);
            double targetInwardSpeed = Math.min(MAX_REEL_HOLD_SPEED, Math.max(MIN_REEL_HOLD_SPEED, stretch * REEL_HOLD_CORRECTION));
            if (radialSpeed < targetInwardSpeed) {
                velocity = velocity.add(direction.scale(targetInwardSpeed - radialSpeed));
            }

            if (this.isBlockedByAnchorSurface(player)) {
                velocity = this.removeVelocityIntoAnchorSurface(velocity);
            }
            player.setDeltaMovement(velocity);
            player.syncVelocity = true;
        }

        player.fallDistance = 0.0D;
    }

    private void giveSlack() {
        this.ropeLength = Math.min(this.maxRange, this.ropeLength + SLACK_PER_TICK);
    }

    private Vec3 applySlackTether(Vec3 velocity, Vec3 direction, double stretch) {
        double radialSpeed = velocity.dot(direction);
        double maxOutwardSpeed = -SLACK_PER_TICK;
        if (radialSpeed < maxOutwardSpeed) {
            velocity = velocity.add(direction.scale(maxOutwardSpeed - radialSpeed));
        }

        double excessStretch = stretch - SLACK_PER_TICK;
        if (excessStretch > 0.0D) {
            velocity = velocity.add(direction.scale(Math.min(excessStretch * ROPE_CORRECTION, MAX_ROPE_CORRECTION)));
        }

        return velocity;
    }

    private boolean isBlockedByAnchorSurface(Player player) {
        return player.horizontalCollision || (player.verticalCollision && !player.onGround());
    }

    private Vec3 removeVelocityIntoAnchorSurface(Vec3 velocity) {
        Vec3 surfaceNormal = this.getAnchorSide().getUnitVec3();
        double surfaceSpeed = velocity.dot(surfaceNormal);
        return surfaceSpeed < 0.0D ? velocity.subtract(surfaceNormal.scale(surfaceSpeed)) : velocity;
    }

    private Vec3 getOwnerPos() {
        Entity owner = this.getOwner();
        return owner == null ? this.position() : owner.getEyePosition();
    }

    private boolean isControllerStillHeld() {
        Entity owner = this.getOwner();
        if (!(owner instanceof Player player)) {
            return true;
        }

        ItemStack controllerStack = player.getItemInHand(this.controllerHand);
        ItemStack weaponStack = this.getWeaponItem();
        if (this.useMode == UseMode.REEL_CROSSBOW) {
            return controllerStack.is(ModItems.GRAPPLING_CROSSBOW);
        }

        if (this.useMode == UseMode.HAND) {
            return ModItems.isGrapplingHook(controllerStack)
                    && (weaponStack.isEmpty() || controllerStack.is(weaponStack.getItem()));
        }

        return true;
    }

    private static InteractionHand readControllerHand(ValueInput view) {
        try {
            return InteractionHand.valueOf(view.getStringOr("ControllerHand", InteractionHand.MAIN_HAND.name()));
        } catch (IllegalArgumentException exception) {
            return InteractionHand.MAIN_HAND;
        }
    }

    private void returnHookItem() {
        Entity owner = this.getOwner();
        if (owner instanceof Player player) {
            player.getInventory().placeItemBackInInventory(this.getItem().copyWithCount(1), net.minecraft.util.Prediction.SERVER_ONLY);
            this.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.6F, 1.2F);
        }
    }

    private void damageSourceHook() {
        if (this.sourceHookDamaged) {
            return;
        }

        this.sourceHookDamaged = true;
        Entity owner = this.getOwner();
        if (!(owner instanceof ServerPlayer player)) {
            return;
        }

        ItemStack stack = this.findSourceHookStack(player);
        if (stack.isEmpty()) {
            return;
        }

        InteractionHand heldHand = this.getHeldHand(player, stack);
        stack.hurtAndBreak(1, player.level(), player, item -> {
            if (heldHand != null) {
                player.onEquippedItemBroken(item, heldHand.asEquipmentSlot());
            }
        });
        player.getInventory().setChanged();
    }

    private ItemStack findSourceHookStack(Player player) {
        ItemStack byReference = this.findHookStack(player, stack -> stack == this.sourceHookStack);
        if (!byReference.isEmpty()) {
            return byReference;
        }

        ItemStack controllerStack = player.getItemInHand(this.controllerHand);
        if (this.matchesLaunchedHook(controllerStack)) {
            return controllerStack;
        }

        return this.findHookStack(player, this::matchesLaunchedHook);
    }

    private ItemStack findHookStack(Player player, Predicate<ItemStack> predicate) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (predicate.test(stack)) {
                return stack;
            }
        }

        return ItemStack.EMPTY;
    }

    private boolean matchesLaunchedHook(ItemStack stack) {
        return ModItems.isGrapplingHook(stack) && ItemStack.isSameItemSameComponents(stack, this.getItem());
    }

    private InteractionHand getHeldHand(Player player, ItemStack stack) {
        if (player.getMainHandItem() == stack) {
            return InteractionHand.MAIN_HAND;
        }

        if (player.getOffhandItem() == stack) {
            return InteractionHand.OFF_HAND;
        }

        return null;
    }

    private void setHookStack(ItemStack stack) {
        ItemStack hookStack = ModItems.isGrapplingHook(stack) ? stack.copyWithCount(1) : new ItemStack(ModItems.IRON_GRAPPLING_HOOK);
        this.setPickupItemStack(hookStack);
        this.getEntityData().set(HOOK_STACK, hookStack);
    }

    private static ItemStack readHookStack(ValueInput view) {
        String hookItemId = view.getStringOr("HookItem", BuiltInRegistries.ITEM.getKey(ModItems.IRON_GRAPPLING_HOOK).toString());
        try {
            Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(hookItemId));
            ItemStack stack = new ItemStack(item);
            return ModItems.isGrapplingHook(stack) ? stack : new ItemStack(ModItems.IRON_GRAPPLING_HOOK);
        } catch (RuntimeException exception) {
            return new ItemStack(ModItems.IRON_GRAPPLING_HOOK);
        }
    }

    private void claimOrDiscardDuplicate() {
        Entity owner = this.getOwner();
        if (!(owner instanceof Player player)) {
            return;
        }

        Integer activeId = ACTIVE_HOOKS.get(player.getUUID());
        if (activeId == null) {
            ACTIVE_HOOKS.put(player.getUUID(), this.getId());
            return;
        }

        if (activeId != this.getId()) {
            Entity activeEntity = ((ServerLevel) this.level()).getEntity(activeId);
            if (activeEntity instanceof GrapplingHookEntity activeHook && !activeHook.isRemoved()) {
                this.discard();
            } else {
                ACTIVE_HOOKS.put(player.getUUID(), this.getId());
            }
        }
    }

    private void unregisterActiveHook() {
        Entity owner = this.getOwner();
        if (owner instanceof Player player) {
            Integer activeId = ACTIVE_HOOKS.get(player.getUUID());
            if (activeId != null && activeId == this.getId()) {
                ACTIVE_HOOKS.remove(player.getUUID());
            }
        }
    }

    public enum UseMode {
        HAND,
        CROSSBOW,
        REEL_CROSSBOW;

        private static UseMode byName(String name) {
            for (UseMode mode : values()) {
                if (mode.name().equals(name)) {
                    return mode;
                }
            }
            return HAND;
        }
    }
}
