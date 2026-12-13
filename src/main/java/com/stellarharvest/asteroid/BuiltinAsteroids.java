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
 * Tiers: MA 1-3 -> 1, MA 4 -> 2, MA 5 -> 3, netherite and MA 6 -> 4, Allthemodium/Vibranium -> 5, Unobtainium -> 6.
 * Asteroids whose output does not exist in the instance (mod missing, empty tag) are hidden automatically.
 */
public final class BuiltinAsteroids {
    public static final Map<String, Asteroid> ALL = new LinkedHashMap<>();

    static {
        // ---- Tier 1 — iron robots ---------------------------------------------------------------
        // vanilla blocks
        add("stone", "minecraft:stone", 1, "minecraft:stone", ROCK, 0x8F8F8F);
        add("dirt", "minecraft:dirt", 1, "minecraft:dirt", ROCK, 0x8A5A3B);
        add("wood", "minecraft:oak_log", 1, "#minecraft:logs", ROCK, 0x9C7A48);
        add("ice", "minecraft:ice", 1, "minecraft:packed_ice", ROCK, 0x9CC3FF);
        add("deepslate", "minecraft:deepslate", 1, "minecraft:deepslate", ROCK, 0x737380);
        add("basalt", "minecraft:basalt", 1, "minecraft:basalt", ROCK, 0x80808A);
        add("netherrack", "minecraft:netherrack", 1, "minecraft:netherrack", ROCK, 0x8B3A3A);
        add("prismarine", "minecraft:prismarine_shard", 1, "minecraft:prismarine", GEM, 0x5DB8A6);
        add("obsidian", "minecraft:obsidian", 1, "minecraft:obsidian", ROCK, 0x6A55A0);
        add("sculk", "minecraft:sculk", 1, "minecraft:sculk", ROCK, 0x1F8FA3);
        add("honey", "minecraft:honeycomb", 1, "minecraft:honeycomb_block", DUST, 0xF2B32B);
        add("marble", "#mysticalagriculture:material/marble", 1, "#mysticalagriculture:material/marble", ROCK, 0xE8E4DC);
        add("limestone", "#mysticalagriculture:material/limestone", 1, "#mysticalagriculture:material/limestone", ROCK, 0xD6CFA8);
        // vanilla resources
        add("coal", "minecraft:coal", 1, "#c:storage_blocks/coal", DUST, 0x5A5A5A);
        metal("iron", 1, 0xD8D8D8);
        metal("copper", 1, 0xE07A4F);
        add("amethyst", "minecraft:amethyst_shard", 1, "minecraft:amethyst_block", GEM, 0xA77BE0);
        add("quartz", "#c:gems/quartz", 1, "#c:storage_blocks/quartz", GEM, 0xEDE6DD);
        add("glowstone", "#c:dusts/glowstone", 1, "minecraft:glowstone", DUST, 0xFFD35C);
        add("redstone", "#c:dusts/redstone", 1, "#c:storage_blocks/redstone", DUST, 0xE01B1B);
        // modded resources
        metal("aluminum", 1, 0xC9D2DA);
        metal("tin", 1, 0xB4C8DA);
        metal("bronze", 1, 0xD49A52);
        metal("zinc", 1, 0xB8C7B0);
        metal("brass", 1, 0xE6C45C);
        metal("silver", 1, 0xC7DDEB);
        metal("lead", 1, 0x7E82AA);
        metal("graphite", 1, 0x6A6A6A);
        metal("amethyst_bronze", 1, 0xC47EBA);
        metal("slimesteel", 1, 0x6ED8CC);
        metal("pig_iron", 1, 0xE8A3A3);
        metal("azure_silver", 1, 0xFABEFC);
        metal("crimson_iron", 1, 0xFC6087);
        gem("apatite", 1, 0x4FB3E8);
        gem("certus_quartz", 1, 0xB9E2F5);
        gem("black_quartz", 1, 0x585858);
        gem("xychorium", 1, 0x3DD6C4);
        add("rubber", "#c:rubber", 1, "#c:rubber", DUST, 0x606060);
        add("silicon", "#c:silicon", 1, "#c:silicon", GEM, 0x7A7F8C);
        add("sulfur", "#c:dusts/sulfur", 1, "#c:storage_blocks/sulfur", DUST, 0xE8DC4A);
        add("saltpeter", "#c:dusts/saltpeter", 1, "#c:storage_blocks/saltpeter", DUST, 0xEDE7E1);
        add("sky_stone", "ae2:sky_stone_block", 1, "ae2:sky_stone_block", ROCK, 0x56677A);
        add("quartz_enriched_iron", "refinedstorage:quartz_enriched_iron", 1, "refinedstorage:quartz_enriched_iron_block", INGOT, 0xBFC3C9);
        add("grains_of_infinity", "enderio:grains_of_infinity", 1, "enderio:grains_of_infinity", DUST, 0x4A4A55);
        add("copper_alloy", "enderio:copper_alloy_ingot", 1, "enderio:copper_alloy_block", INGOT, 0xD58C57);
        add("redstone_alloy", "enderio:redstone_alloy_ingot", 1, "enderio:redstone_alloy_block", INGOT, 0xC23A3A);
        add("conductive_alloy", "enderio:conductive_alloy_ingot", 1, "enderio:conductive_alloy_block", INGOT, 0xD9A48F);
        add("manasteel", "botania:manasteel_ingot", 1, "botania:manasteel_block", INGOT, 0x5A9CF0);
        add("steeleaf", "twilightforest:steeleaf_ingot", 1, "twilightforest:steeleaf_block", INGOT, 0x5BA33A);
        add("ironwood", "twilightforest:ironwood_ingot", 1, "twilightforest:ironwood_block", INGOT, 0x8C7A55);
        add("aquamarine", "astralsorcery:aquamarine", 1, "astralsorcery:aquamarine", GEM, 0x6FD3E0);
        add("menril", "integrateddynamics:menril_berries", 1, "integrateddynamics:menril_berries", DUST, 0x6C8FC9);
        add("kivi", "xycraft_world:kivi", 1, "xycraft_world:kivi", ROCK, 0x807F7C);
        add("darkstone", "forbidden_arcanus:darkstone", 1, "forbidden_arcanus:darkstone", ROCK, 0x5A5680);
        // mobs
        add("pig", "minecraft:porkchop", 1, "minecraft:porkchop", MOB, 0xF0A5A2);
        add("chicken", "minecraft:feather", 1, "minecraft:feather", MOB, 0xF2F2F2);
        add("cow", "minecraft:leather", 1, "minecraft:leather", MOB, 0x8A5A3A);
        add("sheep", "minecraft:white_wool", 1, "minecraft:white_wool", MOB, 0xE9ECEC);
        add("squid", "minecraft:ink_sac", 1, "minecraft:ink_sac", MOB, 0x5A6A9B);
        add("fish", "minecraft:cod", 1, "minecraft:cod", MOB, 0xC6A57A);
        add("slime", "minecraft:slime_ball", 1, "minecraft:slime_block", MOB, 0x7EC85A);
        add("turtle", "minecraft:turtle_scute", 1, "minecraft:turtle_scute", MOB, 0x4CA34C);
        add("armadillo", "minecraft:armadillo_scute", 1, "minecraft:armadillo_scute", MOB, 0xA86B5E);
        add("zombie", "minecraft:rotten_flesh", 1, "minecraft:rotten_flesh", MOB, 0x6B8F4E);
        add("skeleton", "minecraft:bone", 1, "minecraft:bone_block", MOB, 0xE3E0CF);
        add("creeper", "minecraft:gunpowder", 1, "minecraft:gunpowder", MOB, 0x4FC24F);
        add("spider", "minecraft:string", 1, "minecraft:string", MOB, 0x6B5A4E);
        add("phantom", "minecraft:phantom_membrane", 1, "minecraft:phantom_membrane", MOB, 0x8CA0C9);
        add("rabbit", "minecraft:rabbit_hide", 1, "minecraft:rabbit_hide", MOB, 0xC9A37A);
        add("blizz", "thermal:blizz_rod", 1, "thermal:blizz_rod", MOB, 0x9FD9F5);
        add("blitz", "thermal:blitz_rod", 1, "thermal:blitz_rod", MOB, 0xF5F0A0);
        add("basalz", "thermal:basalz_rod", 1, "thermal:basalz_rod", MOB, 0x6B5A55);

        // ---- Tier 2 — gold robots ---------------------------------------------------------------
        metal("gold", 2, 0xFFD83D);
        gem("lapis", 2, 0x2F5BD6);
        add("end_stone", "minecraft:end_stone", 2, "minecraft:end_stone", ROCK, 0xE4E6A8);
        metal("steel", 2, 0x8A8F96);
        metal("nickel", 2, 0xD9D5B0);
        metal("constantan", 2, 0xD9A066);
        metal("electrum", 2, 0xF0E07A);
        metal("invar", 2, 0xB5BDB5);
        metal("uranium", 2, 0x6CD64A);
        metal("osmium", 2, 0xA9C3D9);
        metal("signalum", 2, 0xFF7A2E);
        metal("lumium", 2, 0xFFF2A8);
        metal("hop_graphite", 2, 0x747474);
        metal("cobalt", 2, 0x3F7FF0);
        metal("rose_gold", 2, 0xF2A88C);
        metal("compressed_iron", 2, 0x9AA0A6);
        metal("refined_glowstone", 2, 0xFFE27A);
        metal("refined_obsidian", 2, 0x6B4FA0);
        gem("ruby", 2, 0xE0204A);
        gem("sapphire", 2, 0x2F4FE0);
        gem("peridot", 2, 0x8CD63A);
        gem("fluorite", 2, 0x6CF0D9);
        gem("fluix", 2, 0x8A5AE0);
        add("flux_infused_ingot", "redstone_arsenal:flux_ingot", 2, "redstone_arsenal:flux_metal_block", INGOT, 0xE0462E);
        add("soularium", "enderio:soularium_ingot", 2, "enderio:soularium_block", INGOT, 0x7A5A3A);
        add("dark_steel", "enderio:dark_steel_ingot", 2, "enderio:dark_steel_block", INGOT, 0x6E6E6E);
        add("pulsating_alloy", "enderio:pulsating_alloy_ingot", 2, "enderio:pulsating_alloy_block", INGOT, 0x6CE0A0);
        add("energetic_alloy", "enderio:energetic_alloy_ingot", 2, "enderio:energetic_alloy_block", INGOT, 0xF0A040);
        add("elementium", "botania:elementium_ingot", 2, "botania:elementium_block", INGOT, 0xF08CD0);
        add("knightmetal", "twilightforest:knightmetal_ingot", 2, "twilightforest:knightmetal_block", INGOT, 0xC9D9A8);
        add("fiery_ingot", "twilightforest:fiery_ingot", 2, "twilightforest:fiery_block", INGOT, 0xD9461E);
        add("starmetal", "astralsorcery:starmetal_ingot", 2, "astralsorcery:starmetal", INGOT, 0x3A4AC9);
        add("energized_steel", "powah:steel_energized", 2, "powah:energized_steel_block", INGOT, 0xE0C060);
        add("blazing_crystal", "powah:crystal_blazing", 2, "powah:blazing_crystal_block", GEM, 0xFFB347);
        add("breeze", "minecraft:breeze_rod", 2, "minecraft:breeze_rod", MOB, 0x9FB0F0);
        add("blaze", "minecraft:blaze_rod", 2, "minecraft:blaze_rod", MOB, 0xFFB000);
        add("ghast", "minecraft:ghast_tear", 2, "minecraft:ghast_tear", MOB, 0xE6F0F0);
        add("enderman", "minecraft:ender_pearl", 2, "minecraft:ender_pearl", MOB, 0x1F8F7A);

        // ---- Tier 3 — diamond robots ------------------------------------------------------------
        gem("diamond", 3, 0x5CE1E6);
        gem("emerald", 3, 0x2ED66B);
        metal("platinum", 3, 0x9FE0F0);
        metal("iridium", 3, 0xE6E6F0);
        metal("enderium", 3, 0x1F6F6F);
        metal("manyullyn", 3, 0xA05AD9);
        metal("queens_slime", 3, 0x3AB08C);
        metal("hepatizon", 3, 0x5A4A7A);
        metal("draconium", 3, 0x8A3AD9);
        metal("yellorium", 3, 0xD9E03A);
        metal("cyanite", 3, 0x3A8FD9);
        add("flux_infused_gem", "redstone_arsenal:flux_gem", 3, "redstone_arsenal:flux_gem_block", GEM, 0xF05A3A);
        add("vibrant_alloy", "enderio:vibrant_alloy_ingot", 3, "enderio:vibrant_alloy_block", INGOT, 0xA0E05A);
        add("end_steel", "enderio:end_steel_ingot", 3, "enderio:end_steel_block", INGOT, 0xE0E0B0);
        add("terrasteel", "botania:terrasteel_ingot", 3, "botania:terrasteel_block", INGOT, 0x4AD94A);
        add("rock_crystal", "astralsorcery:rock_crystal", 3, "astralsorcery:rock_crystal", GEM, 0xE6F5FF);
        add("niotic_crystal", "powah:crystal_niotic", 3, "powah:niotic_crystal_block", GEM, 0x5AB0F0);
        add("spirited_crystal", "powah:crystal_spirited", 3, "powah:spirited_crystal_block", GEM, 0x6CF06C);
        add("uraninite", "powah:uraninite", 3, "powah:uraninite_block", GEM, 0x4AE04A);
        add("wither_skeleton", "minecraft:wither_skeleton_skull", 3, "minecraft:wither_skeleton_skull", MOB, 0x5E5E5E);

        // ---- Tier 4 — netherite robots ----------------------------------------------------------
        metal("netherite", 4, 0x7A6A70);
        add("nether_star", "minecraft:nether_star", 4, "minecraft:nether_star", STAR, 0xF5F5D0);
        add("gaia_spirit", "botania:life_essence", 4, "botania:life_essence", STAR, 0x7AF0A0);
        add("awakened_draconium", "#c:ingots/draconium_awakened", 4, "#c:storage_blocks/draconium_awakened", INGOT, 0xF0702E);
        metal("neutronium", 4, 0x6E6E6E);
        add("nitro_crystal", "powah:crystal_nitro", 4, "powah:nitro_crystal_block", STAR, 0xE03A3A);

        // ---- Tier 5 — allthemodium robots -------------------------------------------------------
        metal("allthemodium", 5, 0xFCFC3D);
        metal("vibranium", 5, 0x26DB86);

        // ---- Tier 6 — unobtainium robots --------------------------------------------------------
        metal("unobtainium", 6, 0xCE51E0);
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
