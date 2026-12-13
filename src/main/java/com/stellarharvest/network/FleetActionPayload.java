package com.stellarharvest.network;

import com.stellarharvest.StellarHarvest;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: bulk action on the robots of one tier. */
public record FleetActionPayload(BlockPos pos, int action, int tier) implements CustomPacketPayload {
    /** Spread the free robots of the tier evenly over minable asteroids. */
    public static final int AUTO_ASSIGN = 0;
    /** Unassign every robot of the tier. */
    public static final int CLEAR = 1;

    public static final Type<FleetActionPayload> TYPE = new Type<>(StellarHarvest.id("fleet_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FleetActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, FleetActionPayload::pos,
            ByteBufCodecs.VAR_INT, FleetActionPayload::action,
            ByteBufCodecs.VAR_INT, FleetActionPayload::tier,
            FleetActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
