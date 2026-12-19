package com.stellarharvest.block.entity;

import com.stellarharvest.advancement.FleetAdvancements;
import com.stellarharvest.config.ServerConfig;
import com.stellarharvest.item.MiningDroneItem;
import com.stellarharvest.item.TargetingBeaconItem;
import com.stellarharvest.menu.OrbitalLauncherMenu;
import com.stellarharvest.orbit.Fleet;
import com.stellarharvest.orbit.FleetMath;
import com.stellarharvest.orbit.OrbitalData;
import com.stellarharvest.registry.ModBlockEntities;
import java.util.ArrayDeque;
import java.util.Deque;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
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

/** Charges FE, then sends the mining drone in its slot to orbit (added to the owner's fleet). */
public class OrbitalLauncherBlockEntity extends OwnedBlockEntity implements MenuProvider {
    public static final int STATUS_IDLE = 0;
    public static final int STATUS_CHARGING = 1;
    public static final int STATUS_ALREADY_UNLOCKED = 2;
    public static final int STATUS_INVALID_TARGET = 3;
    public static final int STATUS_NO_OWNER = 4;
    /** The drone's tier is above what this launcher (or launch pad tower) allows. */
    public static final int STATUS_TIER_TOO_HIGH = 5;
    /** Launch pad controller whose structure is incomplete. */
    public static final int STATUS_NOT_FORMED = 6;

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
            ServerConfig.get(ServerConfig.LAUNCHER_CAPACITY), ServerConfig.get(ServerConfig.LAUNCHER_CAPACITY), this::setChanged);

    private long progress;
    private long cost;
    private int status = STATUS_IDLE;
    /** Game time of the last launch effect: effects are throttled, however many drones go up per tick. */
    // far in the past, but not Long.MIN_VALUE: "now - lastEffect" must not overflow
    private long lastEffect = -1_000_000L;
    /** Block event telling clients to play a launch animation; its parameter (0-255) seeds the takeoff angle. */
    public static final int EVENT_LAUNCH = 1;
    /** Length of one launch animation; several can play at once. */
    public static final int LAUNCH_ANIMATION_TICKS = 110, MAX_LAUNCH_ANIMATIONS = 8;

    /** A launch animation playing on the client: start time and angle seed. */
    public record Launch(long start, int seed) {}

    /** Client only: launch animations still playing (oldest first), and the last tick they spawned particles. */
    private final Deque<Launch> launches = new ArrayDeque<>();
    public long lastParticleTick = -1_000_000L;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> energy.getEnergyStored();
                case 1 -> energy.getMaxEnergyStored();
                case 2 -> cost <= 0 ? 0 : (int) Math.min(1000, progress * 1000 / cost);
                case 3 -> status;
                case 4 -> maxTier();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };
    /** energy, capacity, progress, status, max drone tier. */
    public static final int DATA_COUNT = 5;

    public OrbitalLauncherBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.ORBITAL_LAUNCHER.get(), pos, state);
    }

    protected OrbitalLauncherBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Highest drone tier this launcher can send up (the single block is capped by config; a launch pad by its tower). */
    public int maxTier() {
        return ServerConfig.get(ServerConfig.SINGLE_LAUNCHER_MAX_TIER);
    }

    /** False when the machine cannot work at all (incomplete launch pad). */
    protected boolean canOperate() {
        return true;
    }

    /** Called after {@code count} drones left in one tick. */
    /** Launch sound and particles, at most once per {@link #effectCooldown()} ticks. */
    protected void onLaunched(ServerLevel level, int count) {
        playLaunchSound(level, worldPosition, 0.5f, 0.7f);
    }

    /** A low whoosh, varied: one of the three riptide sounds, with some volume and pitch spread. */
    protected static void playLaunchSound(ServerLevel level, BlockPos at, float volume, float pitch) {
        SoundEvent sound = switch (level.random.nextInt(3)) {
            case 0 -> SoundEvents.TRIDENT_RIPTIDE_1.value();
            case 1 -> SoundEvents.TRIDENT_RIPTIDE_2.value();
            default -> SoundEvents.TRIDENT_RIPTIDE_3.value();
        };
        level.playSound(null, at, sound, SoundSource.BLOCKS, volume * (0.8f + 0.4f * level.random.nextFloat()),
                pitch * (0.85f + 0.3f * level.random.nextFloat()));
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == EVENT_LAUNCH) {
            if (level != null && level.isClientSide) {
                long now = level.getGameTime();
                while (!launches.isEmpty() && (now - launches.peekFirst().start() > LAUNCH_ANIMATION_TICKS
                        || launches.size() >= MAX_LAUNCH_ANIMATIONS)) {
                    launches.pollFirst();
                }
                launches.addLast(new Launch(now, param & 0xFF));
            }
            return true;
        }
        return super.triggerEvent(id, param);
    }

    /** Client only: the launch animations that may still be playing. */
    public Iterable<Launch> launches() {
        return launches;
    }

    /** Block the launch capsule rises from (out of its top face). */
    public BlockPos launchOrigin() {
        return worldPosition;
    }

    /** Size of the launch capsule: small for the single block, full size on a launch pad. */
    public float launchScale() {
        return 0.55f;
    }

    /** True for the launch complex: a tall rocket that rises out of the well and waits before liftoff. */
    public boolean largeRocket() {
        return false;
    }

    /** Game time of the last launch effect (sound + animation event). */
    public long lastEffect() {
        return lastEffect;
    }

    /** Minimum ticks between two launch effects. */
    protected int effectCooldown() {
        return 30;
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
        if (!canOperate()) {
            reset(STATUS_NOT_FORMED);
            return;
        }
        int tier = ((MiningDroneItem) stack.getItem()).tier();
        if (tier > maxTier()) {
            reset(STATUS_TIER_TOO_HIGH);
            return;
        }
        OrbitalData orbit = OrbitalData.get(level.getServer());
        Fleet fleet = orbit.fleet(owner());

        long newCost = FleetMath.launchCost(tier);
        if (newCost != cost) {
            cost = newCost;
            if (progress > cost) refund(progress - cost);
        }
        status = STATUS_CHARGING;
        // no rate cap: launch as many drones of the stack as the stored energy pays for this tick
        int launched = 0;
        while (!inventory.getStackInSlot(0).isEmpty()) {
            if (progress < cost) progress += energy.consume(cost - progress);
            if (progress < cost) break;
            fleet.addRobot(tier);
            inventory.extractItem(0, 1, false);
            progress -= cost;
            launched++;
        }
        if (launched > 0) {
            orbit.setDirty();
            FleetAdvancements.check(level.getServer(), owner());
            if (level.getGameTime() - lastEffect >= effectCooldown()) {
                lastEffect = level.getGameTime();
                onLaunched(level, launched);
                level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_LAUNCH, level.random.nextInt(256));
            }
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
        return getBlockState().getBlock().getName();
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
