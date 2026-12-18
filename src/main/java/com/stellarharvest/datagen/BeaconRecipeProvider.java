package com.stellarharvest.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.stellarharvest.StellarHarvest;
import com.stellarharvest.Tiers;
import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.asteroid.BuiltinAsteroids;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/**
 * Targeting beacon recipes, written as raw JSON: many asteroids reference items of optional mods that are
 * not present at datagen time, so the usual recipe builders cannot reference them. Every recipe carries
 * load conditions, so it only exists in game when all its ingredients do.
 * <p>Beacon = 4 storage blocks of the resource (corners) + 4 tier materials (sides) + targeting core.
 * When the storage block tag is empty, a fallback recipe uses the resource itself in the corners.
 */
public final class BeaconRecipeProvider implements DataProvider {
    /** Corner spec {@code fluid:#ns:tag}: the bucket of any fluid in that fluid tag. */
    public static final String FLUID_PREFIX = "fluid:#";
    private final PackOutput.PathProvider recipes;

    public BeaconRecipeProvider(PackOutput output) {
        this.recipes = output.createPathProvider(PackOutput.Target.DATA_PACK, "recipe");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (Map.Entry<String, Asteroid> entry : BuiltinAsteroids.ALL.entrySet()) {
            String name = entry.getKey();
            Asteroid asteroid = entry.getValue();
            String material = "#" + Tiers.materialTag(asteroid.tier()).location();

            JsonArray main = conditions(material, asteroid.output(), asteroid.beaconBlock());
            writes.add(save(cache, name, recipe(name, asteroid.beaconBlock(), material, main)));

            if (asteroid.beaconBlock().startsWith("#") && !asteroid.beaconBlock().equals(asteroid.output())) {
                JsonArray fallback = conditions(material, asteroid.output());
                fallback.add(tagEmpty(asteroid.beaconBlock().substring(1)));
                writes.add(save(cache, name + "_fallback", recipe(name, asteroid.output(), material, fallback)));
            }
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> save(CachedOutput cache, String path, JsonObject json) {
        Path file = recipes.json(StellarHarvest.id("targeting_beacon/" + path));
        return DataProvider.saveStable(cache, json, file);
    }

    private static JsonObject recipe(String name, String corner, String material, JsonArray conditions) {
        JsonObject json = new JsonObject();
        json.add("neoforge:conditions", conditions);
        json.addProperty("type", "minecraft:crafting_shaped");
        json.addProperty("category", "misc");
        json.addProperty("group", StellarHarvest.MOD_ID + ":targeting_beacon");
        JsonObject key = new JsonObject();
        key.add("B", ingredient(corner));
        key.add("M", ingredient(material));
        key.add("C", ingredient(StellarHarvest.id("targeting_core").toString()));
        json.add("key", key);
        JsonArray pattern = new JsonArray();
        pattern.add("BMB");
        pattern.add("MCM");
        pattern.add("BMB");
        json.add("pattern", pattern);
        JsonObject result = new JsonObject();
        JsonObject components = new JsonObject();
        components.addProperty(StellarHarvest.id("target").toString(), StellarHarvest.id(name).toString());
        result.add("components", components);
        result.addProperty("count", 1);
        result.addProperty("id", StellarHarvest.id("targeting_beacon").toString());
        json.add("result", result);
        return json;
    }

    private static JsonArray conditions(String... specs) {
        JsonArray array = new JsonArray();
        List<String> seen = new ArrayList<>();
        for (String spec : specs) {
            if (seen.contains(spec)) continue;
            seen.add(spec);
            if (spec.startsWith(FLUID_PREFIX)) {
                continue; // fluid tags cannot be checked by a load condition: the ingredient simply matches nothing
            } else if (spec.startsWith("#")) {
                JsonObject not = new JsonObject();
                not.addProperty("type", "neoforge:not");
                not.add("value", tagEmpty(spec.substring(1)));
                array.add(not);
            } else if (!spec.startsWith("minecraft:")) {
                JsonObject exists = new JsonObject();
                exists.addProperty("type", "neoforge:item_exists");
                exists.addProperty("item", spec);
                array.add(exists);
            }
        }
        return array;
    }

    private static JsonElement tagEmpty(String tag) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "neoforge:tag_empty");
        json.addProperty("tag", tag);
        return json;
    }

    private static JsonObject ingredient(String spec) {
        JsonObject json = new JsonObject();
        if (spec.startsWith(FLUID_PREFIX)) {
            // any bucket of a fluid in the tag (every mod's liquid experience bucket, for instance)
            json.addProperty("type", StellarHarvest.id("fluid_bucket").toString());
            json.addProperty("tag", spec.substring(FLUID_PREFIX.length()));
        } else if (spec.startsWith("#")) json.addProperty("tag", spec.substring(1));
        else json.addProperty("item", spec);
        return json;
    }

    @Override
    public String getName() {
        return "Stellar Harvest targeting beacon recipes";
    }
}
