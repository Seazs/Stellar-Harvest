package com.stellarharvest.block.entity;

import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.asteroid.AsteroidResolver;
import com.stellarharvest.config.ServerConfig;
import com.stellarharvest.orbit.Fleet;
import com.stellarharvest.orbit.FleetMath;
import com.stellarharvest.orbit.OrbitalBuffer;
import com.stellarharvest.orbit.OrbitalData;
import com.stellarharvest.registry.ModBlockEntities;
import com.stellarharvest.registry.ModRegistries;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Ground access point of the owner's orbital production. Works once per second:
 * production -> pending (waits for energy) -> orbital buffer -> adjacent inventories / extraction.
 * The buffer lives in the owner's {@link Fleet}, so breaking this block loses no items.
 */
public class OrbitalReceiverBlockEntity extends OwnedBlockEntity {
    private static final int CYCLE_TICKS = 20;

    private final MachineEnergyStorage energy = new MachineEnergyStorage(
            ServerConfig.get(ServerConfig.RECEIVER_CAPACITY), ServerConfig.get(ServerConfig.RECEIVER_MAX_INPUT), this::setChanged);
    private final IItemHandler output = new OutputHandler();

    private int timer;
    private boolean active;
    private Map<ResourceLocation, Double> lastRates = Map.of();
    /** Lowest resource tier of the fleet's production this receiver cannot take in (0: none). */
    private int blockedTier;
    /** Owner's fleet while this receiver is the active one, refreshed every cycle (cheap lookups for pipes/AE2). */
    @Nullable
    private Fleet cachedFleet;
    /** Buffer saved by older versions inside the block; moved into the fleet on first tick. */
    @Nullable
    private CompoundTag legacyBuffer;

