package com.stellarharvest.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.stellarharvest.Tiers;
import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.orbit.AsteroidClass;
import com.stellarharvest.orbit.Fleet;
import com.stellarharvest.orbit.FleetMath;
import com.stellarharvest.registry.ModTriggers;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Advancement criterion on the state of the player's fleet. Every field is optional; all given must hold:
 * <ul>
 *   <li>{@code min_robots}: drones in orbit, all tiers; {@code min_tier}: best drone tier launched</li>
 *   <li>{@code min_asteroids}: asteroids found; {@code min_resources}: resources unlocked;
 *       {@code min_resource_tier}: best tier among them</li>
 *   <li>{@code min_class}: best asteroid class found; {@code min_distinct_classes}: classes found at least once;
 *       {@code min_legendary}: Legendary asteroids found</li>
 *   <li>{@code min_rate}: total items/s; {@code min_producing}: resources mined right now;
 *       {@code min_energy}: FE/s the receiver needs for the whole production</li>
 * </ul>
 * Checked by {@link FleetAdvancements} after launches and scans, and every few seconds for online players.
 */
public class FleetTrigger extends SimpleCriterionTrigger<FleetTrigger.Instance> {
    @Override
    public Codec<Instance> codec() {
        return Instance.CODEC;
    }

    public void trigger(ServerPlayer player, Stats stats) {
        trigger(player, instance -> instance.matches(stats));
    }

    /** What the criteria look at, computed once per check. */
    public record Stats(long robots, int maxTier, int asteroids, int resources, int maxResourceTier, int bestClass,
            int distinctClasses, int legendary, double rate, int producing, double energy) {
        public static Stats of(Fleet fleet, Registry<Asteroid> registry) {
            long robots = 0;
            int maxTier = 0;
            for (int t = 1; t <= Tiers.MAX; t++) {
                long n = fleet.robots(t);
                robots += n;
                if (n > 0) maxTier = t;
            }
            int asteroids = 0, bestClass = -1, legendary = 0, maxResourceTier = 0;
            boolean[] seen = new boolean[AsteroidClass.values().length];
            for (ResourceLocation id : fleet.unlocked()) {
                Asteroid asteroid = registry.get(id);
                if (asteroid != null) maxResourceTier = Math.max(maxResourceTier, asteroid.tier());
                for (AsteroidClass c : fleet.asteroids(id)) {
                    asteroids++;
                    bestClass = Math.max(bestClass, c.id());
                    seen[c.id()] = true;
                    if (c == AsteroidClass.LEGENDARY) legendary++;
                }
            }
            int distinct = 0;
            for (boolean s : seen) if (s) distinct++;
            double rate = 0, energy = 0;
            int producing = 0;
            for (Map.Entry<ResourceLocation, Double> e : FleetMath.rates(fleet, registry).entrySet()) {
                if (e.getValue() <= 0) continue;
                rate += e.getValue();
                producing++;
                Asteroid asteroid = registry.get(e.getKey());
                if (asteroid != null) energy += e.getValue() * FleetMath.energyPerItem(asteroid.tier());
            }
            return new Stats(robots, maxTier, asteroids, fleet.unlocked().size(), maxResourceTier, bestClass, distinct,
                    legendary, rate, producing, energy);
        }
    }

    public record Instance(Optional<ContextAwarePredicate> player, Optional<Long> minRobots, Optional<Integer> minTier,
            Optional<Integer> minAsteroids, Optional<Integer> minResources, Optional<Integer> minResourceTier,
            Optional<AsteroidClass> minClass, Optional<Integer> minDistinctClasses, Optional<Integer> minLegendary,
            Optional<Double> minRate, Optional<Integer> minProducing, Optional<Double> minEnergy)
            implements SimpleCriterionTrigger.SimpleInstance {
        public static final Codec<Instance> CODEC = RecordCodecBuilder.create(i -> i.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
                Codec.LONG.optionalFieldOf("min_robots").forGetter(Instance::minRobots),
                Codec.INT.optionalFieldOf("min_tier").forGetter(Instance::minTier),
                Codec.INT.optionalFieldOf("min_asteroids").forGetter(Instance::minAsteroids),
                Codec.INT.optionalFieldOf("min_resources").forGetter(Instance::minResources),
                Codec.INT.optionalFieldOf("min_resource_tier").forGetter(Instance::minResourceTier),
                AsteroidClass.CODEC.optionalFieldOf("min_class").forGetter(Instance::minClass),
                Codec.INT.optionalFieldOf("min_distinct_classes").forGetter(Instance::minDistinctClasses),
                Codec.INT.optionalFieldOf("min_legendary").forGetter(Instance::minLegendary),
                Codec.DOUBLE.optionalFieldOf("min_rate").forGetter(Instance::minRate),
                Codec.INT.optionalFieldOf("min_producing").forGetter(Instance::minProducing),
                Codec.DOUBLE.optionalFieldOf("min_energy").forGetter(Instance::minEnergy)
        ).apply(i, Instance::new));

