package com.stellarharvest.client;

import com.stellarharvest.client.screen.FleetTerminalScreen;
import com.stellarharvest.network.FleetSyncPayload;
import net.minecraft.client.Minecraft;

/** Client-only handlers. Never reference this class from common code except inside a lambda body. */
public final class ClientPayloadHandler {
    private ClientPayloadHandler() {}

    public static void handleFleetSync(FleetSyncPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof FleetTerminalScreen screen && screen.pos().equals(payload.pos())) {
            screen.update(payload);
        } else if (payload.open()) {
            mc.setScreen(new FleetTerminalScreen(payload));
        }
    }
}
