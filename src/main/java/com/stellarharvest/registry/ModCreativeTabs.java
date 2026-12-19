package com.stellarharvest.registry;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.asteroid.AsteroidResolver;
import java.util.Comparator;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, StellarHarvest.MOD_ID);

    public static final Supplier<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.stellarharvest"))
            .icon(() -> new ItemStack(ModItems.DRONES.getFirst().get()))
            .displayItems((params, output) -> {
                output.accept(ModBlocks.ORBITAL_LAUNCHER);
                output.accept(ModBlocks.TARGETING_ARRAY);
                output.accept(ModBlocks.TARGETING_RELAY);
                output.accept(ModBlocks.ORBITAL_RECEIVER);
                output.accept(ModBlocks.FLEET_TERMINAL);
                ModBlocks.multiblockParts().forEach(output::accept);
                output.accept(ModItems.TARGETING_CORE);
                output.accept(ModItems.THRUSTER);
                ModItems.DRONES.forEach(output::accept);
                params.holders().lookup(ModRegistries.ASTEROID).ifPresent(lookup -> lookup.listElements()
                        .filter(h -> AsteroidResolver.isAvailable(h.value()))
                        .sorted(Comparator.comparingInt((Holder.Reference<Asteroid> h) -> h.value().tier())
                                .thenComparing(h -> h.key().location()))
                        .forEach(h -> output.accept(ModItems.TARGETING_BEACON.get().forTarget(h.key().location()))));
            })
            .build());

    private ModCreativeTabs() {}
}
