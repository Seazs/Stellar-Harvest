package com.stellarharvest.registry;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.recipe.FluidBucketIngredient;
import java.util.function.Supplier;
import net.neoforged.neoforge.common.crafting.IngredientType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModIngredients {
    public static final DeferredRegister<IngredientType<?>> INGREDIENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.INGREDIENT_TYPES, StellarHarvest.MOD_ID);

    public static final Supplier<IngredientType<FluidBucketIngredient>> FLUID_BUCKET = INGREDIENT_TYPES.register(
            "fluid_bucket", () -> new IngredientType<>(FluidBucketIngredient.CODEC, FluidBucketIngredient.STREAM_CODEC));

    private ModIngredients() {}
}
