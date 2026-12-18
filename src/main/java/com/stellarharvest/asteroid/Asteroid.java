package com.stellarharvest.asteroid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.stellarharvest.Tiers;

/**
 * A minable asteroid, loaded from datapacks ({@code data/<ns>/stellarharvest/asteroid/<name>.json}).
 *
 * @param output      produced item: an item id ({@code minecraft:coal}) or an item tag ({@code #c:ingots/iron})
 * @param tier        resource tier (1..6); a robot of tier N mines tiers <= N
 * @param beaconBlock block (or item) used to craft the targeting beacon (item id, {@code #tag},
 *                    or {@code fluid:#tag} for any bucket of a fluid in that fluid tag)
 * @param shape       icon drawn on the targeting beacon
 * @param color       RGB tint of that icon
 */
public record Asteroid(String output, int tier, String beaconBlock, AsteroidShape shape, int color) {
    private static final Codec<Integer> HEX_COLOR = Codec.STRING.comapFlatMap(s -> {
        try {
            return DataResult.success(Integer.parseInt(s.startsWith("#") ? s.substring(1) : s, 16) & 0xFFFFFF);
        } catch (NumberFormatException e) {
            return DataResult.error(() -> "Invalid color " + s + ", expected #RRGGBB");
        }
    }, c -> String.format("#%06X", c));

    public static final Codec<Asteroid> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("output").forGetter(Asteroid::output),
            Codec.intRange(1, Tiers.MAX).fieldOf("tier").forGetter(Asteroid::tier),
            Codec.STRING.fieldOf("beacon_block").forGetter(Asteroid::beaconBlock),
            AsteroidShape.CODEC.optionalFieldOf("shape", AsteroidShape.ROCK).forGetter(Asteroid::shape),
            HEX_COLOR.optionalFieldOf("color", 0xFFFFFF).forGetter(Asteroid::color)
    ).apply(i, Asteroid::new));
}
