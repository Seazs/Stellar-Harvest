package com.stellarharvest.datagen;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.advancement.FleetTrigger;
import com.stellarharvest.orbit.AsteroidClass;
import com.stellarharvest.registry.ModBlocks;
import com.stellarharvest.registry.ModItems;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.data.AdvancementProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/**
 * Advancements that guide progression: two branches from the targeting core, scanning (resources, asteroid count,
 * classes, resource tiers) and launching (fleet size, drone tiers, production, diversity and energy), each a ladder
 * of milestones that keeps going for late game.
 * Names and descriptions live in {@link ModLanguageProvider} under {@code advancements.stellarharvest.<name>}.
 */
public final class ModAdvancementProvider extends AdvancementProvider {
    /** Every advancement id, in tree order: the language provider and the GameTests use this list. */
    public static final List<String> NAMES = List.of("root",
            // scanning
            "targeting_array", "first_asteroid",
            "prospector", "surveyor", "cartographer", "atlas",
            "asteroid_field", "belt_baron", "asteroid_empire",
            "rich_find", "motherlode", "legendary", "legendary_hoard", "all_classes",
            "tier3_resource", "tier5_resource", "tier6_resource",
            // launching
            "orbital_launcher", "first_drone", "fleet_terminal",
            "squadron", "swarm", "armada", "hive_mind",
            "tier2_drone", "tier4_drone", "tier6_drone",
            "orbital_receiver", "rate_1", "rate_10", "rate_100", "rate_1000", "rate_10000", "rate_100000",
            "diversified", "industrial_network", "power_hungry", "grid_breaker");

