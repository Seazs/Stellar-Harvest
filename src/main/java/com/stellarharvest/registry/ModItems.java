package com.stellarharvest.registry;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.Tiers;
import com.stellarharvest.item.MiningDroneItem;
import com.stellarharvest.item.TargetingBeaconItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(StellarHarvest.MOD_ID);

    public static final DeferredItem<Item> TARGETING_CORE = ITEMS.registerSimpleItem("targeting_core");
    public static final DeferredItem<Item> THRUSTER = ITEMS.registerSimpleItem("thruster");
    public static final DeferredItem<TargetingBeaconItem> TARGETING_BEACON =
            ITEMS.register("targeting_beacon", () -> new TargetingBeaconItem(new Item.Properties().stacksTo(16)));

    /** Mining drones, index 0 = tier 1. */
    public static final List<DeferredItem<MiningDroneItem>> DRONES = new ArrayList<>();

    static {
        for (int tier = 1; tier <= Tiers.MAX; tier++) {
            final int t = tier;
            Rarity rarity = t >= 5 ? Rarity.EPIC : t >= 3 ? Rarity.RARE : t == 2 ? Rarity.UNCOMMON : Rarity.COMMON;
            DRONES.add(ITEMS.register(droneName(t),
                    () -> new MiningDroneItem(t, new Item.Properties().stacksTo(64).rarity(rarity))));
        }
        ITEMS.registerSimpleBlockItem(ModBlocks.ORBITAL_LAUNCHER);
        ITEMS.registerSimpleBlockItem(ModBlocks.TARGETING_ARRAY);
        ITEMS.registerSimpleBlockItem(ModBlocks.TARGETING_RELAY);
        ITEMS.registerSimpleBlockItem(ModBlocks.ORBITAL_RECEIVER);
        ITEMS.registerSimpleBlockItem(ModBlocks.FLEET_TERMINAL);
        for (var block : ModBlocks.multiblockParts()) ITEMS.registerSimpleBlockItem(block);
    }

    private ModItems() {}

    public static String droneName(int tier) {
        return "mining_drone_t" + tier;
    }

    public static MiningDroneItem drone(int tier) {
        return DRONES.get(tier - 1).get();
    }
}