        public boolean matches(Stats stats) {
            return minRobots.map(n -> stats.robots() >= n).orElse(true)
                    && minTier.map(n -> stats.maxTier() >= n).orElse(true)
                    && minAsteroids.map(n -> stats.asteroids() >= n).orElse(true)
                    && minResources.map(n -> stats.resources() >= n).orElse(true)
                    && minResourceTier.map(n -> stats.maxResourceTier() >= n).orElse(true)
                    && minClass.map(c -> stats.bestClass() >= c.id()).orElse(true)
                    && minDistinctClasses.map(n -> stats.distinctClasses() >= n).orElse(true)
                    && minLegendary.map(n -> stats.legendary() >= n).orElse(true)
                    && minRate.map(r -> stats.rate() >= r).orElse(true)
                    && minProducing.map(n -> stats.producing() >= n).orElse(true)
                    && minEnergy.map(e -> stats.energy() >= e).orElse(true);
        }
    }

    // ---- criteria builders for datagen

    /** Mutable thresholds, turned into an {@link Instance}; unset fields are not checked. */
    public static final class Thresholds {
        public Long robots;
        public Integer tier, asteroids, resources, resourceTier, distinctClasses, legendary, producing;
        public AsteroidClass bestClass;
        public Double rate, energy;
    }

    public static Criterion<Instance> criterion(Consumer<Thresholds> setup) {
        Thresholds t = new Thresholds();
        setup.accept(t);
        return ModTriggers.FLEET.get().createCriterion(new Instance(Optional.empty(), Optional.ofNullable(t.robots),
                Optional.ofNullable(t.tier), Optional.ofNullable(t.asteroids), Optional.ofNullable(t.resources),
                Optional.ofNullable(t.resourceTier), Optional.ofNullable(t.bestClass),
                Optional.ofNullable(t.distinctClasses), Optional.ofNullable(t.legendary), Optional.ofNullable(t.rate),
                Optional.ofNullable(t.producing), Optional.ofNullable(t.energy)));
    }

    public static Criterion<Instance> robots(long n) {
        return criterion(t -> t.robots = n);
    }

    public static Criterion<Instance> droneTier(int tier) {
        return criterion(t -> t.tier = tier);
    }

    public static Criterion<Instance> asteroids(int n) {
        return criterion(t -> t.asteroids = n);
    }

    public static Criterion<Instance> resources(int n) {
        return criterion(t -> t.resources = n);
    }

    public static Criterion<Instance> resourceTier(int tier) {
        return criterion(t -> t.resourceTier = tier);
    }

    public static Criterion<Instance> asteroidClass(AsteroidClass c) {
        return criterion(t -> t.bestClass = c);
    }

    public static Criterion<Instance> distinctClasses(int n) {
        return criterion(t -> t.distinctClasses = n);
    }

    public static Criterion<Instance> legendary(int n) {
        return criterion(t -> t.legendary = n);
    }

    public static Criterion<Instance> rate(double itemsPerSecond) {
        return criterion(t -> t.rate = itemsPerSecond);
    }

    public static Criterion<Instance> producing(int n) {
        return criterion(t -> t.producing = n);
    }

    public static Criterion<Instance> energy(double fePerSecond) {
        return criterion(t -> t.energy = fePerSecond);
    }
}
