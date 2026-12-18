package com.stellarharvest.orbit;

import com.stellarharvest.Tiers;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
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
 * Orbital state of one owner: the asteroids found per resource (each scanned beacon finds one asteroid of a
 * random {@link AsteroidClass}; the first one unlocks the resource), robots per tier, explicit robot assignment
 * (per resource and per robot tier) and the active receiver. Unassigned robots are idle.
 */
public final class Fleet {
    /** resource -> asteroids found, in discovery order (map insertion order = unlock order). */
    private final Map<ResourceLocation, List<AsteroidClass>> asteroids = new LinkedHashMap<>();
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
        return Collections.unmodifiableSet(asteroids.keySet());
    }

    public boolean isUnlocked(ResourceLocation resource) {
        return asteroidCount(resource) > 0;
    }

    /** Adds one Standard asteroid of {@code resource} (tests, old worlds). */
    public void unlock(ResourceLocation resource) {
        addAsteroid(resource, AsteroidClass.STANDARD);
    }

    /** Adds {@code count} Standard asteroids of {@code resource}. */
    public void addStandardAsteroids(ResourceLocation resource, int count) {
        for (int i = 0; i < count; i++) addAsteroid(resource, AsteroidClass.STANDARD);
    }

    /** Adds a found asteroid; returns its number for this resource (1 = first). */
    public int addAsteroid(ResourceLocation resource, AsteroidClass asteroidClass) {
        List<AsteroidClass> list = asteroids.computeIfAbsent(resource, k -> new ArrayList<>());
        list.add(asteroidClass);
        return list.size();
    }

    /** Asteroids found for {@code resource}, in discovery order. */
    public List<AsteroidClass> asteroids(ResourceLocation resource) {
        List<AsteroidClass> list = asteroids.get(resource);
        return list == null ? List.of() : Collections.unmodifiableList(list);
    }

    public int asteroidCount(ResourceLocation resource) {
        List<AsteroidClass> list = asteroids.get(resource);
        return list == null ? 0 : list.size();
    }

    /** Asteroids of {@code resource} per class (index = {@link AsteroidClass#id()}). */
    public int[] classCounts(ResourceLocation resource) {
        int[] counts = new int[AsteroidClass.values().length];
        for (AsteroidClass c : asteroids(resource)) counts[c.id()]++;
        return counts;
    }

    /** Max robots (any tier) that can work on {@code resource}: the sum of its asteroids' capacities. */
    public long capacity(ResourceLocation resource) {
        long sum = 0;
        for (AsteroidClass c : asteroids(resource)) sum += c.capacity();
        return sum;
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
        CompoundTag found = new CompoundTag();
        asteroids.forEach((id, list) -> {
            byte[] classes = new byte[list.size()];
            for (int i = 0; i < classes.length; i++) classes[i] = (byte) list.get(i).id();
            found.putByteArray(id.toString(), classes);
        });
        tag.put("Asteroids", found);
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
        CompoundTag found = tag.getCompound("Asteroids");
        for (String key : found.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id == null) continue;
            for (byte c : found.getByteArray(key)) fleet.addAsteroid(id, AsteroidClass.byId(c));
        }
        // worlds saved before asteroid scanning: every installed beacon becomes a Standard asteroid
        CompoundTag b = tag.getCompound("Beacons");
        for (String key : b.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null && !fleet.isUnlocked(id)) fleet.addStandardAsteroids(id, b.getInt(key));
        }
        // worlds saved before beacon counts: each unlocked asteroid counts as one installed beacon
        for (Tag t : tag.getList("Unlocked", Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(t.getAsString());
            if (id != null && !fleet.isUnlocked(id)) fleet.unlock(id);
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
