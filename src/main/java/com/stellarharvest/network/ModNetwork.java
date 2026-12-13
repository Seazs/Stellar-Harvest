package com.stellarharvest.network;

import com.stellarharvest.Tiers;
import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.block.entity.FleetTerminalBlockEntity;
import com.stellarharvest.client.ClientPayloadHandler;
import com.stellarharvest.orbit.Fleet;
import com.stellarharvest.orbit.FleetMath;
import com.stellarharvest.orbit.OrbitalData;
import com.stellarharvest.orbit.Owners;
import com.stellarharvest.registry.ModRegistries;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetwork {
    private ModNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        // Lambda (not method reference) so the client class is only loaded when the handler runs on the client.
        registrar.playToClient(FleetSyncPayload.TYPE, FleetSyncPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleFleetSync(payload));
        registrar.playToServer(RequestFleetPayload.TYPE, RequestFleetPayload.STREAM_CODEC, ModNetwork::handleRequest);
        registrar.playToServer(SetAllocationPayload.TYPE, SetAllocationPayload.STREAM_CODEC, ModNetwork::handleSetAllocation);
        registrar.playToServer(FleetActionPayload.TYPE, FleetActionPayload.STREAM_CODEC, ModNetwork::handleAction);
    }

    private static void handleRequest(RequestFleetPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player
                && player.level().getBlockEntity(payload.pos()) instanceof FleetTerminalBlockEntity terminal
                && terminal.isWithinReach(player)) {
            PacketDistributor.sendToPlayer(player, FleetSyncPayload.build(player, terminal, false));
        }
    }

    private static void handleSetAllocation(SetAllocationPayload payload, IPayloadContext context) {
        FleetTerminalBlockEntity terminal = editableTerminal(context, payload.pos());
        if (terminal == null || !Tiers.isValid(payload.tier())) return;
        ServerPlayer player = (ServerPlayer) context.player();
        Registry<Asteroid> registry = player.server.registryAccess().registryOrThrow(ModRegistries.ASTEROID);
        ResourceLocation id = payload.asteroid();
        Asteroid asteroid = registry.get(id);
        OrbitalData data = OrbitalData.get(player.server);
        Fleet fleet = data.fleet(terminal.owner());
        if (asteroid == null || !fleet.isUnlocked(id) || asteroid.tier() > payload.tier()) return;
        fleet.setAssigned(id, payload.tier(), payload.count());
        data.setDirty();
        PacketDistributor.sendToPlayer(player, FleetSyncPayload.build(player, terminal, false));
    }

    private static void handleAction(FleetActionPayload payload, IPayloadContext context) {
        FleetTerminalBlockEntity terminal = editableTerminal(context, payload.pos());
        if (terminal == null || !Tiers.isValid(payload.tier())) return;
        ServerPlayer player = (ServerPlayer) context.player();
        Registry<Asteroid> registry = player.server.registryAccess().registryOrThrow(ModRegistries.ASTEROID);
        OrbitalData data = OrbitalData.get(player.server);
        Fleet fleet = data.fleet(terminal.owner());
        switch (payload.action()) {
            case FleetActionPayload.AUTO_ASSIGN -> FleetMath.autoAssign(fleet, registry, payload.tier());
            case FleetActionPayload.CLEAR -> fleet.unlocked().forEach(id -> fleet.setAssigned(id, payload.tier(), 0));
            default -> {
                return;
            }
        }
        data.setDirty();
        PacketDistributor.sendToPlayer(player, FleetSyncPayload.build(player, terminal, false));
    }

    @Nullable
    private static FleetTerminalBlockEntity editableTerminal(IPayloadContext context, BlockPos pos) {
        if (context.player() instanceof ServerPlayer player
                && player.level().getBlockEntity(pos) instanceof FleetTerminalBlockEntity terminal
                && terminal.isWithinReach(player)
                && terminal.owner() != null
                && Owners.canManage(player, terminal.owner())) {
            return terminal;
        }
        return null;
    }
}
