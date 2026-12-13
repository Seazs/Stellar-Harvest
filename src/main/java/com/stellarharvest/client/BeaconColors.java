package com.stellarharvest.client;

import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.asteroid.AsteroidShape;
import com.stellarharvest.item.TargetingBeaconItem;
import com.stellarharvest.registry.ModItems;
import com.stellarharvest.registry.ModRegistries;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Client-only: per-asteroid icon shape (item property) and color (tint of layer 1) of targeting beacons. */
public final class BeaconColors {
    private BeaconColors() {}

    public static void registerProperties() {
        ItemProperties.register(ModItems.TARGETING_BEACON.get(), AsteroidShape.ICON_PROPERTY, (stack, level, entity, seed) -> {
            Asteroid asteroid = asteroid(stack);
            return asteroid == null ? 0f : asteroid.shape().iconValue();
        });
    }

    public static void registerColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            if (tintIndex != 1) return 0xFFFFFFFF;
            Asteroid asteroid = asteroid(stack);
            return 0xFF000000 | (asteroid == null ? 0x8A8F99 : asteroid.color());
        }, ModItems.TARGETING_BEACON.get());
    }

    @Nullable
    private static Asteroid asteroid(ItemStack stack) {
        ResourceLocation id = TargetingBeaconItem.target(stack);
        var level = Minecraft.getInstance().level;
        if (id == null || level == null) return null;
        return level.registryAccess().registry(ModRegistries.ASTEROID).map(r -> r.get(id)).orElse(null);
    }
}