    public OrbitalReceiverBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.ORBITAL_RECEIVER.get(), pos, state);
    }

    protected OrbitalReceiverBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** False while the machine cannot receive (incomplete capture dish, no sky). */
    public boolean canOperate() {
        return true;
    }

    /** Highest resource tier this receiver takes in; the fleet's higher-tier production is not received (lost). */
    protected int maxResourceTier() {
        return ServerConfig.get(ServerConfig.RECEIVER_MAX_TIER);
    }

    /** Lowest tier of the fleet's production this receiver turns away, 0 if it takes everything. */
    public int blockedTier() {
        return blockedTier;
    }

    /** Multiplier on the FE needed per item received. */
    protected double energyMultiplier() {
        return 1.0;
    }

    /** Blocks whose neighbours receive the exported items. */
    protected List<BlockPos> exportOrigins() {
        return List.of(worldPosition);
    }

    /** Called each cycle after {@code received} items came down. */
    protected void onReceived(ServerLevel level, long received) {}

    public MachineEnergyStorage energy() {
        return energy;
    }

    public IItemHandler output() {
        return output;
    }

    public boolean isActive() {
        return active;
    }

    public Map<ResourceLocation, Double> lastRates() {
        return lastRates;
    }

    /** Items waiting in the owner's orbital buffer (0 if this receiver is not the active one). */
    public long bufferedTotal() {
        OrbitalBuffer buffer = activeBuffer();
        return buffer == null ? 0 : buffer.total();
    }

    /** The owner's buffer if this receiver is the active one, server side only. */
    @Nullable
    private OrbitalBuffer activeBuffer() {
        Fleet fleet = activeFleet();
        return fleet == null ? null : fleet.buffer();
    }

    @Nullable
    private Fleet activeFleet() {
        if (!(level instanceof ServerLevel server) || owner() == null) return null;
        Fleet fleet = OrbitalData.get(server.getServer()).fleet(owner());
        return GlobalPos.of(server.dimension(), worldPosition).equals(fleet.receiver()) ? fleet : null;
    }

    private void markOrbitDirty() {
        if (level instanceof ServerLevel server) OrbitalData.get(server.getServer()).setDirty();
    }

    public void serverTick(ServerLevel level) {
        if (++timer < CYCLE_TICKS) return;
        timer = 0;

        if (legacyBuffer != null && owner() != null) {
            OrbitalData.get(level.getServer()).fleet(owner()).buffer().loadItems(legacyBuffer);
            legacyBuffer = null;
            markOrbitDirty();
        }

        Fleet fleet = canOperate() ? activeFleet() : null;
        cachedFleet = fleet;
        active = fleet != null;
        if (fleet != null) {
            fleet.trimToCapacity();
            fleet.buffer().compact();
            Registry<Asteroid> registry = level.registryAccess().registryOrThrow(ModRegistries.ASTEROID);
            lastRates = withinTier(FleetMath.rates(fleet, registry), registry);
            long received = produce(registry, fleet.buffer());
            if (received > 0) onReceived(level, received);
            exportToNeighbors(level, fleet.buffer());
            markOrbitDirty();
        } else {
            lastRates = Map.of();
            blockedTier = 0;
        }
        setActiveState(active && lastRates.values().stream().anyMatch(rate -> rate > 0));
        setChanged();
    }

    /** Keeps the rates of the tiers this receiver takes in, and notes the lowest tier it turns away. */
    private Map<ResourceLocation, Double> withinTier(Map<ResourceLocation, Double> rates, Registry<Asteroid> registry) {
        int max = maxResourceTier();
        Map<ResourceLocation, Double> kept = new HashMap<>();
        int blocked = 0;
        for (Map.Entry<ResourceLocation, Double> entry : rates.entrySet()) {
            Asteroid asteroid = registry.get(entry.getKey());
            int tier = asteroid == null ? 1 : asteroid.tier();
            if (tier <= max) {
                kept.put(entry.getKey(), entry.getValue());
            } else if (entry.getValue() > 0 && (blocked == 0 || tier < blocked)) {
                blocked = tier;
            }
        }
        blockedTier = blocked;
        return kept;
    }

    private long produce(Registry<Asteroid> registry, OrbitalBuffer buffer) {
        long received = 0;
        double seconds = CYCLE_TICKS / 20.0;
        long maxPending = ServerConfig.get(ServerConfig.RECEIVER_MAX_PENDING);
        long maxBuffer = ServerConfig.get(ServerConfig.RECEIVER_MAX_BUFFER);
        Map<ResourceLocation, Double> pending = buffer.pending();

        lastRates.forEach((id, rate) -> {
            if (rate > 0) pending.merge(id, Math.min(rate * seconds, maxPending), (a, b) -> Math.min(a + b, maxPending));
        });

        for (Map.Entry<ResourceLocation, Double> entry : pending.entrySet()) {
            long whole = (long) Math.floor(entry.getValue());
            if (whole <= 0) continue;
            Asteroid asteroid = registry.get(entry.getKey());
            Optional<Item> item = asteroid == null ? Optional.empty() : AsteroidResolver.resolve(asteroid.output());
            // items left waiting by a capture dish stay in orbit until one takes them in again
            if (item.isEmpty() || asteroid.tier() > maxResourceTier()) continue;

            long perItem = (long) Math.ceil(FleetMath.energyPerItem(asteroid.tier()) * energyMultiplier());
            long affordable = perItem <= 0 ? Long.MAX_VALUE : energy.getEnergyStored() / perItem;
            long room = maxBuffer - buffer.count(item.get());
            long amount = Math.min(whole, Math.min(affordable, room));
            if (amount <= 0) continue;

            energy.consume(amount * perItem);
            buffer.add(item.get(), amount);
            entry.setValue(entry.getValue() - amount);
            received += amount;
        }
        return received;
    }

    private void exportToNeighbors(ServerLevel level, OrbitalBuffer buffer) {
        int budget = ServerConfig.get(ServerConfig.RECEIVER_EXPORT_STACKS);
        if (budget <= 0 || buffer.items().isEmpty()) return;
        for (BlockPos origin : exportOrigins()) for (Direction dir : Direction.values()) {
            BlockPos to = origin.relative(dir);
            if (level.getBlockEntity(to) instanceof PortBlockEntity) continue;
            IItemHandler target = level.getCapability(Capabilities.ItemHandler.BLOCK, to, dir.getOpposite());
            if (target == null || target == output) continue;
            for (Item item : buffer.items()) {
                while (budget > 0) {
                    long count = buffer.count(item);
                    if (count <= 0) break;
                    int size = (int) Math.min(count, item.getDefaultMaxStackSize());
                    ItemStack remainder = ItemHandlerHelper.insertItemStacked(target, new ItemStack(item, size), false);
                    int moved = size - remainder.getCount();
                    if (moved <= 0) break;
                    buffer.remove(item, moved);
                    budget--;
                }
                if (budget <= 0) return;
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Energy", energy.serializeNBT(registries));
        if (legacyBuffer != null) tag.put("Buffer", legacyBuffer);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Energy")) energy.deserializeNBT(registries, tag.get("Energy"));
        CompoundTag old = tag.getCompound("Buffer");
        legacyBuffer = old.isEmpty() ? null : old;
    }

    /** Extraction-only view of the owner's orbital buffer, one slot per item type. Empty if inactive. */
    private final class OutputHandler implements IItemHandler {
        @Nullable
        private OrbitalBuffer activeBuffer() {
            return cachedFleet == null ? null : cachedFleet.buffer();
        }

        private List<Item> items() {
            OrbitalBuffer buffer = activeBuffer();
            return buffer == null ? List.of() : buffer.items();
        }

        @Override
        public int getSlots() {
            return items().size();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            OrbitalBuffer buffer = activeBuffer();
            if (buffer == null || slot < 0 || slot >= buffer.items().size()) return ItemStack.EMPTY;
            Item item = buffer.items().get(slot);
            long count = buffer.count(item);
            return count <= 0 ? ItemStack.EMPTY : new ItemStack(item, (int) Math.min(count, item.getDefaultMaxStackSize()));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            OrbitalBuffer buffer = activeBuffer();
            if (buffer == null || amount <= 0 || slot < 0 || slot >= buffer.items().size()) return ItemStack.EMPTY;
            Item item = buffer.items().get(slot);
            int taken = (int) Math.min(buffer.count(item), Math.min(amount, item.getDefaultMaxStackSize()));
            if (taken <= 0) return ItemStack.EMPTY;
            if (!simulate) {
                buffer.remove(item, taken);
                markOrbitDirty();
            }
            return new ItemStack(item, taken);
        }

        @Override
        public int getSlotLimit(int slot) {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }
}
