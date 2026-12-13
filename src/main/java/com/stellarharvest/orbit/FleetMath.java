package com.stellarharvest.orbit;

import com.stellarharvest.Tiers;
import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.asteroid.AsteroidResolver;
import com.stellarharvest.config.ServerConfig;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

/** All balance formulas live here. */
public final class FleetMath {
    private FleetMath() {}

    public static long launchCost(int tier) {
        double base = ServerConfig.get(ServerConfig.LAUNCH_BASE_COST);
        double mult = ServerConfig.get(ServerConfig.LAUNCH_COST_MULTIPLIER);
        return (long) Math.min(Long.MAX_VALUE, base * Math.pow(mult, tier - 1));
    }

    public static long energyPerItem(int resourceTier) {
        double base = ServerConfig.get(ServerConfig.RECEIVER_ENERGY_PER_ITEM);
        double mult = ServerConfig.get(ServerConfig.RECEIVER_ENERGY_TIER_MULTIPLIER);
        return (long) Math.min(Long.MAX_VALUE, base * Math.pow(mult, resourceTier - 1));
    }

    /** Robots an asteroid can hold with {@code beacons} installed. */
    public static long capacity(int beacons) {
        return (long) beacons * ServerConfig.get(ServerConfig.ROBOTS_PER_BEACON);
    }

    public static double robotPower(int robotTier) {
        return Math.pow(ServerConfig.get(ServerConfig.ROBOT_POWER_MULTIPLIER), robotTier - 1);
    }

    /** Mining power on one asteroid = sum of assigned robots * power of their tier (only tiers able to mine it). */
    public static double power(Fleet fleet, ResourceLocation id, Asteroid asteroid) {
        double power = 0;
        for (int tier = asteroid.tier(); tier <= Tiers.MAX; tier++) {
            power += fleet.assigned(id, tier) * robotPower(tier);
        }
        return power;
    }

    /** Items per second produced from a given mining power on an asteroid of {@code resourceTier}. */
    public static double rate(double power, int resourceTier) {
        if (power <= 0) return 0;
        double baseRate = ServerConfig.get(ServerConfig.BASE_RATE);
        double exponent = ServerConfig.get(ServerConfig.FLEET_EXPONENT);
        double slowdown = ServerConfig.get(ServerConfig.RESOURCE_TIER_SLOWDOWN);
        return baseRate * Math.pow(power, exponent) / Math.pow(slowdown, resourceTier - 1);
    }

    /** Items per second for every unlocked, available asteroid. */
    public static Map<ResourceLocation, Double> rates(Fleet fleet, Registry<Asteroid> registry) {
        Map<ResourceLocation, Double> rates = new LinkedHashMap<>();
        for (ResourceLocation id : fleet.unlocked()) {
            Asteroid asteroid = registry.get(id);
            if (asteroid != null && AsteroidResolver.isAvailable(asteroid)) {
                rates.put(id, rate(power(fleet, id, asteroid), asteroid.tier()));
            }
        }
        return rates;
    }

    /** Spreads the free robots of {@code tier} as evenly as possible over the unlocked asteroids it can mine. */
    public static void autoAssign(Fleet fleet, Registry<Asteroid> registry, int tier) {
        List<ResourceLocation> targets = new ArrayList<>();
        for (ResourceLocation id : fleet.unlocked()) {
            Asteroid asteroid = registry.get(id);
            if (asteroid != null && asteroid.tier() <= tier && AsteroidResolver.isAvailable(asteroid)) targets.add(id);
        }
        // even split; asteroids that are full drop out and their share goes to the others
        while (!targets.isEmpty() && fleet.free(tier) > 0) {
            targets.removeIf(id -> fleet.assignedOn(id) >= fleet.capacity(id));
            if (targets.isEmpty()) return;
            long free = fleet.free(tier);
            long share = free / targets.size();
            long rest = free % targets.size();
            boolean progressed = false;
            for (int i = 0; i < targets.size(); i++) {
                ResourceLocation id = targets.get(i);
                long extra = share + (i < rest ? 1 : 0);
                long before = fleet.assigned(id, tier);
                if (extra > 0) fleet.setAssigned(id, tier, before + extra);
                progressed |= fleet.assigned(id, tier) > before;
            }
            if (!progressed) return;
        }
    }
}
