package com.stellarharvest.block.entity;

import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.asteroid.AsteroidResolver;
import com.stellarharvest.config.ServerConfig;
import com.stellarharvest.item.MiningDroneItem;
import com.stellarharvest.item.TargetingBeaconItem;
import com.stellarharvest.menu.OrbitalLauncherMenu;
import com.stellarharvest.orbit.Fleet;
import com.stellarharvest.orbit.FleetMath;
import com.stellarharvest.orbit.OrbitalData;
import com.stellarharvest.registry.ModBlockEntities;
import com.stellarharvest.registry.ModRegistries;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Charges FE, then sends the item in its slot to orbit. The launcher takes mining drones (added to the fleet);
 * its subclass {@link TargetingArrayBlockEntity} takes targeting beacons (installed on their asteroid).
 */
public class OrbitalLauncherBlockEntity extends OwnedBlockEntity implements MenuProvider {
    public static final int STATUS_IDLE = 0;
    public static final int STATUS_CHARGING = 1;
    public static final int STATUS_ALREADY_UNLOCKED = 2;
    public static final int STATUS_INVALID_TARGET = 3;
    public static final int STATUS_NO_OWNER = 4;

    private final ItemStackHandler inventory = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return accepts(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler automationInventory = new InsertOnlyItemHandler(inventory);
    private final MachineEnergyStorage energy = new MachineEnergyStorage(
            ServerConfig.get(ServerConfig.LAUNCHER_CAPACITY), ServerConfig.get(ServerConfig.LAUNCHER_MAX_INPUT), this::setChanged);

    private long progress;
    private long cost;
    private int status = STATUS_IDLE;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> energy.getEnergyStored();
                case 1 -> energy.getMaxEnergyStored();
                case 2 -> cost <= 0 ? 0 : (int) Math.min(1000, progress * 1000 / cost);
                case 3 -> status;
                case 4 -> isBeaconArray() ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return 5;
        }
    };

    public OrbitalLauncherBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.ORBITAL_LAUNCHER.get(), pos, state);
    }

    protected OrbitalLauncherBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Anything either machine can take (client-side menu slot filter; the server checks {@link #accepts}). */
    public static boolean isLaunchable(ItemStack stack) {
        return isDrone(stack) || isBeacon(stack);
    }

    public static boolean isDrone(ItemStack stack) {
        return stack.getItem() instanceof MiningDroneItem;
    }

    public static boolean isBeacon(ItemStack stack) {
        return stack.getItem() instanceof TargetingBeaconItem && TargetingBeaconItem.target(stack) != null;
    }

    /** Items this machine processes. */
    public boolean accepts(ItemStack stack) {
        return isDrone(stack);
    }

    protected boolean isBeaconArray() {
        return false;
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public IItemHandler automationInventory() {
        return automationInventory;
    }

    public MachineEnergyStorage energy() {
        return energy;
    }

    public void serverTick(ServerLevel level) {
        tickLaunch(level);
        setActiveState(status == STATUS_CHARGING);
    }

    private void tickLaunch(ServerLevel level) {
        ItemStack stack = inventory.getStackInSlot(0);
        if (stack.isEmpty() || !accepts(stack)) {
            reset(STATUS_IDLE);
            return;
        }
        if (owner() == null) {
            reset(STATUS_NO_OWNER);
            return;
        }
        OrbitalData orbit = OrbitalData.get(level.getServer());
        Fleet fleet = orbit.fleet(owner());

        int tier;
        ResourceLocation target = null;
        if (stack.getItem() instanceof MiningDroneItem drone) {
            tier = drone.tier();
        } else {
            target = TargetingBeaconItem.target(stack);
            Asteroid asteroid = target == null ? null
                    : level.registryAccess().registryOrThrow(ModRegistries.ASTEROID).get(target);
            if (asteroid == null || !AsteroidResolver.isAvailable(asteroid)) {
                reset(STATUS_INVALID_TARGET);
                return;
            }
            tier = asteroid.tier();
        }

        long newCost = FleetMath.launchCost(tier);
        if (newCost != cost) {
            cost = newCost;
            if (progress > cost) refund(progress - cost);
        }
        status = STATUS_CHARGING;
        if (progress < cost) {
            progress += energy.consume(cost - progress);
        }
        if (progress >= cost) {
            if (target != null) {
                fleet.unlock(target);
            } else {
                fleet.addRobot(tier);
            }
            orbit.setDirty();
            inventory.extractItem(0, 1, false);
            progress -= cost;
            level.playSound(null, worldPosition, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.BLOCKS, 1.0f, 0.8f);
        }
        setChanged();
    }

    /** Nothing to launch: the charge already spent goes back into the energy buffer. */
    private void reset(int newStatus) {
        if (progress != 0 || status != newStatus || cost != 0) {
            refund(progress);
            cost = 0;
            status = newStatus;
            setChanged();
        }
    }

    /**
     * Moves {@code amount} of launch charge back into the energy buffer. What does not fit stays banked
     * as charge and is used first by the next launch (or refunded later once the buffer has room).
     */
    private void refund(long amount) {
        progress -= energy.refund(Math.min(amount, progress));
    }

    /** FE needed by the item being charged (0 when idle). */
    public long launchCost() {
        return cost;
    }

    public int status() {
        return status;
    }

    /** Charge accumulated for the current or next launch, in FE. */
    public long launchCharge() {
        return progress;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.stellarharvest.orbital_launcher");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new OrbitalLauncherMenu(containerId, playerInventory, this, data);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.put("Energy", energy.serializeNBT(registries));
        tag.putLong("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        if (tag.contains("Energy")) energy.deserializeNBT(registries, tag.get("Energy"));
        progress = tag.getLong("Progress");
    }
}
