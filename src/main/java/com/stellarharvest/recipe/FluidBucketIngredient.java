package com.stellarharvest.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.stellarharvest.registry.ModIngredients;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;

/**
 * Matches the bucket of any fluid in a fluid tag, e.g. every mod's liquid experience bucket through
 * {@code c:experience}. Only buckets (the item a fluid names as its bucket) match, so a filled tank is never eaten.
 */
public record FluidBucketIngredient(TagKey<Fluid> tag) implements ICustomIngredient {
    public static final MapCodec<FluidBucketIngredient> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            TagKey.codec(Registries.FLUID).fieldOf("tag").forGetter(FluidBucketIngredient::tag)
    ).apply(i, FluidBucketIngredient::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidBucketIngredient> STREAM_CODEC =
            ResourceLocation.STREAM_CODEC.map(id -> new FluidBucketIngredient(TagKey.create(Registries.FLUID, id)),
                    ingredient -> ingredient.tag().location()).cast();

    private Set<Item> buckets() {
        Set<Item> buckets = new LinkedHashSet<>();
        for (Holder<Fluid> fluid : BuiltInRegistries.FLUID.getTagOrEmpty(tag)) {
            Item bucket = fluid.value().getBucket();
            if (bucket != Items.AIR && bucket != Items.BUCKET) buckets.add(bucket);
        }
        return buckets;
    }

    @Override
    public boolean test(ItemStack stack) {
        return !stack.isEmpty() && buckets().contains(stack.getItem());
    }

    @Override
    public Stream<ItemStack> getItems() {
        return buckets().stream().map(ItemStack::new);
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IngredientType<?> getType() {
        return ModIngredients.FLUID_BUCKET.get();
    }
}
