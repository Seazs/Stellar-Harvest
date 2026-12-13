package com.stellarharvest.orbit;

import java.util.UUID;
import net.minecraft.world.entity.player.Player;

/**
 * Maps players to fleet owners. v1: each player owns their own fleet.
 * The team update (FTB Teams) only needs to change this class.
 */
public final class Owners {
    private Owners() {}

    public static UUID ownerOf(Player player) {
        return player.getUUID();
    }

    public static boolean canManage(Player player, UUID owner) {
        return ownerOf(player).equals(owner) || player.hasPermissions(2);
    }
}
