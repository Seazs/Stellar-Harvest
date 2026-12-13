package com.stellarharvest.network;

import com.stellarharvest.StellarHarvest;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client -> server: set how many robots of {@code tier} work on {@code asteroid}. */
public record SetAllocationPayload(BlockPos pos, ResourceLocation asteroid, int tier, long count) implements CustomPacketPayload {
    public static final Type<SetAllocationPayload> TYPE = new Type<>(StellarHarvest.id("set_allocation"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SetAllocationPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SetAllocationPayload::pos,
            ResourceLocation.STREAM_CODEC, SetAllocationPayload::asteroid,
            ByteBufCodecs.VAR_INT, SetAllocationPayload::tier,
            ByteBufCodecs.VAR_LONG, SetAllocationPayload::count,
            SetAllocationPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
