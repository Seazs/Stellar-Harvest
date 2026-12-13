package com.stellarharvest.datagen;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.Tiers;
import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.asteroid.BuiltinAsteroids;
import com.stellarharvest.registry.ModBlocks;
import com.stellarharvest.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.NotCondition;
import net.neoforged.neoforge.common.conditions.TagEmptyCondition;

public class ModRecipeProvider extends RecipeProvider {
    private static final TagKey<Item> ALLTHEMODIUM = itemTag("c:ingots/allthemodium");
    private static final TagKey<Item> UNOBTAINIUM = itemTag("c:ingots/unobtainium");

    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput out) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.TARGETING_CORE)
                .pattern(" R ").pattern("GCG").pattern(" R ")
                .define('R', Tags.Items.DUSTS_REDSTONE).define('G', Tags.Items.GLASS_BLOCKS).define('C', Items.COMPASS)
                .unlockedBy("has_compass", has(Items.COMPASS))
                .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.THRUSTER, 2)
                .pattern(" I ").pattern("IFI").pattern("I I")
                .define('I', Tags.Items.INGOTS_IRON).define('F', Items.FURNACE)
                .unlockedBy("has_iron", has(Tags.Items.INGOTS_IRON))
                .save(out);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.ORBITAL_LAUNCHER)
                .pattern("BCB").pattern("TFT").pattern("BRB")
                .define('B', Tags.Items.STORAGE_BLOCKS_IRON).define('C', ModItems.TARGETING_CORE)
                .define('T', ModItems.THRUSTER).define('F', Items.BLAST_FURNACE).define('R', Tags.Items.STORAGE_BLOCKS_REDSTONE)
                .unlockedBy("has_core", has(ModItems.TARGETING_CORE))
                .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.TARGETING_ARRAY)
                .pattern("ICI").pattern("CHC").pattern("IRI")
                .define('I', Tags.Items.STORAGE_BLOCKS_IRON).define('C', ModItems.TARGETING_CORE)
                .define('H', Items.HOPPER).define('R', Tags.Items.STORAGE_BLOCKS_REDSTONE)
                .unlockedBy("has_core", has(ModItems.TARGETING_CORE))
                .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.ORBITAL_RECEIVER)
                .pattern("GDG").pattern("ICI").pattern("IRI")
                .define('G', Tags.Items.GLASS_BLOCKS).define('D', Items.DAYLIGHT_DETECTOR).define('I', Tags.Items.INGOTS_IRON)
                .define('C', ModItems.TARGETING_CORE).define('R', Tags.Items.STORAGE_BLOCKS_REDSTONE)
                .unlockedBy("has_core", has(ModItems.TARGETING_CORE))
                .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.FLEET_TERMINAL)
                .pattern("IGI").pattern("ICI").pattern("IRI")
                .define('I', Tags.Items.INGOTS_IRON).define('G', Tags.Items.GLASS_PANES).define('C', ModItems.TARGETING_CORE)
                .define('R', Items.COMPARATOR)
                .unlockedBy("has_core", has(ModItems.TARGETING_CORE))
                .save(out);

        drones(out);
    }

    /** Drone tier N = tier material around the tier N-1 drone, on two thrusters. */
    private void drones(RecipeOutput out) {
        for (int tier = 1; tier <= 4; tier++) {
            ShapedRecipeBuilder b = ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.drone(tier))
                    .pattern("MMM").pattern("MPM").pattern("T T")
                    .define('M', Tiers.materialTag(tier)).define('T', ModItems.THRUSTER)
                    .unlockedBy("has_thruster", has(ModItems.THRUSTER));
            if (tier == 1) b.define('P', ModItems.TARGETING_CORE);
            else b.define('P', ModItems.drone(tier - 1));
            b.save(out);
        }

        // Tier 5: allthemodium (ATM), or netherite blocks when allthemodium does not exist.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.drone(5))
                .pattern("MMM").pattern("MPM").pattern("T T")
                .define('M', ALLTHEMODIUM).define('P', ModItems.drone(4)).define('T', ModItems.THRUSTER)
                .unlockedBy("has_drone", has(ModItems.drone(4)))
                .save(out.withConditions(notEmpty(ALLTHEMODIUM)));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.drone(5))
                .pattern("BBB").pattern("BPB").pattern("T T")
                .define('B', Tags.Items.STORAGE_BLOCKS_NETHERITE).define('P', ModItems.drone(4)).define('T', ModItems.THRUSTER)
                .unlockedBy("has_drone", has(ModItems.drone(4)))
                .save(out.withConditions(new TagEmptyCondition(ALLTHEMODIUM.location())),
                        StellarHarvest.id(ModItems.droneName(5) + "_fallback"));

        // Tier 6: unobtainium + nether star (ATM), or netherite blocks + nether stars otherwise.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.drone(6))
                .pattern("MSM").pattern("MPM").pattern("T T")
                .define('M', UNOBTAINIUM).define('S', Tags.Items.NETHER_STARS).define('P', ModItems.drone(5))
                .define('T', ModItems.THRUSTER)
                .unlockedBy("has_drone", has(ModItems.drone(5)))
                .save(out.withConditions(notEmpty(UNOBTAINIUM)));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.drone(6))
                .pattern("SBS").pattern("BPB").pattern("T T")
                .define('B', Tags.Items.STORAGE_BLOCKS_NETHERITE).define('S', Tags.Items.NETHER_STARS)
                .define('P', ModItems.drone(5)).define('T', ModItems.THRUSTER)
                .unlockedBy("has_drone", has(ModItems.drone(5)))
                .save(out.withConditions(new TagEmptyCondition(UNOBTAINIUM.location())),
                        StellarHarvest.id(ModItems.droneName(6) + "_fallback"));
    }

    private static void addTagCondition(List<ICondition> conditions, String spec) {
        if (spec.startsWith("#")) conditions.add(notEmpty(itemTag(spec.substring(1))));
    }

    private static Ingredient ingredient(String spec) {
        if (spec.startsWith("#")) return Ingredient.of(itemTag(spec.substring(1)));
        return Ingredient.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse(spec)));
    }

    private static ICondition notEmpty(TagKey<Item> tag) {
        return new NotCondition(new TagEmptyCondition(tag.location()));
    }

    private static TagKey<Item> itemTag(String id) {
        return TagKey.create(Registries.ITEM, ResourceLocation.parse(id));
    }
}
