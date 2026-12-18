package com.stellarharvest.orbit;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** World-wide storage of every owner's fleet (saved with the overworld). */
public final class OrbitalData extends SavedData {
    private static final String NAME = "stellarharvest_orbit";
    private static final SavedData.Factory<OrbitalData> FACTORY = new SavedData.Factory<>(OrbitalData::new, OrbitalData::load);

    private final Map<UUID, Fleet> fleets = new HashMap<>();

    public static OrbitalData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    /** Returns the owner's fleet, creating it if needed. Call {@link #setDirty()} after modifying it. */
    public Fleet fleet(UUID owner) {
        return fleets.computeIfAbsent(owner, id -> {
            setDirty();
            return new Fleet();
        });
    }

    /** The owner's fleet, or null if they never had one (does not create it). */
    @javax.annotation.Nullable
    public Fleet existing(UUID owner) {
        return fleets.get(owner);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag all = new CompoundTag();
        fleets.forEach((owner, fleet) -> all.put(owner.toString(), fleet.save()));
        tag.put("Fleets", all);
        return tag;
    }

    private static OrbitalData load(CompoundTag tag, HolderLookup.Provider registries) {
        OrbitalData data = new OrbitalData();
        CompoundTag all = tag.getCompound("Fleets");
        for (String key : all.getAllKeys()) {
            try {
                data.fleets.put(UUID.fromString(key), Fleet.load(all.getCompound(key)));
            } catch (IllegalArgumentException ignored) {
                // malformed owner id, skip
            }
        }
        return data;
    }
}
