package com.stellarharvest.network;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.Tiers;
import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.asteroid.AsteroidResolver;
import com.stellarharvest.block.entity.FleetTerminalBlockEntity;
import com.stellarharvest.orbit.AsteroidClass;
import com.stellarharvest.orbit.Fleet;
import com.stellarharvest.orbit.FleetMath;
import com.stellarharvest.orbit.OrbitalData;
import com.stellarharvest.orbit.Owners;
import com.stellarharvest.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Server -> client: snapshot of a fleet for the terminal screen. */
public record FleetSyncPayload(BlockPos pos, boolean open, boolean canEdit, String ownerName, boolean hasReceiver,
        long[] robots, long[] free, List<Entry> entries) implements CustomPacketPayload {

    public static final Type<FleetSyncPayload> TYPE = new Type<>(StellarHarvest.id("fleet_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FleetSyncPayload> STREAM_CODEC =
            StreamCodec.ofMember(FleetSyncPayload::write, FleetSyncPayload::read);

    /**
     * One unlocked resource: robots assigned per robot tier (index tier-1), asteroids found per class
     * (index {@link AsteroidClass#id()}), robot capacity, total mining power, items/s, and the FE/s the receiver
     * spends on it.
     */
    public record Entry(ResourceLocation id, ItemStack icon, int tier, long[] assigned, int[] classes, long capacity,
            double power, double rate, double energy) {
        public int asteroidCount() {
            int sum = 0;
            for (int n : classes) sum += n;
            return sum;
        }

        public long assignedTotal() {
            long sum = 0;
            for (long n : assigned) sum += n;
            return sum;
        }
    }

    public static FleetSyncPayload build(ServerPlayer viewer, FleetTerminalBlockEntity terminal, boolean open) {
        long[] robots = new long[Tiers.MAX];
        long[] free = new long[Tiers.MAX];
        List<Entry> entries = new ArrayList<>();
        boolean canEdit = false;
        boolean hasReceiver = false;
        if (terminal.owner() != null) {
            Fleet fleet = OrbitalData.get(viewer.server).fleet(terminal.owner());
            canEdit = Owners.canManage(viewer, terminal.owner());
            hasReceiver = fleet.receiver() != null;
            for (int t = 1; t <= Tiers.MAX; t++) {
                robots[t - 1] = fleet.robots(t);
                free[t - 1] = fleet.free(t);
            }
            if (fleet.trimToCapacity()) OrbitalData.get(viewer.server).setDirty();
            Registry<Asteroid> registry = viewer.server.registryAccess().registryOrThrow(ModRegistries.ASTEROID);
            for (ResourceLocation id : fleet.unlocked()) {
                Asteroid asteroid = registry.get(id);
                if (asteroid == null) continue;
                ItemStack icon = AsteroidResolver.outputStack(asteroid);
                if (icon.isEmpty()) continue;
                long[] assigned = new long[Tiers.MAX];
                for (int t = 1; t <= Tiers.MAX; t++) assigned[t - 1] = fleet.assigned(id, t);
                double power = FleetMath.power(fleet, id, asteroid);
                double rate = FleetMath.rate(power, asteroid.tier());
                entries.add(new Entry(id, icon, asteroid.tier(), assigned, fleet.classCounts(id), fleet.capacity(id),
                        power, rate, rate * FleetMath.energyPerItem(asteroid.tier())));
            }
            entries.sort(Comparator.comparingInt(Entry::tier).thenComparing(e -> e.id().toString()));
        }
        return new FleetSyncPayload(terminal.getBlockPos(), open, canEdit, terminal.ownerName(), hasReceiver, robots, free, entries);
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeBoolean(open);
        buf.writeBoolean(canEdit);
        buf.writeUtf(ownerName);
        buf.writeBoolean(hasReceiver);
        buf.writeLongArray(robots);
        buf.writeLongArray(free);
        buf.writeVarInt(entries.size());
        for (Entry e : entries) {
            buf.writeResourceLocation(e.id);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, e.icon);
            buf.writeVarInt(e.tier);
            buf.writeLongArray(e.assigned);
            buf.writeVarIntArray(e.classes);
            buf.writeVarLong(e.capacity);
            buf.writeDouble(e.power);
            buf.writeDouble(e.rate);
            buf.writeDouble(e.energy);
        }
    }

    private static FleetSyncPayload read(RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        boolean open = buf.readBoolean();
        boolean canEdit = buf.readBoolean();
        String ownerName = buf.readUtf();
        boolean hasReceiver = buf.readBoolean();
        long[] robots = buf.readLongArray();
        long[] free = buf.readLongArray();
        int size = buf.readVarInt();
        List<Entry> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            entries.add(new Entry(buf.readResourceLocation(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
                    buf.readVarInt(), buf.readLongArray(), buf.readVarIntArray(), buf.readVarLong(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        return new FleetSyncPayload(pos, open, canEdit, ownerName, hasReceiver, robots, free, entries);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
