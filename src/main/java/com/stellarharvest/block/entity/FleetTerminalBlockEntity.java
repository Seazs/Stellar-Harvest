package com.stellarharvest.block.entity;

import com.stellarharvest.Tiers;
import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.orbit.Fleet;
import com.stellarharvest.orbit.FleetMath;
import com.stellarharvest.orbit.OrbitalData;
import com.stellarharvest.registry.ModBlockEntities;
import com.stellarharvest.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Gives access to its owner's fleet management screen, and keeps a small summary of the fleet for the console's
 * in-world screen: total items/s, drones in orbit, whether a receiver is active, and a short history of the rate.
 */
public class FleetTerminalBlockEntity extends OwnedBlockEntity {
    /** Ticks between two summaries. */
    public static final int SAMPLE_TICKS = 100;
    public static final int HISTORY = 16;

    private final float[] history = new float[HISTORY];
    private double rate;
    private long robots;
    private boolean hasReceiver;
    private int timer;

    public FleetTerminalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLEET_TERMINAL.get(), pos, state);
    }

    public void serverTick(ServerLevel level) {
        if (timer-- > 0) return;
        timer = SAMPLE_TICKS;
        sample(level);
    }

    /** Recomputes the summary and sends it to the clients watching the console. */
    public void sample(ServerLevel level) {
        double newRate = 0;
        long newRobots = 0;
        boolean receiver = false;
        if (owner() != null) {
            Fleet fleet = OrbitalData.get(level.getServer()).fleet(owner());
            Registry<Asteroid> registry = level.registryAccess().registryOrThrow(ModRegistries.ASTEROID);
            for (ResourceLocation id : fleet.unlocked()) {
                Asteroid asteroid = registry.get(id);
                if (asteroid != null) newRate += FleetMath.rate(FleetMath.power(fleet, id, asteroid), asteroid.tier());
            }
            for (int t = 1; t <= Tiers.MAX; t++) newRobots += fleet.robots(t);
            receiver = fleet.receiver() != null;
        }
        System.arraycopy(history, 1, history, 0, HISTORY - 1);
        history[HISTORY - 1] = (float) newRate;
        rate = newRate;
        robots = newRobots;
        hasReceiver = receiver;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public double rate() {
        return rate;
    }

    public long robots() {
        return robots;
    }

    public boolean hasReceiver() {
        return hasReceiver;
    }

    /** Oldest first. */
    public float[] history() {
        return history;
    }

    private void writeSummary(CompoundTag tag) {
        CompoundTag s = new CompoundTag();
        s.putDouble("Rate", rate);
        s.putLong("Robots", robots);
        s.putBoolean("Receiver", hasReceiver);
        int[] bits = new int[HISTORY];
        for (int i = 0; i < HISTORY; i++) bits[i] = Float.floatToIntBits(history[i]);
        s.putIntArray("History", bits);
        tag.put("Summary", s);
    }

    private void readSummary(CompoundTag tag) {
        if (!tag.contains("Summary")) return;
        CompoundTag s = tag.getCompound("Summary");
        rate = s.getDouble("Rate");
        robots = s.getLong("Robots");
        hasReceiver = s.getBoolean("Receiver");
        int[] bits = s.getIntArray("History");
        for (int i = 0; i < HISTORY && i < bits.length; i++) history[i] = Float.intBitsToFloat(bits[i]);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeSummary(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readSummary(tag);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        writeSummary(tag);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
