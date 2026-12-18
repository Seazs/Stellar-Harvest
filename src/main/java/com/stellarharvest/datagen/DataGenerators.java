package com.stellarharvest.datagen;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.asteroid.BuiltinAsteroids;
import com.stellarharvest.registry.ModRegistries;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

public final class DataGenerators {
    private DataGenerators() {}

    public static void gather(GatherDataEvent event) {
        DataGenerator gen = event.getGenerator();
        PackOutput output = gen.getPackOutput();
        ExistingFileHelper files = event.getExistingFileHelper();
        CompletableFuture<HolderLookup.Provider> lookup = event.getLookupProvider();

        RegistrySetBuilder asteroids = new RegistrySetBuilder().add(ModRegistries.ASTEROID, ctx ->
                BuiltinAsteroids.ALL.forEach((name, asteroid) ->
                        ctx.register(ResourceKey.create(ModRegistries.ASTEROID, StellarHarvest.id(name)), asteroid)));
        DatapackBuiltinEntriesProvider registries =
                new DatapackBuiltinEntriesProvider(output, lookup, asteroids, Set.of(StellarHarvest.MOD_ID));
        gen.addProvider(event.includeServer(), registries);

        gen.addProvider(event.includeServer(), new ModRecipeProvider(output, registries.getRegistryProvider()));
        gen.addProvider(event.includeServer(), new BeaconRecipeProvider(output));
        gen.addProvider(event.includeServer(), new LootTableProvider(output, Set.of(),
                List.of(new LootTableProvider.SubProviderEntry(ModBlockLoot::new, LootContextParamSets.BLOCK)), lookup));
        gen.addProvider(event.includeServer(), new ModBlockTagsProvider(output, lookup, files));
        gen.addProvider(event.includeServer(), new ModAdvancementProvider(output, lookup, files));

        gen.addProvider(event.includeClient(), new ModBlockStateProvider(output, files));
        gen.addProvider(event.includeClient(), new ModItemModelProvider(output, files));
        gen.addProvider(event.includeClient(), new ModLanguageProvider.English(output));
        gen.addProvider(event.includeClient(), new ModLanguageProvider.French(output));
    }
}
