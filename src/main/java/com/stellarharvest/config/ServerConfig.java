package com.stellarharvest.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Balance values. Synced from server to clients. */
public final class ServerConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.LongValue LAUNCH_BASE_COST;
    public static final ModConfigSpec.DoubleValue LAUNCH_COST_MULTIPLIER;
    public static final ModConfigSpec.IntValue LAUNCHER_CAPACITY;
    public static final ModConfigSpec.IntValue LAUNCHER_MAX_INPUT;

    public static final ModConfigSpec.IntValue RECEIVER_CAPACITY;
    public static final ModConfigSpec.IntValue RECEIVER_MAX_INPUT;
    public static final ModConfigSpec.IntValue RECEIVER_ENERGY_PER_ITEM;
    public static final ModConfigSpec.DoubleValue RECEIVER_ENERGY_TIER_MULTIPLIER;
    public static final ModConfigSpec.LongValue RECEIVER_MAX_BUFFER;
    public static final ModConfigSpec.LongValue RECEIVER_MAX_PENDING;
    public static final ModConfigSpec.IntValue RECEIVER_EXPORT_STACKS;

    public static final ModConfigSpec.DoubleValue BASE_RATE;
    public static final ModConfigSpec.IntValue ROBOTS_PER_BEACON;
    public static final ModConfigSpec.DoubleValue FLEET_EXPONENT;
    public static final ModConfigSpec.DoubleValue ROBOT_POWER_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue OVERTIER_POWER_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue UNDERTIER_POWER_DIVISOR;
    public static final ModConfigSpec.DoubleValue RESOURCE_TIER_SLOWDOWN;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Orbital launcher").push("launcher");
        LAUNCH_BASE_COST = b.comment("FE needed to launch a tier 1 beacon or robot.")
                .defineInRange("baseLaunchCost", 50_000L, 0L, Long.MAX_VALUE);
        LAUNCH_COST_MULTIPLIER = b.comment("Launch cost multiplier per tier above 1 (cost = base * multiplier^(tier-1)).")
                .defineInRange("launchCostMultiplier", 4.0, 1.0, 100.0);
        LAUNCHER_CAPACITY = b.defineInRange("energyCapacity", 10_000_000, 1, Integer.MAX_VALUE);
        LAUNCHER_MAX_INPUT = b.comment("Max FE accepted per tick.")
                .defineInRange("maxEnergyInput", 1_000_000, 1, Integer.MAX_VALUE);
        b.pop();

        b.comment("Orbital receiver").push("receiver");
        RECEIVER_CAPACITY = b.defineInRange("energyCapacity", 10_000_000, 1, Integer.MAX_VALUE);
        RECEIVER_MAX_INPUT = b.comment("Max FE accepted per tick.")
                .defineInRange("maxEnergyInput", 1_000_000, 1, Integer.MAX_VALUE);
        RECEIVER_ENERGY_PER_ITEM = b.comment("FE consumed per tier 1 item received.")
                .defineInRange("energyPerItem", 50, 0, Integer.MAX_VALUE);
        RECEIVER_ENERGY_TIER_MULTIPLIER = b.comment("Energy per item multiplier per resource tier above 1.")
                .defineInRange("energyPerItemTierMultiplier", 2.0, 1.0, 100.0);
        RECEIVER_MAX_BUFFER = b.comment("Max items stored per resource in the receiver's virtual buffer.")
                .defineInRange("maxBufferPerResource", 10_000_000L, 1L, Long.MAX_VALUE);
        RECEIVER_MAX_PENDING = b.comment("Max items waiting for energy per resource; production beyond this is lost.")
                .defineInRange("maxPendingPerResource", 100_000L, 1L, Long.MAX_VALUE);
        RECEIVER_EXPORT_STACKS = b.comment("Max stacks pushed into adjacent inventories per second.")
                .defineInRange("exportStacksPerSecond", 64, 0, 100_000);
        b.pop();

        b.comment("Mining rates. rate(items/s) = baseRate * power^fleetExponent / resourceTierSlowdown^(resourceTier-1)",
                "where power = sum of assigned robots * robotPowerMultiplier^(min(robotTier, resourceTier)-1)",
                "                                     * overtierPowerMultiplier^(robotTier - resourceTier, if above)",
                "                                     / undertierPowerDivisor^(resourceTier - robotTier, if below)").push("mining");
        ROBOTS_PER_BEACON = b.comment("Robots (any tier) an asteroid can hold per targeting beacon installed on it.")
                .defineInRange("robotsPerBeacon", 64, 1, 1_000_000);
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

        SPEC = b.build();
    }

    private ServerConfig() {}

    /** Reads a value, falling back to its default when the config is not loaded (e.g. client before login). */
    public static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        try {
            return value.get();
        } catch (IllegalStateException e) {
            return value.getDefault();
        }
    }
}
