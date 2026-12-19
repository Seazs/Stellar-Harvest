package com.stellarharvest.block.entity;

import com.stellarharvest.block.FormedPartBlock;
import com.stellarharvest.block.OwnedMachineBlock;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import com.stellarharvest.config.ServerConfig;
import com.stellarharvest.multiblock.CaptureDish;
import com.stellarharvest.multiblock.PortLinks;
import com.stellarharvest.registry.ModBlockEntities;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Capture dish controller: a receiver that needs its dish structure (and sky over the focus), uses less FE per item,
 * and exchanges energy and items through the structure's ports. Capsules show as particles falling on the focus.
 */
public class CaptureDishControllerBlockEntity extends OrbitalReceiverBlockEntity implements PortHost {
    private static final int CHECK_TICKS = 20;

    private CaptureDish.Shape shape = new CaptureDish.Shape(false, false, List.of(), null);
    private int checkTimer;
    @Nullable
    private BlockPos clientFocus;

    public CaptureDishControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CAPTURE_DISH_CONTROLLER.get(), pos, state);
    }

    public CaptureDish.Shape shape() {
        return shape;
    }

    @Override
    public boolean canOperate() {
        return shape.working();
    }

    @Override
    protected int maxResourceTier() {
        return Integer.MAX_VALUE;
    }

    @Override
    protected double energyMultiplier() {
        return ServerConfig.get(ServerConfig.DISH_ENERGY_MULTIPLIER);
    }

    @Override
    protected List<BlockPos> exportOrigins() {
        return shape.ports();
    }

    @Override
    public void serverTick(ServerLevel level) {
        if (checkTimer-- <= 0) {
            checkTimer = CHECK_TICKS;
            recheck(level);
        }
        super.serverTick(level);
    }

    public void recheck(ServerLevel level) {
        CaptureDish.Shape now = CaptureDish.check(level, worldPosition, getBlockState().getValue(OwnedMachineBlock.FACING));
        if (!now.equals(shape)) {
            PortLinks.relink(level, worldPosition, shape.ports(), now.ports());
            if (shape.focus() != null && !shape.focus().equals(now.focus())) setFormed(level, shape.focus(), false);
            if (now.focus() != null) setFormed(level, now.focus(), true);
            shape = now;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Hides (formed) or shows again the dish blocks: the formed dish is drawn by the controller's renderer. */
    private static void setFormed(Level level, BlockPos focus, boolean formed) {
        for (BlockPos p : CaptureDish.dishParts(focus)) {
            BlockState state = level.getBlockState(p);
            if (state.getBlock() instanceof FormedPartBlock && state.getValue(FormedPartBlock.FORMED) != formed) {
                level.setBlock(p, state.setValue(FormedPartBlock.FORMED, formed), Block.UPDATE_ALL);
            }
        }
    }

    /** Client only: game time the dish formed in front of the player (its tilt animation starts then). */
    private long formedAt = FORMED_LONG_AGO;
    public static final long FORMED_LONG_AGO = -1_000_000L;

    /** Client only: when the dish formed; {@link #FORMED_LONG_AGO} if it was already formed when it loaded. */
    public long formedAt() {
        return formedAt;
    }

    /** Focus of the formed dish, as the client knows it; null when the dish is not formed. */
    @Nullable
    public BlockPos clientFocus() {
        return clientFocus;
    }

    public void unlinkPorts() {
        if (level != null) {
            PortLinks.relink(level, worldPosition, shape.ports(), List.of());
            if (shape.focus() != null) setFormed(level, shape.focus(), false);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (shape.focus() != null) tag.putLong("Focus", shape.focus().asLong());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        clientFocus = tag.contains("Focus") ? BlockPos.of(tag.getLong("Focus")) : null;
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        BlockPos before = clientFocus;
        handleUpdateTag(packet.getTag(), registries);
        // formed while watched: play the tilt animation (a dish loaded already formed shows up tilted)
        if (clientFocus != null && !clientFocus.equals(before) && level != null) formedAt = level.getGameTime();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void onReceived(ServerLevel level, long received) {
        BlockPos focus = shape.focus();
        if (focus == null) return;
        // aim at the middle of the turning dish's focus path (about 1.7 blocks above the focus block)
        double fx = focus.getX() + 0.5, fy = focus.getY() + 1.7, fz = focus.getZ() + 0.5;
        int capsules = (int) Math.min(4, 1 + received / 64);
        for (int i = 0; i < capsules; i++) {
            double sx = fx + (level.random.nextDouble() - 0.5) * 10, sy = fy + 10 + level.random.nextDouble() * 4,
                    sz = fz + (level.random.nextDouble() - 0.5) * 10;
            // count 0: (dx, dy, dz) is the velocity of a single particle
            for (int k = 0; k < 6; k++) {
                double t = k / 6.0;
                level.sendParticles(ParticleTypes.END_ROD, sx + (fx - sx) * t, sy + (fy - sy) * t, sz + (fz - sz) * t,
                        0, (fx - sx) * 0.02, (fy - sy) * 0.02, (fz - sz) * 0.02, 1.0);
            }
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, fx, fy + 0.4, fz, 3, 0.3, 0.2, 0.3, 0);
    }

    @Nullable
    @Override
    public IEnergyStorage portEnergy() {
        return shape.formed() ? energy() : null;
    }

    @Nullable
    @Override
    public IItemHandler portItems() {
        return shape.formed() ? output() : null;
    }
}
