package com.stellarharvest;

import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** Resource / robot tiers (1..MAX). Each tier has a signature crafting material. */
public final class Tiers {
    public static final int MAX = 6;

    private static final List<String> MATERIAL_TAGS = List.of(
            "c:ingots/iron",
            "c:ingots/gold",
            "c:gems/diamond",
            "c:ingots/netherite",
            "c:ingots/allthemodium",
            "c:ingots/unobtainium");

    private Tiers() {}

    public static TagKey<Item> materialTag(int tier) {
        return TagKey.create(Registries.ITEM, ResourceLocation.parse(MATERIAL_TAGS.get(tier - 1)));
    }

    public static boolean isValid(int tier) {
        return tier >= 1 && tier <= MAX;
    }
}
