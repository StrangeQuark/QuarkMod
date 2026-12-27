package com.strangequark.dreamdimension.network;

import com.strangequark.dreamdimension.DreamDimensionMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record DreamTransitionPayload(int durationTicks) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<DreamTransitionPayload> ID = new CustomPacketPayload.Type<>(DreamDimensionMod.id("dream_transition"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DreamTransitionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            DreamTransitionPayload::durationTicks,
            DreamTransitionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
