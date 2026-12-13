package com.stellarharvest.registry;

import com.stellarharvest.StellarHarvest;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents REGISTER =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, StellarHarvest.MOD_ID);

    /** Asteroid targeted by a targeting beacon. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> TARGET =
            REGISTER.registerComponentType("target", b -> b
                    .persistent(ResourceLocation.CODEC)
                    .networkSynchronized(ResourceLocation.STREAM_CODEC));

    private ModDataComponents() {}
}
