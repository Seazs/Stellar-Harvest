package com.stellarharvest.asteroid;

import com.stellarharvest.config.CommonConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Resolves asteroid item specs ("mod:item" or "#tag") to actual items. Cache is cleared when tags reload. */
public final class AsteroidResolver {
    private static final Map<String, Optional<Item>> CACHE = new ConcurrentHashMap<>();

    private AsteroidResolver() {}

    public static void clearCache() {
        CACHE.clear();
    }

    public static Optional<Item> resolve(String spec) {
        return CACHE.computeIfAbsent(spec, AsteroidResolver::compute);
    }

    /** True when the asteroid's output exists in this game instance (its mod is installed / tag not empty). */
    public static boolean isAvailable(Asteroid asteroid) {
        return resolve(asteroid.output()).isPresent();
    }

    public static ItemStack outputStack(Asteroid asteroid) {
        return resolve(asteroid.output()).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    private static Optional<Item> compute(String spec) {
        if (spec.startsWith("#")) {
            ResourceLocation tagId = ResourceLocation.tryParse(spec.substring(1));
            if (tagId == null) return Optional.empty();
            List<Item> items = new ArrayList<>();
            for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, tagId))) {
                items.add(holder.value());
            }
            if (items.isEmpty()) return Optional.empty();
            List<? extends String> preferred = CommonConfig.preferredNamespaces();
            Item best = items.getFirst();
            int bestRank = rank(best, preferred);
            for (Item item : items) {
                int r = rank(item, preferred);
                if (r < bestRank) {
                    best = item;
                    bestRank = r;
                }
            }
            return Optional.of(best);
        }
        ResourceLocation id = ResourceLocation.tryParse(spec);
        if (id == null) return Optional.empty();
        return BuiltInRegistries.ITEM.getOptional(id).filter(item -> item != Items.AIR);
    }

    private static int rank(Item item, List<? extends String> preferred) {
        int index = preferred.indexOf(BuiltInRegistries.ITEM.getKey(item).getNamespace());
        return index < 0 ? Integer.MAX_VALUE : index;
    }
}
