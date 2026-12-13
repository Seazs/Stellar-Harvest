package com.stellarharvest.orbit;

import com.stellarharvest.Tiers;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * Orbital state of one owner: beacons installed per asteroid (an asteroid is unlocked by its first beacon,
 * each beacon raises how many robots it can hold), robots per tier, explicit robot assignment
 * (per asteroid and per robot tier) and the active receiver. Unassigned robots are idle.
 */
public final class Fleet {
    /** asteroid -> installed beacons (insertion order = unlock order). */
    private final Map<ResourceLocation, Integer> beacons = new LinkedHashMap<>();
    private final long[] robots = new long[Tiers.MAX];
    /** asteroid -> robots assigned per robot tier (index tier-1). */
    private final Map<ResourceLocation, long[]> assigned = new HashMap<>();
    @Nullable
    private GlobalPos receiver;
    private final OrbitalBuffer buffer = new OrbitalBuffer();

    /** Delivered items and pending production, kept in orbit so they survive the receiver being broken. */
    public OrbitalBuffer buffer() {
        return buffer;
    }

    public Set<ResourceLocation> unlocked() {
        return Collections.unmodifiableSet(beacons.keySet());
    }

    public boolean isUnlocked(ResourceLocation asteroid) {
        return beacons(asteroid) > 0;
    }

    /** Installs one beacon on {@code asteroid}. */
    public void unlock(ResourceLocation asteroid) {
        addBeacons(asteroid, 1);
    }

    public void addBeacons(ResourceLocation asteroid, int count) {
        if (count > 0) beacons.merge(asteroid, count, (a, b) -> (int) Math.min(Integer.MAX_VALUE, (long) a + b));
    }

    public int beacons(ResourceLocation asteroid) {
        return beacons.getOrDefault(asteroid, 0);
    }

    /** Max robots (any tier) that can work on {@code asteroid}. */
    public long capacity(ResourceLocation asteroid) {
        return FleetMath.capacity(beacons(asteroid));
    }

    /** Robots of every tier assigned to {@code asteroid}. */
    public long assignedOn(ResourceLocation asteroid) {
        long[] a = assigned.get(asteroid);
        if (a == null) return 0;
        long sum = 0;
        for (long n : a) sum += n;
        return sum;
    }

    /**
     * Unassigns robots above each asteroid's capacity (lowest tiers first, so the strongest stay).
     * Needed after a config change or for worlds saved before capacities existed. Returns true if anything changed.
     */
    public boolean trimToCapacity() {
        boolean changed = false;
        for (Map.Entry<ResourceLocation, long[]> e : assigned.entrySet()) {
            long excess = assignedOn(e.getKey()) - capacity(e.getKey());
            long[] counts = e.getValue();
            for (int i = 0; i < counts.length && excess > 0; i++) {
                long removed = Math.min(counts[i], excess);
                counts[i] -= removed;
                excess -= removed;
                changed |= removed > 0;
            }
        }
        return changed;
    }

    public long robots(int tier) {
        return robots[tier - 1];
    }

    public void addRobot(int tier) {
        addRobots(tier, 1);
    }

    public void addRobots(int tier, long count) {
        robots[tier - 1] += count;
    }

    public long assigned(ResourceLocation asteroid, int tier) {
        long[] a = assigned.get(asteroid);
        return a == null ? 0 : a[tier - 1];
    }

    public long assignedTotal(int tier) {
        long sum = 0;
        for (long[] a : assigned.values()) sum += a[tier - 1];
        return sum;
    }

    public long free(int tier) {
        return Math.max(0, robots(tier) - assignedTotal(tier));
    }

    /**
     * Sets how many robots of {@code tier} work on {@code asteroid}, clamped to [0, current + free] and to the
     * asteroid's remaining capacity. The caller must check that the asteroid is minable by this tier.
     */
    public void setAssigned(ResourceLocation asteroid, int tier, long count) {
        long current = assigned(asteroid, tier);
        long room = Math.max(0, capacity(asteroid) - (assignedOn(asteroid) - current));
        long clamped = Math.max(0, Math.min(count, Math.min(current + free(tier), room)));
        assigned.computeIfAbsent(asteroid, k -> new long[Tiers.MAX])[tier - 1] = clamped;
    }

    @Nullable
    public GlobalPos receiver() {
        return receiver;
    }

    public void setReceiver(@Nullable GlobalPos receiver) {
        this.receiver = receiver;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        CompoundTag b = new CompoundTag();
        beacons.forEach((id, n) -> b.putInt(id.toString(), n));
        tag.put("Beacons", b);
        tag.putLongArray("Robots", robots);
        CompoundTag a = new CompoundTag();
        assigned.forEach((id, counts) -> a.putLongArray(id.toString(), counts));
        tag.put("Assigned", a);
        tag.put("Buffer", buffer.save());
        if (receiver != null) {
            tag.putString("ReceiverDim", receiver.dimension().location().toString());
            tag.putLong("ReceiverPos", receiver.pos().asLong());
        }
        return tag;
    }

    public static Fleet load(CompoundTag tag) {
        Fleet fleet = new Fleet();
        CompoundTag b = tag.getCompound("Beacons");
        for (String key : b.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null) fleet.addBeacons(id, b.getInt(key));
        }
        // worlds saved before beacon counts: each unlocked asteroid counts as one installed beacon
        for (Tag t : tag.getList("Unlocked", Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(t.getAsString());
            if (id != null && !fleet.isUnlocked(id)) fleet.addBeacons(id, 1);
        }
        long[] r = tag.getLongArray("Robots");
        System.arraycopy(r, 0, fleet.robots, 0, Math.min(r.length, fleet.robots.length));
        CompoundTag a = tag.getCompound("Assigned");
        for (String key : a.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id == null) continue;
            long[] counts = new long[Tiers.MAX];
            long[] saved = a.getLongArray(key);
            System.arraycopy(saved, 0, counts, 0, Math.min(saved.length, counts.length));
            fleet.assigned.put(id, counts);
        }
        fleet.buffer.load(tag.getCompound("Buffer"));
        if (tag.contains("ReceiverDim")) {
            ResourceLocation dim = ResourceLocation.tryParse(tag.getString("ReceiverDim"));
            if (dim != null) {
                fleet.receiver = GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dim),
                        BlockPos.of(tag.getLong("ReceiverPos")));
            }
        }
        return fleet;
    }
}
