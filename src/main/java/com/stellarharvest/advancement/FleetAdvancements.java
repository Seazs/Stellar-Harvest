package com.stellarharvest.advancement;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.orbit.Fleet;
import com.stellarharvest.orbit.OrbitalData;
import com.stellarharvest.orbit.Owners;
import com.stellarharvest.registry.ModRegistries;
import com.stellarharvest.registry.ModTriggers;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Checks the fleet advancements: right after a launch or a scan for the owner, and every few seconds for every
 * online player (catches rate changes from assignments, and progress made while they were offline).
 */
@EventBusSubscriber(modid = StellarHarvest.MOD_ID)
public final class FleetAdvancements {
    private static final int CHECK_INTERVAL = 100;

    private FleetAdvancements() {}

    /** Checks every online player managed by {@code owner}. */
    public static void check(MinecraftServer server, UUID owner) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (Owners.ownerOf(player).equals(owner)) check(player);
        }
    }

    public static void check(ServerPlayer player) {
        Fleet fleet = OrbitalData.get(player.server).existing(Owners.ownerOf(player));
        if (fleet == null) return;
        ModTriggers.FLEET.get().trigger(player, FleetTrigger.Stats.of(fleet,
                player.server.registryAccess().registryOrThrow(ModRegistries.ASTEROID)));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % CHECK_INTERVAL != 0) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) check(player);
    }
}
