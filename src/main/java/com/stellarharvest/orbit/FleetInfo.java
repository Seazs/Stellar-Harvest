package com.stellarharvest.orbit;

import com.stellarharvest.Tiers;
import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.config.ServerConfig;
import com.stellarharvest.util.Format;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Player-facing numbers (tooltips, JEI pages) computed from {@link FleetMath}, so they follow the server config. */
public final class FleetInfo {
    /** Fleet size used for the reference production figures. */
    public static final int REFERENCE_FLEET = 100;

    private FleetInfo() {}

    /** Short drone tooltip lines. */
    public static List<Component> droneTooltip(int tier) {
        List<Component> lines = new ArrayList<>();
        lines.add(power(tier).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("info.stellarharvest.launch_cost", Format.compact(FleetMath.launchCost(tier)))
                .withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("info.stellarharvest.drone.reference", REFERENCE_FLEET,
                Format.rate(FleetMath.rate(REFERENCE_FLEET * FleetMath.robotPower(tier), 1))).withStyle(ChatFormatting.GRAY));
        return lines;
    }

    /** Full JEI description of a drone tier. */
    public static List<Component> droneDetails(int tier) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("tooltip.stellarharvest.drone.mines", tier));
        lines.add(power(tier));
        lines.add(Component.translatable("info.stellarharvest.launch_cost", Format.compact(FleetMath.launchCost(tier))));
        lines.add(Component.empty());
        lines.add(Component.translatable("info.stellarharvest.drone.table", REFERENCE_FLEET));
        for (int res = 1; res <= tier; res++) {
            lines.add(Component.translatable("info.stellarharvest.drone.table_row", res,
                    Format.rate(FleetMath.rate(REFERENCE_FLEET * FleetMath.robotPower(tier), res))));
        }
        lines.add(Component.empty());
        double exponent = ServerConfig.get(ServerConfig.FLEET_EXPONENT);
        lines.add(Component.translatable("info.stellarharvest.drone.scaling",
                Format.compact(Math.round(Math.pow(2, exponent) * 100) / 100.0)));
        lines.add(Component.translatable("tooltip.stellarharvest.drone.hint"));
        return lines;
    }

    /** JEI description of the beacon targeting {@code asteroid}. */
    public static List<Component> beaconDetails(Asteroid asteroid, Component outputName) {
        int tier = asteroid.tier();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("tooltip.stellarharvest.beacon.target", outputName));
        lines.add(Component.translatable("info.stellarharvest.beacon.tier", tier, tier));
        lines.add(Component.translatable("info.stellarharvest.install_cost", Format.compact(FleetMath.launchCost(tier))));
        lines.add(Component.translatable("info.stellarharvest.beacon.capacity", Format.compact(FleetMath.capacity(1))));
        lines.add(Component.translatable("info.stellarharvest.beacon.energy", Format.compact(FleetMath.energyPerItem(tier))));
        lines.add(Component.empty());
        long perBeacon = FleetMath.capacity(1);
        lines.add(Component.translatable("info.stellarharvest.beacon.table", Format.compact(perBeacon)));
        for (int robot = tier; robot <= Tiers.MAX; robot++) {
            lines.add(Component.translatable("info.stellarharvest.beacon.table_row", robot,
                    Format.rate(FleetMath.rate(perBeacon * FleetMath.robotPower(robot), tier))));
        }
        lines.add(Component.empty());
        lines.add(Component.translatable("tooltip.stellarharvest.beacon.hint"));
        return lines;
    }

    private static net.minecraft.network.chat.MutableComponent power(int tier) {
        String power = Format.compact(FleetMath.robotPower(tier));
        return Component.translatable("info.stellarharvest.drone.power", power, power);
    }
}
