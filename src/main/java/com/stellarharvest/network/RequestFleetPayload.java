package com.stellarharvest.network;

import com.stellarharvest.StellarHarvest;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: refresh the terminal screen. */
public record RequestFleetPayload(BlockPos pos) implements CustomPacketPayload {
    public static final Type<RequestFleetPayload> TYPE = new Type<>(StellarHarvest.id("request_fleet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RequestFleetPayload> STREAM_CODEC =
            StreamCodec.composite(BlockPos.STREAM_CODEC, RequestFleetPayload::pos, RequestFleetPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
