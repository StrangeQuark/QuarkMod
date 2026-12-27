package com.strangequark.ancientexpansion.network;

import com.strangequark.ancientexpansion.AncientExpansionMod;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record EchoProspectorPayload(List<BlockPos> positions) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<EchoProspectorPayload> ID = new CustomPacketPayload.Type<>(AncientExpansionMod.id("echo_prospector"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EchoProspectorPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(256)), EchoProspectorPayload::positions, EchoProspectorPayload::new);

    public EchoProspectorPayload {
        positions = List.copyOf(positions);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
