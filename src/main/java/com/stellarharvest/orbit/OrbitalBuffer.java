package com.stellarharvest.orbit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Items mined and delivered but not yet taken out of the receiver, plus production waiting for energy.
 * Stored with the fleet (not in the receiver block) so breaking the receiver loses nothing.
 */
public final class OrbitalBuffer {
    private final Map<Item, Long> counts = new HashMap<>();
    /** Insertion order, gives stable slot indices to the receiver's item handler. */
    private final List<Item> order = new ArrayList<>();
    /** Fractional production per asteroid waiting for receiver energy. */
    private final Map<ResourceLocation, Double> pending = new HashMap<>();

    public List<Item> items() {
        return Collections.unmodifiableList(order);
    }

    public long count(Item item) {
        return counts.getOrDefault(item, 0L);
    }

    public long total() {
        long sum = 0;
        for (long c : counts.values()) sum += c;
        return sum;
    }

    public void add(Item item, long amount) {
        if (amount <= 0) return;
        if (!counts.containsKey(item)) order.add(item);
        counts.merge(item, amount, Long::sum);
    }

    /** Removes up to {@code amount}; returns how many were removed. Empty entries stay until {@link #compact()}. */
    public long remove(Item item, long amount) {
        long current = count(item);
        long taken = Math.max(0, Math.min(current, amount));
        if (taken > 0) counts.put(item, current - taken);
        return taken;
    }

    /** Drops empty entries. Call between cycles only, so slot indices stay stable for extractors. */
    public void compact() {
        order.removeIf(item -> count(item) <= 0);
        counts.values().removeIf(c -> c <= 0);
    }

    public Map<ResourceLocation, Double> pending() {
        return pending;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        CompoundTag items = new CompoundTag();
        for (Item item : order) {
            long c = count(item);
            if (c > 0) items.putLong(BuiltInRegistries.ITEM.getKey(item).toString(), c);
        }
        tag.put("Items", items);
        CompoundTag pend = new CompoundTag();
        pending.forEach((id, v) -> pend.putDouble(id.toString(), v));
        tag.put("Pending", pend);
        return tag;
    }

    public void load(CompoundTag tag) {
        loadItems(tag.getCompound("Items"));
        CompoundTag pend = tag.getCompound("Pending");
        for (String key : pend.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null) pending.merge(id, pend.getDouble(key), Double::sum);
        }
    }

    /** Adds items from a {@code {"mod:item": count}} compound (also used to migrate old receiver buffers). */
    public void loadItems(CompoundTag items) {
        for (String key : items.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id == null) continue;
            BuiltInRegistries.ITEM.getOptional(id).filter(i -> i != Items.AIR)
                    .ifPresent(item -> add(item, items.getLong(key)));
        }
    }
}
