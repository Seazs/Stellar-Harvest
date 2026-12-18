package com.stellarharvest.orbit;

import com.stellarharvest.Tiers;
import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.asteroid.AsteroidResolver;
import com.stellarharvest.config.ServerConfig;
import java.util.ArrayList;
import java.util.Comparator;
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

    /** Ticks needed to scan a beacon of {@code tier} (when the array has enough energy). */
    public static int scanTicks(int tier) {
        double seconds = ServerConfig.get(ServerConfig.SCAN_TIME_SECONDS)
                * Math.pow(ServerConfig.get(ServerConfig.SCAN_TIME_MULTIPLIER), tier - 1);
        return (int) Math.max(1, Math.min(Integer.MAX_VALUE, Math.round(seconds * 20)));
    }

    /** Power of one robot on an asteroid of its own tier. */
    public static double robotPower(int robotTier) {
        return robotPower(robotTier, robotTier);
    }

    /**
     * Power of one robot on an asteroid of {@code resourceTier}: full tier scaling up to the asteroid's tier,
     * then only the (smaller) overtier multiplier for each tier above it. A robot below the asteroid's tier
     * keeps its own (lower) power and is further divided by the undertier divisor for each missing tier.
     */
    public static double robotPower(int robotTier, int resourceTier) {
        int matched = Math.min(robotTier, resourceTier);
        int above = Math.max(0, robotTier - resourceTier);
        int below = Math.max(0, resourceTier - robotTier);
        return Math.pow(ServerConfig.get(ServerConfig.ROBOT_POWER_MULTIPLIER), matched - 1)
                * Math.pow(ServerConfig.get(ServerConfig.OVERTIER_POWER_MULTIPLIER), above)
                / Math.pow(ServerConfig.get(ServerConfig.UNDERTIER_POWER_DIVISOR), below);
    }

    /** True when robots of {@code robotTier} mine {@code resourceTier} at a penalty. */
    public static boolean isUndertier(int robotTier, int resourceTier) {
        return robotTier < resourceTier;
    }

    /**
     * Mining power on one resource = sum over its assigned robots of their power * the richness of the asteroid
     * they work on. Robots fill the richest asteroids first, strongest robots first. Robots beyond the
     * resource's capacity (until trimmed) mine nothing.
     */
    public static double power(Fleet fleet, ResourceLocation id, Asteroid asteroid) {
        List<AsteroidClass> found = new ArrayList<>(fleet.asteroids(id));
        found.sort(Comparator.comparingDouble(AsteroidClass::richness).reversed());
        List<Integer> tiers = new ArrayList<>();
        for (int tier = 1; tier <= Tiers.MAX; tier++) tiers.add(tier);
        tiers.sort(Comparator.comparingDouble((Integer t) -> robotPower(t, asteroid.tier())).reversed());
        double power = 0;
        int index = 0;
        long room = found.isEmpty() ? 0 : found.get(0).capacity();
        for (int tier : tiers) {
            long left = fleet.assigned(id, tier);
            double perRobot = robotPower(tier, asteroid.tier());
            while (left > 0 && index < found.size()) {
                long taken = Math.min(left, room);
                power += taken * perRobot * found.get(index).richness();
                left -= taken;
                room -= taken;
                if (room <= 0 && ++index < found.size()) room = found.get(index).capacity();
            }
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

    /**
     * Spreads the free robots of {@code tier} over the unlocked asteroids: first the asteroids of their own tier,
     * then lower tiers (closest first), and only then higher tiers, where they mine at a penalty.
     */
    public static void autoAssign(Fleet fleet, Registry<Asteroid> registry, int tier) {
        List<Integer> order = new ArrayList<>();
        order.add(tier);
        for (int t = tier - 1; t >= 1; t--) order.add(t);
        for (int t = tier + 1; t <= Tiers.MAX; t++) order.add(t);
        for (int resourceTier : order) {
            if (fleet.free(tier) <= 0) return;
            List<ResourceLocation> targets = new ArrayList<>();
            for (ResourceLocation id : fleet.unlocked()) {
                Asteroid asteroid = registry.get(id);
                if (asteroid != null && asteroid.tier() == resourceTier && AsteroidResolver.isAvailable(asteroid)) {
                    targets.add(id);
                }
            }
            spread(fleet, tier, targets);
        }
    }

    /** Even split of the free robots of {@code tier}; full asteroids drop out and their share goes to the others. */
    private static void spread(Fleet fleet, int tier, List<ResourceLocation> targets) {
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
