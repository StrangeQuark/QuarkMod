package com.strangequark.lootexpansion.grappling.client;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

public class GrapplingHookEntityRenderState extends EntityRenderState {
    public final ItemStackRenderState itemRenderState = new ItemStackRenderState();
    public float yaw;
    public float pitch;
    public boolean hooked;
    public boolean hasLine;
    public Direction anchorSide = Direction.UP;
    public Vec3 lineToOwner = Vec3.ZERO;
}
