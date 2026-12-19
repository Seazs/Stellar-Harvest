package com.stellarharvest.config;

import com.stellarharvest.orbit.AsteroidClass;
import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Balance values. Synced from server to clients. */
public final class ServerConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.LongValue LAUNCH_BASE_COST;
    public static final ModConfigSpec.DoubleValue LAUNCH_COST_MULTIPLIER;
    public static final ModConfigSpec.IntValue LAUNCHER_CAPACITY;
    public static final ModConfigSpec.IntValue SINGLE_LAUNCHER_MAX_TIER;

    public static final ModConfigSpec.IntValue RECEIVER_CAPACITY;
    public static final ModConfigSpec.IntValue RECEIVER_MAX_INPUT;
    public static final ModConfigSpec.IntValue RECEIVER_ENERGY_PER_ITEM;
    public static final ModConfigSpec.DoubleValue RECEIVER_ENERGY_TIER_MULTIPLIER;
    public static final ModConfigSpec.LongValue RECEIVER_MAX_BUFFER;
    public static final ModConfigSpec.LongValue RECEIVER_MAX_PENDING;
    public static final ModConfigSpec.IntValue RECEIVER_EXPORT_STACKS;
    public static final ModConfigSpec.DoubleValue DISH_ENERGY_MULTIPLIER;
    public static final ModConfigSpec.IntValue RECEIVER_MAX_TIER;

    public static final ModConfigSpec.DoubleValue BASE_RATE;
    public static final ModConfigSpec.DoubleValue FLEET_EXPONENT;
    public static final ModConfigSpec.DoubleValue ROBOT_POWER_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue OVERTIER_POWER_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue UNDERTIER_POWER_DIVISOR;
    public static final ModConfigSpec.DoubleValue RESOURCE_TIER_SLOWDOWN;

    public static final ModConfigSpec.DoubleValue SCAN_TIME_SECONDS;
    public static final ModConfigSpec.DoubleValue SCAN_TIME_MULTIPLIER;
    public static final ModConfigSpec.BooleanValue BROADCAST_LEGENDARY;
    public static final ModConfigSpec.IntValue MAX_RELAYS;
    public static final Map<AsteroidClass, ModConfigSpec.DoubleValue> CLASS_WEIGHT = new EnumMap<>(AsteroidClass.class);
    public static final Map<AsteroidClass, ModConfigSpec.IntValue> CLASS_CAPACITY = new EnumMap<>(AsteroidClass.class);
    public static final Map<AsteroidClass, ModConfigSpec.DoubleValue> CLASS_RICHNESS = new EnumMap<>(AsteroidClass.class);

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Orbital launcher").push("launcher");
        LAUNCH_BASE_COST = b.comment("FE needed to launch a tier 1 beacon or robot.")
                .defineInRange("baseLaunchCost", 50_000L, 0L, Long.MAX_VALUE);
        LAUNCH_COST_MULTIPLIER = b.comment("Launch cost multiplier per tier above 1 (cost = base * multiplier^(tier-1)).")
                .defineInRange("launchCostMultiplier", 4.0, 1.0, 100.0);
        LAUNCHER_CAPACITY = b.comment("Energy buffer (FE), also used by the targeting array. No input limit per tick:",
                        "the faster it is fed, the faster drones launch.")
                .defineInRange("energyBuffer", 50_000_000, 1, Integer.MAX_VALUE);
        SINGLE_LAUNCHER_MAX_TIER = b.comment("Highest drone tier the single-block Orbital Launcher can launch.",
                        "Higher tiers need a launch pad with a service tower.")
                .defineInRange("singleBlockMaxTier", 2, 1, 6);
        b.pop();

        b.comment("Orbital receiver").push("receiver");
        RECEIVER_CAPACITY = b.defineInRange("energyCapacity", 10_000_000, 1, Integer.MAX_VALUE);
        RECEIVER_MAX_INPUT = b.comment("Max FE accepted per tick.")
                .defineInRange("maxEnergyInput", 1_000_000, 1, Integer.MAX_VALUE);
        RECEIVER_ENERGY_PER_ITEM = b.comment("FE consumed per tier 1 item received (single-block receiver).")
                .defineInRange("itemEnergyCost", 200, 0, Integer.MAX_VALUE);
        RECEIVER_ENERGY_TIER_MULTIPLIER = b.comment("Energy per item multiplier per resource tier above 1.")
                .defineInRange("itemEnergyTierMultiplier", 2.5, 1.0, 100.0);
        RECEIVER_MAX_TIER = b.comment("Highest resource tier the single-block receiver can take in; higher tiers need a capture dish.")
                .defineInRange("singleBlockMaxTier", 2, 1, 100);
        RECEIVER_MAX_BUFFER = b.comment("Max items stored per resource in the receiver's virtual buffer.")
                .defineInRange("maxBufferPerResource", 10_000_000L, 1L, Long.MAX_VALUE);
        RECEIVER_MAX_PENDING = b.comment("Max items waiting for energy per resource; production beyond this is lost.")
                .defineInRange("maxPendingPerResource", 100_000L, 1L, Long.MAX_VALUE);
        RECEIVER_EXPORT_STACKS = b.comment("Max stacks pushed into adjacent inventories per second.")
                .defineInRange("exportStacksPerSecond", 64, 0, 100_000);
        DISH_ENERGY_MULTIPLIER = b.comment("FE per item multiplier of the capture dish (multiblock receiver).")
                .defineInRange("captureDishEnergyMultiplier", 0.5, 0.0, 10.0);
        b.pop();

        b.comment("Mining rates. rate(items/s) = baseRate * power^fleetExponent / resourceTierSlowdown^(resourceTier-1)",
                "where power = sum of assigned robots * robotPowerMultiplier^(min(robotTier, resourceTier)-1)",
                "                                     * overtierPowerMultiplier^(robotTier - resourceTier, if above)",
                "                                     / undertierPowerDivisor^(resourceTier - robotTier, if below)",
                "                                     * richness of the asteroid (see scanning.classes)").push("mining");
        BASE_RATE = b.comment("Items/s of one tier 1 robot on a tier 1 asteroid.")
                .defineInRange("baseRate", 0.01, 0.0, 1_000_000.0);
        FLEET_EXPONENT = b.comment("Fleet size exponent: < 1 diminishing returns, 1 linear, > 1 rewards big fleets.")
                .defineInRange("fleetExponent", 0.9, 0.01, 2.0);
        ROBOT_POWER_MULTIPLIER = b.comment("Power gained per robot tier, up to the asteroid's tier.")
                .defineInRange("robotPowerMultiplier", 4.0, 1.0, 100.0);
        OVERTIER_POWER_MULTIPLIER = b.comment("Power gained per robot tier above the asteroid's tier",
                        "(keeps high-tier robots from trivializing basic resources).")
                .defineInRange("overtierPowerMultiplier", 2.0, 1.0, 100.0);
        UNDERTIER_POWER_DIVISOR = b.comment("Extra power divisor per tier a robot is below the asteroid's tier",
                        "(any robot can mine any asteroid, but under-tier robots are much weaker).")
                .defineInRange("undertierPowerDivisor", 2.0, 1.0, 1000.0);
        RESOURCE_TIER_SLOWDOWN = b.comment("Speed divisor per resource tier above 1.")
                .defineInRange("resourceTierSlowdown", 2.5, 1.0, 100.0);
        b.pop();

        b.comment("Targeting Array scans: each beacon finds one asteroid of a random class").push("scanning");
        SCAN_TIME_SECONDS = b.comment("Seconds to scan a tier 1 beacon (with enough energy).")
                .defineInRange("scanTimeSeconds", 8.0, 0.05, 3600.0);
        SCAN_TIME_MULTIPLIER = b.comment("Scan time multiplier per tier above 1 (time = seconds * multiplier^(tier-1)).")
                .defineInRange("scanTimeMultiplier", 1.5, 1.0, 100.0);
        BROADCAST_LEGENDARY = b.comment("Announce Legendary asteroids to every player on the server.")
                .define("broadcastLegendary", true);
        MAX_RELAYS = b.comment("Targeting relays counted by an array heading its casing station: each one, on its slot around the station, adds a scan channel to the base 1.")
                .defineInRange("maxRelaySlots", 5, 0, 5);
        b.comment("Asteroid classes: weight = relative chance, capacity = drones it holds,",
                "richness = multiplier on the power of the drones mining it.").push("classes");
        defineClass(b, AsteroidClass.FRAGMENT, 30.0, 32, 0.5);
        defineClass(b, AsteroidClass.STANDARD, 45.0, 64, 1.0);
        defineClass(b, AsteroidClass.RICH, 17.0, 96, 2.0);
        defineClass(b, AsteroidClass.MOTHERLODE, 6.5, 128, 4.0);
        defineClass(b, AsteroidClass.LEGENDARY, 1.5, 192, 10.0);
        b.pop();
        b.pop();

        SPEC = b.build();
    }

    private ServerConfig() {}

    private static void defineClass(ModConfigSpec.Builder b, AsteroidClass c, double weight, int capacity, double richness) {
        b.push(c.key());
        CLASS_WEIGHT.put(c, b.defineInRange("weight", weight, 0.0, 1_000_000.0));
        CLASS_CAPACITY.put(c, b.defineInRange("capacity", capacity, 1, 1_000_000));
        CLASS_RICHNESS.put(c, b.defineInRange("richness", richness, 0.0, 1_000_000.0));
        b.pop();
    }

    /** Reads a value, falling back to its default when the config is not loaded (e.g. client before login). */
    public static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        try {
            return value.get();
        } catch (IllegalStateException e) {
            return value.getDefault();
        }
    }
}
