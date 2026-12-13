package com.stellarharvest.registry;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.asteroid.Asteroid;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

public final class ModRegistries {
    /** Datapack registry: data/&lt;ns&gt;/stellarharvest/asteroid/&lt;name&gt;.json (synced to clients). */
    public static final ResourceKey<Registry<Asteroid>> ASTEROID =
            ResourceKey.createRegistryKey(StellarHarvest.id("asteroid"));

    private ModRegistries() {}

    public static void onNewRegistry(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(ASTEROID, Asteroid.CODEC, Asteroid.CODEC);
    }
}
