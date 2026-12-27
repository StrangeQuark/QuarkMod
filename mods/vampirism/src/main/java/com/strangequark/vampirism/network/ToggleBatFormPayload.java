package com.strangequark.vampirism.network;

import com.strangequark.vampirism.VampirismMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ToggleBatFormPayload() implements CustomPacketPayload {
    public static final Type<ToggleBatFormPayload> ID = new Type<>(VampirismMod.id("toggle_bat_form"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ToggleBatFormPayload> CODEC =
            StreamCodec.unit(new ToggleBatFormPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