    public ModAdvancementProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup, ExistingFileHelper files) {
        super(output, lookup, files, List.of(ModAdvancementProvider::generate));
    }

    private static void generate(HolderLookup.Provider registries, Consumer<AdvancementHolder> saver, ExistingFileHelper files) {
        AdvancementHolder root = Advancement.Builder.advancement()
                .display(ModItems.TARGETING_CORE.get(), title("root"), description("root"),
                        ResourceLocation.withDefaultNamespace("textures/block/black_concrete.png"),
                        AdvancementType.TASK, false, false, false)
                .addCriterion("has_core", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.TARGETING_CORE.get()))
                .save(saver, id("root"));
        ItemLike beacon = ModItems.TARGETING_BEACON.get();
        ItemLike receiverIcon = ModBlocks.ORBITAL_RECEIVER.get();

        // ---- scanning branch
        AdvancementHolder array = add(saver, root, "targeting_array", ModBlocks.TARGETING_ARRAY.get(), AdvancementType.TASK,
                InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.TARGETING_ARRAY.get()));
        AdvancementHolder firstAsteroid = add(saver, array, "first_asteroid", beacon, AdvancementType.TASK, FleetTrigger.asteroids(1));
        // resources unlocked
        AdvancementHolder prospector = add(saver, firstAsteroid, "prospector", beacon, AdvancementType.TASK, FleetTrigger.resources(10));
        AdvancementHolder surveyor = add(saver, prospector, "surveyor", beacon, AdvancementType.TASK, FleetTrigger.resources(25));
        AdvancementHolder cartographer = add(saver, surveyor, "cartographer", beacon, AdvancementType.GOAL, FleetTrigger.resources(50));
        add(saver, cartographer, "atlas", beacon, AdvancementType.CHALLENGE, FleetTrigger.resources(100));
        // asteroids found
        AdvancementHolder field = add(saver, firstAsteroid, "asteroid_field", beacon, AdvancementType.TASK, FleetTrigger.asteroids(50));
        AdvancementHolder baron = add(saver, field, "belt_baron", beacon, AdvancementType.GOAL, FleetTrigger.asteroids(250));
        add(saver, baron, "asteroid_empire", beacon, AdvancementType.CHALLENGE, FleetTrigger.asteroids(1000));
        // asteroid classes
        AdvancementHolder rich = add(saver, firstAsteroid, "rich_find", beacon, AdvancementType.TASK,
                FleetTrigger.asteroidClass(AsteroidClass.RICH));
        AdvancementHolder motherlode = add(saver, rich, "motherlode", beacon, AdvancementType.GOAL,
                FleetTrigger.asteroidClass(AsteroidClass.MOTHERLODE));
        AdvancementHolder legendary = add(saver, motherlode, "legendary", beacon, AdvancementType.CHALLENGE,
                FleetTrigger.asteroidClass(AsteroidClass.LEGENDARY));
        add(saver, legendary, "legendary_hoard", beacon, AdvancementType.CHALLENGE, FleetTrigger.legendary(10));
        add(saver, rich, "all_classes", beacon, AdvancementType.GOAL, FleetTrigger.distinctClasses(AsteroidClass.values().length));
        // resource tiers
        AdvancementHolder tier3 = add(saver, firstAsteroid, "tier3_resource", beacon, AdvancementType.TASK, FleetTrigger.resourceTier(3));
        AdvancementHolder tier5 = add(saver, tier3, "tier5_resource", beacon, AdvancementType.TASK, FleetTrigger.resourceTier(5));
        add(saver, tier5, "tier6_resource", beacon, AdvancementType.GOAL, FleetTrigger.resourceTier(6));

        // ---- launching branch
        AdvancementHolder launcher = add(saver, root, "orbital_launcher", ModBlocks.ORBITAL_LAUNCHER.get(), AdvancementType.TASK,
                InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.ORBITAL_LAUNCHER.get()));
        AdvancementHolder firstDrone = add(saver, launcher, "first_drone", ModItems.drone(1), AdvancementType.TASK,
                FleetTrigger.robots(1));
        add(saver, firstDrone, "fleet_terminal", ModBlocks.FLEET_TERMINAL.get(), AdvancementType.TASK,
                InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.FLEET_TERMINAL.get()));
        // drones in orbit
        AdvancementHolder squadron = add(saver, firstDrone, "squadron", ModItems.drone(2), AdvancementType.TASK, FleetTrigger.robots(100));
        AdvancementHolder swarm = add(saver, squadron, "swarm", ModItems.drone(3), AdvancementType.TASK, FleetTrigger.robots(1_000));
        AdvancementHolder armada = add(saver, swarm, "armada", ModItems.drone(4), AdvancementType.GOAL, FleetTrigger.robots(10_000));
        add(saver, armada, "hive_mind", ModItems.drone(5), AdvancementType.CHALLENGE, FleetTrigger.robots(100_000));
        // drone tiers
        AdvancementHolder tier2 = add(saver, firstDrone, "tier2_drone", ModItems.drone(2), AdvancementType.TASK, FleetTrigger.droneTier(2));
        AdvancementHolder tier4 = add(saver, tier2, "tier4_drone", ModItems.drone(4), AdvancementType.TASK, FleetTrigger.droneTier(4));
        add(saver, tier4, "tier6_drone", ModItems.drone(6), AdvancementType.GOAL, FleetTrigger.droneTier(6));
        // production
        AdvancementHolder receiver = add(saver, firstDrone, "orbital_receiver", receiverIcon, AdvancementType.TASK,
                InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.ORBITAL_RECEIVER.get()));
        AdvancementHolder rate = receiver;
        String[] rateNames = {"rate_1", "rate_10", "rate_100", "rate_1000", "rate_10000", "rate_100000"};
        AdvancementType[] rateTypes = {AdvancementType.TASK, AdvancementType.TASK, AdvancementType.TASK,
                AdvancementType.GOAL, AdvancementType.CHALLENGE, AdvancementType.CHALLENGE};
        for (int i = 0; i < rateNames.length; i++) {
            rate = add(saver, rate, rateNames[i], receiverIcon, rateTypes[i], FleetTrigger.rate(Math.pow(10, i)));
        }
        AdvancementHolder diversified = add(saver, receiver, "diversified", receiverIcon, AdvancementType.TASK,
                FleetTrigger.producing(10));
        add(saver, diversified, "industrial_network", receiverIcon, AdvancementType.GOAL, FleetTrigger.producing(50));
        AdvancementHolder hungry = add(saver, receiver, "power_hungry", receiverIcon, AdvancementType.TASK,
                FleetTrigger.energy(100_000));
        add(saver, hungry, "grid_breaker", receiverIcon, AdvancementType.CHALLENGE, FleetTrigger.energy(10_000_000));
    }

    private static AdvancementHolder add(Consumer<AdvancementHolder> saver, AdvancementHolder parent, String name,
            ItemLike icon, AdvancementType type, Criterion<?> criterion) {
        return Advancement.Builder.advancement()
                .parent(parent)
                .display(icon, title(name), description(name), null, type, true, type != AdvancementType.TASK, false)
                .addCriterion("done", criterion)
                .save(saver, id(name));
    }

    private static String id(String name) {
        return StellarHarvest.id(name).toString();
    }

    public static String titleKey(String name) {
        return "advancements." + StellarHarvest.MOD_ID + "." + name + ".title";
    }

    public static String descriptionKey(String name) {
        return "advancements." + StellarHarvest.MOD_ID + "." + name + ".description";
    }

    private static Component title(String name) {
        return Component.translatable(titleKey(name));
    }

    private static Component description(String name) {
        return Component.translatable(descriptionKey(name));
    }
}
