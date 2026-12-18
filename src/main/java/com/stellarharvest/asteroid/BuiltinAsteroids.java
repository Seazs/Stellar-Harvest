package com.stellarharvest.asteroid;

import static com.stellarharvest.asteroid.AsteroidShape.DUST;
import static com.stellarharvest.asteroid.AsteroidShape.GEM;
import static com.stellarharvest.asteroid.AsteroidShape.INGOT;
import static com.stellarharvest.asteroid.AsteroidShape.MOB;
import static com.stellarharvest.asteroid.AsteroidShape.ROCK;
import static com.stellarharvest.asteroid.AsteroidShape.STAR;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Default asteroid set shipped with the mod (written to the datapack by datagen).
 * Covers the resources Mystical Agriculture / Agradditions (and ATM10's additions) can farm.
 * Tiers follow Mystical Agriculture exactly (see docs/reference/mystical_agriculture_tiers.md): MA tier N -> tier N,
 * Insanium (Agradditions) and ATM10's "magical" crops (allthemodium, vibranium, unobtainium) -> tier 6.
 * Asteroids whose output does not exist in the instance (mod missing, empty tag) are hidden automatically.
 */
public final class BuiltinAsteroids {
    public static final Map<String, Asteroid> ALL = new LinkedHashMap<>();

    static {
        // ---- Tier 1 — iron robots — Inferium --------------------------------------------------------------
        add("stone", "minecraft:stone", 1, "minecraft:stone", ROCK, 0x8F8F8F);
        add("dirt", "minecraft:dirt", 1, "minecraft:dirt", ROCK, 0x8A5A3B);
        add("wood", "minecraft:oak_log", 1, "#minecraft:logs", ROCK, 0x9C7A48);
        add("ice", "minecraft:ice", 1, "minecraft:packed_ice", ROCK, 0x9CC3FF);
        add("deepslate", "minecraft:deepslate", 1, "minecraft:deepslate", ROCK, 0x737380);
        add("inferium", "mysticalagriculture:inferium_essence", 1, "#c:storage_blocks/inferium_essence", DUST, 0x8BC34A);
        add("air", "mysticalagriculture:air_essence", 1, "mysticalagriculture:air_essence", DUST, 0xDAD64D);
        add("earth", "mysticalagriculture:earth_essence", 1, "mysticalagriculture:earth_essence", DUST, 0x54DA4D);
        add("water", "mysticalagriculture:water_essence", 1, "mysticalagriculture:water_essence", DUST, 0x4D7EDA);
        add("fire", "mysticalagriculture:fire_essence", 1, "mysticalagriculture:fire_essence", DUST, 0xDA4D4D);

        // ---- Tier 2 — gold robots — Prudentium ------------------------------------------------------------
        add("basalt", "minecraft:basalt", 2, "minecraft:basalt", ROCK, 0x80808A);
        add("netherrack", "minecraft:netherrack", 2, "minecraft:netherrack", ROCK, 0x8B3A3A);
        add("honey", "minecraft:honeycomb", 2, "minecraft:honeycomb_block", DUST, 0xF2B32B);
        add("marble", "#mysticalagriculture:material/marble", 2, "#mysticalagriculture:material/marble", ROCK, 0xE8E4DC);
        add("limestone", "#mysticalagriculture:material/limestone", 2, "#mysticalagriculture:material/limestone", ROCK, 0xD6CFA8);
        add("coal", "minecraft:coal", 2, "#c:storage_blocks/coal", DUST, 0x5A5A5A);
        add("amethyst", "minecraft:amethyst_shard", 2, "minecraft:amethyst_block", GEM, 0xA77BE0);
        metal("aluminum", 2, 0xC9D2DA);
        gem("apatite", 2, 0x4FB3E8);
        add("rubber", "#c:rubber", 2, "#c:rubber", DUST, 0x606060);
        add("silicon", "#c:silicon", 2, "#c:silicon", GEM, 0x7A7F8C);
        add("sulfur", "#c:dusts/sulfur", 2, "#c:storage_blocks/sulfur", DUST, 0xE8DC4A);
        add("saltpeter", "#c:dusts/saltpeter", 2, "#c:storage_blocks/saltpeter", DUST, 0xEDE7E1);
        add("grains_of_infinity", "enderio:grains_of_infinity", 2, "enderio:grains_of_infinity", DUST, 0x4A4A55);
        add("menril", "integrateddynamics:menril_berries", 2, "integrateddynamics:menril_berries", DUST, 0x6C8FC9);
        add("kivi", "xycraft_world:kivi", 2, "xycraft_world:kivi", ROCK, 0x807F7C);
        add("pig", "minecraft:porkchop", 2, "minecraft:porkchop", MOB, 0xF0A5A2);
        add("chicken", "minecraft:feather", 2, "minecraft:feather", MOB, 0xF2F2F2);
        add("cow", "minecraft:leather", 2, "minecraft:leather", MOB, 0x8A5A3A);
        add("sheep", "minecraft:white_wool", 2, "minecraft:white_wool", MOB, 0xE9ECEC);
        add("squid", "minecraft:ink_sac", 2, "minecraft:ink_sac", MOB, 0x5A6A9B);
        add("fish", "minecraft:cod", 2, "minecraft:cod", MOB, 0xC6A57A);
        add("slime", "minecraft:slime_ball", 2, "minecraft:slime_block", MOB, 0x7EC85A);
        add("turtle", "minecraft:turtle_scute", 2, "minecraft:turtle_scute", MOB, 0x4CA34C);
        add("armadillo", "minecraft:armadillo_scute", 2, "minecraft:armadillo_scute", MOB, 0xA86B5E);
        add("nature", "mysticalagriculture:nature_essence", 2, "mysticalagriculture:nature_essence", DUST, 0x6CD64A);
        add("dye", "mysticalagriculture:dye_essence", 2, "mysticalagriculture:dye_essence", DUST, 0xE07AD9);
        add("coral", "mysticalagriculture:coral_essence", 2, "mysticalagriculture:coral_essence", DUST, 0xFF6FA8);
        add("mystical_flower", "#botania:mystical_flowers", 2, "#botania:mystical_flowers", DUST, 0xF5A3E0);
        add("unexplored_wood", "#regions_unexplored:logs", 2, "#regions_unexplored:logs", ROCK, 0xB08A5A);

        // ---- Tier 3 — diamond robots — Tertium ------------------------------------------------------------
        add("prismarine", "minecraft:prismarine_shard", 3, "minecraft:prismarine", GEM, 0x5DB8A6);
        add("obsidian", "minecraft:obsidian", 3, "minecraft:obsidian", ROCK, 0x6A55A0);
        add("sculk", "minecraft:sculk", 3, "minecraft:sculk", ROCK, 0x1F8FA3);
        metal("iron", 3, 0xD8D8D8);
        metal("copper", 3, 0xE07A4F);
        add("quartz", "#c:gems/quartz", 3, "#c:storage_blocks/quartz", GEM, 0xEDE6DD);
        add("glowstone", "#c:dusts/glowstone", 3, "minecraft:glowstone", DUST, 0xFFD35C);
        add("redstone", "#c:dusts/redstone", 3, "#c:storage_blocks/redstone", DUST, 0xE01B1B);
        metal("tin", 3, 0xB4C8DA);
        metal("bronze", 3, 0xD49A52);
        metal("zinc", 3, 0xB8C7B0);
        metal("brass", 3, 0xE6C45C);
        metal("silver", 3, 0xC7DDEB);
        metal("lead", 3, 0x7E82AA);
        metal("graphite", 3, 0x6A6A6A);
        metal("amethyst_bronze", 3, 0xC47EBA);
        metal("slimesteel", 3, 0x6ED8CC);
        metal("pig_iron", 3, 0xE8A3A3);
        metal("azure_silver", 3, 0xFABEFC);
        metal("crimson_iron", 3, 0xFC6087);
        gem("certus_quartz", 3, 0xB9E2F5);
        gem("black_quartz", 3, 0x585858);
        gem("xychorium", 3, 0x3DD6C4);
        add("sky_stone", "ae2:sky_stone_block", 3, "ae2:sky_stone_block", ROCK, 0x56677A);
        add("quartz_enriched_iron", "refinedstorage:quartz_enriched_iron", 3, "refinedstorage:quartz_enriched_iron_block", INGOT, 0xBFC3C9);
        add("copper_alloy", "enderio:copper_alloy_ingot", 3, "enderio:copper_alloy_block", INGOT, 0xD58C57);
        add("redstone_alloy", "enderio:redstone_alloy_ingot", 3, "enderio:redstone_alloy_block", INGOT, 0xC23A3A);
        add("conductive_alloy", "enderio:conductive_alloy_ingot", 3, "enderio:conductive_alloy_block", INGOT, 0xD9A48F);
        add("manasteel", "botania:manasteel_ingot", 3, "botania:manasteel_block", INGOT, 0x5A9CF0);
        add("steeleaf", "twilightforest:steeleaf_ingot", 3, "twilightforest:steeleaf_block", INGOT, 0x5BA33A);
        add("ironwood", "twilightforest:ironwood_ingot", 3, "twilightforest:ironwood_block", INGOT, 0x8C7A55);
        add("aquamarine", "astralsorcery:aquamarine", 3, "astralsorcery:aquamarine", GEM, 0x6FD3E0);
        add("darkstone", "forbidden_arcanus:darkstone", 3, "forbidden_arcanus:darkstone", ROCK, 0x5A5680);
        add("zombie", "minecraft:rotten_flesh", 3, "minecraft:rotten_flesh", MOB, 0x6B8F4E);
        add("skeleton", "minecraft:bone", 3, "minecraft:bone_block", MOB, 0xE3E0CF);
        add("creeper", "minecraft:gunpowder", 3, "minecraft:gunpowder", MOB, 0x4FC24F);
        add("spider", "minecraft:string", 3, "minecraft:string", MOB, 0x6B5A4E);
        add("phantom", "minecraft:phantom_membrane", 3, "minecraft:phantom_membrane", MOB, 0x8CA0C9);
        add("rabbit", "minecraft:rabbit_hide", 3, "minecraft:rabbit_hide", MOB, 0xC9A37A);
        add("blizz", "thermal:blizz_rod", 3, "thermal:blizz_rod", MOB, 0x9FD9F5);
        add("blitz", "thermal:blitz_rod", 3, "thermal:blitz_rod", MOB, 0xF5F0A0);
        add("basalz", "thermal:basalz_rod", 3, "thermal:basalz_rod", MOB, 0x6B5A55);
        add("prosperity", "mysticalagriculture:prosperity_shard", 3, "#c:storage_blocks/prosperity", GEM, 0xE6E6E6);

        // ---- Tier 4 — netherite robots — Imperium ---------------------------------------------------------
        metal("gold", 4, 0xFFD83D);
        gem("lapis", 4, 0x2F5BD6);
        add("end_stone", "minecraft:end_stone", 4, "minecraft:end_stone", ROCK, 0xE4E6A8);
        metal("steel", 4, 0x8A8F96);
        metal("nickel", 4, 0xD9D5B0);
        metal("constantan", 4, 0xD9A066);
        metal("electrum", 4, 0xF0E07A);
        metal("invar", 4, 0xB5BDB5);
        metal("uranium", 4, 0x6CD64A);
        metal("osmium", 4, 0xA9C3D9);
        metal("signalum", 4, 0xFF7A2E);
        metal("lumium", 4, 0xFFF2A8);
        metal("hop_graphite", 4, 0x747474);
        metal("cobalt", 4, 0x3F7FF0);
        metal("rose_gold", 4, 0xF2A88C);
        metal("compressed_iron", 4, 0x9AA0A6);
        metal("refined_glowstone", 4, 0xFFE27A);
        metal("refined_obsidian", 4, 0x6B4FA0);
        gem("ruby", 4, 0xE0204A);
        gem("sapphire", 4, 0x2F4FE0);
        gem("peridot", 4, 0x8CD63A);
        gem("fluorite", 4, 0x6CF0D9);
        gem("fluix", 4, 0x8A5AE0);
        add("flux_infused_ingot", "redstone_arsenal:flux_ingot", 4, "redstone_arsenal:flux_metal_block", INGOT, 0xE0462E);
        add("soularium", "enderio:soularium_ingot", 4, "enderio:soularium_block", INGOT, 0x7A5A3A);
        add("dark_steel", "enderio:dark_steel_ingot", 4, "enderio:dark_steel_block", INGOT, 0x6E6E6E);
        add("pulsating_alloy", "enderio:pulsating_alloy_ingot", 4, "enderio:pulsating_alloy_block", INGOT, 0x6CE0A0);
        add("energetic_alloy", "enderio:energetic_alloy_ingot", 4, "enderio:energetic_alloy_block", INGOT, 0xF0A040);
        add("elementium", "botania:elementium_ingot", 4, "botania:elementium_block", INGOT, 0xF08CD0);
        add("knightmetal", "twilightforest:knightmetal_ingot", 4, "twilightforest:knightmetal_block", INGOT, 0xC9D9A8);
        add("fiery_ingot", "twilightforest:fiery_ingot", 4, "twilightforest:fiery_block", INGOT, 0xD9461E);
        add("starmetal", "astralsorcery:starmetal_ingot", 4, "astralsorcery:starmetal", INGOT, 0x3A4AC9);
        add("energized_steel", "powah:steel_energized", 4, "powah:energized_steel_block", INGOT, 0xE0C060);
        add("blazing_crystal", "powah:crystal_blazing", 4, "powah:blazing_crystal_block", GEM, 0xFFB347);
        add("breeze", "minecraft:breeze_rod", 4, "minecraft:breeze_rod", MOB, 0x9FB0F0);
        add("blaze", "minecraft:blaze_rod", 4, "minecraft:blaze_rod", MOB, 0xFFB000);
        add("ghast", "minecraft:ghast_tear", 4, "minecraft:ghast_tear", MOB, 0xE6F0F0);
        add("enderman", "minecraft:ender_pearl", 4, "minecraft:ender_pearl", MOB, 0x1F8F7A);
        add("experience", "mysticalagriculture:experience_droplet", 4, "mysticalagriculture:experience_droplet", STAR, 0x9DF55C);
        add("soulium", "mysticalagriculture:soulium_dust", 4, "mysticalagriculture:soulium_dust", DUST, 0x8C6A54);

        // ---- Tier 5 — allthemodium robots — Supremium -----------------------------------------------------
        gem("diamond", 5, 0x5CE1E6);
        gem("emerald", 5, 0x2ED66B);
        metal("platinum", 5, 0x9FE0F0);
        metal("iridium", 5, 0xE6E6F0);
        metal("enderium", 5, 0x1F6F6F);
        metal("manyullyn", 5, 0xA05AD9);
        metal("queens_slime", 5, 0x3AB08C);
        metal("hepatizon", 5, 0x5A4A7A);
        metal("draconium", 5, 0x8A3AD9);
        metal("yellorium", 5, 0xD9E03A);
        metal("cyanite", 5, 0x3A8FD9);
        add("flux_infused_gem", "redstone_arsenal:flux_gem", 5, "redstone_arsenal:flux_gem_block", GEM, 0xF05A3A);
        add("vibrant_alloy", "enderio:vibrant_alloy_ingot", 5, "enderio:vibrant_alloy_block", INGOT, 0xA0E05A);
        add("end_steel", "enderio:end_steel_ingot", 5, "enderio:end_steel_block", INGOT, 0xE0E0B0);
        add("terrasteel", "botania:terrasteel_ingot", 5, "botania:terrasteel_block", INGOT, 0x4AD94A);
        add("rock_crystal", "astralsorcery:rock_crystal", 5, "astralsorcery:rock_crystal", GEM, 0xE6F5FF);
        add("niotic_crystal", "powah:crystal_niotic", 5, "powah:niotic_crystal_block", GEM, 0x5AB0F0);
        add("spirited_crystal", "powah:crystal_spirited", 5, "powah:spirited_crystal_block", GEM, 0x6CF06C);
        add("uraninite", "powah:uraninite", 5, "powah:uraninite_block", GEM, 0x4AE04A);
        add("wither_skeleton", "minecraft:wither_skeleton_skull", 5, "minecraft:wither_skeleton_skull", MOB, 0x5E5E5E);
        metal("netherite", 5, 0x7A6A70);
        add("entro", "extendedae:entro_crystal", 5, "#c:storage_blocks/entro", GEM, 0x5FD7E8);
        add("sky_steel", "megacells:sky_steel_ingot", 5, "#c:storage_blocks/sky_steel", INGOT, 0x9AA6B8);

        // ---- Tier 6 — unobtainium robots — Insanium + ATM10 "magical" -------------------------------------
        add("nether_star", "minecraft:nether_star", 6, "minecraft:nether_star", STAR, 0xF5F5D0);
        add("gaia_spirit", "botania:life_essence", 6, "botania:life_essence", STAR, 0x7AF0A0);
        add("awakened_draconium", "#c:ingots/draconium_awakened", 6, "#c:storage_blocks/draconium_awakened", INGOT, 0xF0702E);
        metal("neutronium", 6, 0x6E6E6E);
        add("nitro_crystal", "powah:crystal_nitro", 6, "powah:nitro_crystal_block", STAR, 0xE03A3A);
        metal("allthemodium", 6, 0xFCFC3D);
        metal("vibranium", 6, 0x26DB86);
        metal("unobtainium", 6, 0xCE51E0);
        add("dragon_egg", "minecraft:dragon_egg", 6, "minecraft:dragon_egg", STAR, 0xB05AF0);
    }

    private BuiltinAsteroids() {}

    private static void metal(String name, int tier, int color) {
        add(name, "#c:ingots/" + name, tier, "#c:storage_blocks/" + name, INGOT, color);
    }

    private static void gem(String name, int tier, int color) {
        add(name, "#c:gems/" + name, tier, "#c:storage_blocks/" + name, GEM, color);
    }

    private static void add(String name, String output, int tier, String beaconBlock, AsteroidShape shape, int color) {
        if (ALL.put(name, new Asteroid(output, tier, beaconBlock, shape, color)) != null) {
            throw new IllegalStateException("Duplicate asteroid " + name);
        }
    }
}
