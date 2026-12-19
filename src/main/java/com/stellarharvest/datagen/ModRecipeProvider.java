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
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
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
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.TARGETING_RELAY)
                .pattern("GCG").pattern(" I ").pattern("IRI")
                .define('G', Tags.Items.GLASS_PANES).define('C', ModItems.TARGETING_CORE)
                .define('I', Tags.Items.INGOTS_IRON).define('R', Tags.Items.DUSTS_REDSTONE)
                .unlockedBy("has_array", has(ModBlocks.TARGETING_ARRAY))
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
        launchPad(out);
        captureDish(out);
        guideBook(out);
    }

    /**
     * Book + Targeting Core gives the GuideME guide. GuideME is an optional dependency, so its item and data
     * component are looked up by id (present in the data run through the dev runtime) and the recipe only loads
     * when GuideME is installed.
     */
    @SuppressWarnings("unchecked")
    private void guideBook(RecipeOutput out) {
        ResourceLocation guideItem = ResourceLocation.fromNamespaceAndPath("guideme", "guide");
        ResourceLocation guideId = ResourceLocation.fromNamespaceAndPath("guideme", "guide_id");
        if (!BuiltInRegistries.ITEM.containsKey(guideItem) || !BuiltInRegistries.DATA_COMPONENT_TYPE.containsKey(guideId)) {
            throw new IllegalStateException("GuideME must be on the data run classpath to generate the guide recipe");
        }
        ItemStack book = new ItemStack(BuiltInRegistries.ITEM.get(guideItem));
        book.set((DataComponentType<ResourceLocation>) BuiltInRegistries.DATA_COMPONENT_TYPE.get(guideId), StellarHarvest.id("guide"));
        ShapelessRecipe recipe = new ShapelessRecipe("", CraftingBookCategory.MISC, book,
                NonNullList.of(Ingredient.EMPTY, Ingredient.of(Items.BOOK), Ingredient.of(ModItems.TARGETING_CORE.get())));
        out.withConditions(new ModLoadedCondition("guideme")).accept(StellarHarvest.id("guide"), recipe, null);
    }

    private void launchPad(RecipeOutput out) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.LAUNCH_PLATE, 8)
                .pattern("III").pattern("ISI").pattern("III")
                .define('I', Tags.Items.INGOTS_IRON).define('S', Items.SMOOTH_STONE)
                .unlockedBy("has_launcher", has(ModBlocks.ORBITAL_LAUNCHER))
                .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.LAUNCH_PLATE_HAZARD, 8)
                .pattern("PPP").pattern("PDP").pattern("PPP")
                .define('P', ModBlocks.LAUNCH_PLATE).define('D', Tags.Items.DYES_YELLOW)
                .unlockedBy("has_plate", has(ModBlocks.LAUNCH_PLATE))
                .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.LAUNCH_WELL)
                .pattern("PTP").pattern("TCT").pattern("PTP")
                .define('P', ModBlocks.LAUNCH_PLATE).define('T', ModItems.THRUSTER).define('C', ModItems.TARGETING_CORE)
                .unlockedBy("has_plate", has(ModBlocks.LAUNCH_PLATE))
                .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.LAUNCH_PAD_CONTROLLER)
                .pattern("PCP").pattern("TLT").pattern("PRP")
                .define('P', ModBlocks.LAUNCH_PLATE).define('C', ModItems.TARGETING_CORE).define('T', ModItems.THRUSTER)
                .define('L', ModBlocks.ORBITAL_LAUNCHER).define('R', Tags.Items.STORAGE_BLOCKS_REDSTONE)
                .unlockedBy("has_launcher", has(ModBlocks.ORBITAL_LAUNCHER))
                .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.DELUGE_TANK)
                .pattern("IGI").pattern("GWG").pattern("ICI")
                .define('I', Tags.Items.INGOTS_IRON).define('G', Tags.Items.GLASS_BLOCKS)
                .define('W', Items.WATER_BUCKET).define('C', ModBlocks.MACHINE_CASING)
                .unlockedBy("has_plate", has(ModBlocks.LAUNCH_PLATE))
                .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.SERVICE_TOWER_CAP)
                .pattern("ILI").pattern("ICI").pattern("III")
                .define('I', Tags.Items.INGOTS_IRON).define('L', Items.REDSTONE_LAMP).define('C', ModItems.TARGETING_CORE)
                .unlockedBy("has_plate", has(ModBlocks.LAUNCH_PLATE))
                .save(out);
        // service tower segments: 4 of the tier material + 4 iron bars -> 8 segments. The materials follow what the
        // tier farms: iron, diamond, netherite (vanilla), then allthemodium and unobtainium (with a fallback recipe
        // upgrading the previous segment when the pack has none)
        List<String> materials = List.of("c:ingots/iron", "c:gems/diamond", "c:ingots/netherite", "c:ingots/allthemodium",
                "c:ingots/unobtainium");
        List<TagKey<Item>> fallbacks = List.of(Tags.Items.INGOTS_IRON, Tags.Items.GEMS_DIAMOND, Tags.Items.INGOTS_NETHERITE,
                Tags.Items.STORAGE_BLOCKS_NETHERITE, Tags.Items.NETHER_STARS);
        for (int i = 0; i < materials.size(); i++) {
            var block = ModBlocks.SERVICE_TOWERS.get(i);
            TagKey<Item> tag = itemTag(materials.get(i));
            ShapedRecipeBuilder main = segment(block, Ingredient.of(tag));
            if (i < 3) {
                main.save(out);
                continue;
            }
            main.save(out.withConditions(notEmpty(tag)));
            ShapedRecipeBuilder fallback = ShapedRecipeBuilder.shaped(RecipeCategory.MISC, block, 8)
                    .pattern("MBM").pattern("BSB").pattern("MBM")
                    .define('M', fallbacks.get(i)).define('B', Items.IRON_BARS)
                    .define('S', ModBlocks.SERVICE_TOWERS.get(i - 1))
                    .unlockedBy("has_plate", has(ModBlocks.LAUNCH_PLATE));
            fallback.save(out.withConditions(new TagEmptyCondition(tag.location())),
                    StellarHarvest.id("service_tower_" + ModBlocks.TOWER_MATERIALS.get(i) + "_fallback"));
        }
    }

    private static ShapedRecipeBuilder segment(net.neoforged.neoforge.registries.DeferredBlock<?> block, Ingredient material) {
        return ShapedRecipeBuilder.shaped(RecipeCategory.MISC, block.get(), 8)
                .pattern("MBM").pattern("B B").pattern("MBM")
                .define('M', material).define('B', Items.IRON_BARS)
                .unlockedBy("has_plate", has(ModBlocks.LAUNCH_PLATE));
    }

    private void captureDish(RecipeOutput out) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.MACHINE_CASING, 4)
                .pattern("ICI").pattern("C C").pattern("ICI")
                .define('I', Tags.Items.INGOTS_IRON).define('C', Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_iron", has(Tags.Items.INGOTS_IRON))
                .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.ENERGY_PORT)
                .pattern("RCR")
                .define('R', Tags.Items.DUSTS_REDSTONE).define('C', ModBlocks.MACHINE_CASING)
                .unlockedBy("has_casing", has(ModBlocks.MACHINE_CASING))
                .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.ITEM_PORT)
                .pattern("HCH")
                .define('H', Items.HOPPER).define('C', ModBlocks.MACHINE_CASING)
                .unlockedBy("has_casing", has(ModBlocks.MACHINE_CASING))
                .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.DISH_PANEL, 4)
                .pattern("QQQ").pattern("I I")
                .define('Q', Tags.Items.GEMS_QUARTZ).define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_receiver", has(ModBlocks.ORBITAL_RECEIVER))
                .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.DISH_MAST, 2)
                .pattern("I").pattern("B").pattern("I")
                .define('I', Tags.Items.INGOTS_IRON).define('B', Items.IRON_BARS)
                .unlockedBy("has_receiver", has(ModBlocks.ORBITAL_RECEIVER))
                .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.DISH_FOCUS)
                .pattern("GEG").pattern("ECE").pattern("GEG")
                .define('G', Tags.Items.DUSTS_GLOWSTONE).define('E', Tags.Items.ENDER_PEARLS).define('C', ModItems.TARGETING_CORE)
                .unlockedBy("has_receiver", has(ModBlocks.ORBITAL_RECEIVER))
                .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.CAPTURE_DISH_CONTROLLER)
                .pattern("CPC").pattern("PRP").pattern("CPC")
                .define('C', ModBlocks.MACHINE_CASING).define('P', ModBlocks.DISH_PANEL).define('R', ModBlocks.ORBITAL_RECEIVER)
                .unlockedBy("has_receiver", has(ModBlocks.ORBITAL_RECEIVER))
                .save(out);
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
