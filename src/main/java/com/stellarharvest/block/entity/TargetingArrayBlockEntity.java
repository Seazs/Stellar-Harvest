package com.stellarharvest.block.entity;

import com.stellarharvest.advancement.FleetAdvancements;
import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.asteroid.AsteroidResolver;
import com.stellarharvest.block.PortBlock;
import com.stellarharvest.block.StructureBlock;
import com.stellarharvest.block.TargetingArrayBlock;
import com.stellarharvest.multiblock.PortLinks;
import com.stellarharvest.block.TargetingRelayBlock;
import java.util.List;
import java.util.ArrayList;
import net.minecraft.core.Direction;
import com.stellarharvest.block.OwnedMachineBlock;
import com.stellarharvest.config.ServerConfig;
import com.stellarharvest.item.TargetingBeaconItem;
import com.stellarharvest.menu.TargetingArrayMenu;
import com.stellarharvest.orbit.AsteroidClass;
import com.stellarharvest.orbit.Fleet;
import com.stellarharvest.orbit.FleetMath;
import com.stellarharvest.orbit.OrbitalData;
import com.stellarharvest.registry.ModBlockEntities;
import com.stellarharvest.registry.ModRegistries;
import com.stellarharvest.util.Format;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Scans targeting beacons: {@link #BASE_CHANNELS} in parallel. Built into the front of a 3x3x2 Machine Casing
 * station (see {@link #stationCells}), it also takes one channel per targeting relay standing on its slot around the
 * station on a two-mast pole (up to {@link #CHANNELS}): the relays then turn into dishes that slew together. Each
 * scan lasts a time that depends on the
 * asteroid's tier and draws its FE cost progressively; without energy it pauses. When it ends the beacon is
 * consumed and one asteroid of a random {@link AsteroidClass} joins the owner's fleet. Removing a beacon mid-scan
 * refunds the energy already spent.
 */
public class TargetingArrayBlockEntity extends OwnedBlockEntity implements MenuProvider, PortHost {
    /** Slots and channels, including the ones unlocked by relays. */
    public static final int CHANNELS = 6;
    public static final int BASE_CHANNELS = 1;
    /**
     * Where the relay poles stand, as (right, back) offsets from the array seen from its front, on the array's level:
     * a horseshoe around the station (right -1..1, back 0..2) that leaves the front open for the player. Each pole
     * is two Dish Masts with the relay on top.
     */
    public static final List<int[]> RELAY_SLOTS = List.of(
            new int[] {-3, 0}, new int[] {-3, 4}, new int[] {0, 5}, new int[] {3, 4}, new int[] {3, 0});
    /** Dish Masts under each relay. */
    public static final int RELAY_MAST = 2;
    private static final int RELAY_CHECK_TICKS = 40;
    public static final int STATUS_IDLE = 0;
    public static final int STATUS_SCANNING = 1;
    public static final int STATUS_NO_ENERGY = 2;
    public static final int STATUS_INVALID_TARGET = 3;
    public static final int STATUS_NO_OWNER = 4;
    public static final int STATUS_NO_RELAY = 5;
    /** energy, capacity, progress (0..1000) and status per channel, then the number of usable channels. */
    public static final int DATA_COUNT = 3 + CHANNELS * 2;
    public static final int DATA_ACTIVE_CHANNELS = 2 + CHANNELS * 2;

    private final ItemStackHandler inventory = new ItemStackHandler(CHANNELS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < activeChannels && OrbitalLauncherBlockEntity.isBeacon(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        /** Arrays saved before scan channels had a single slot: keep that beacon, but always have every channel. */
        @Override
        public void deserializeNBT(HolderLookup.Provider registries, CompoundTag nbt) {
            super.deserializeNBT(registries, nbt);
            if (stacks.size() != CHANNELS) {
                NonNullList<ItemStack> saved = stacks;
                stacks = NonNullList.withSize(CHANNELS, ItemStack.EMPTY);
                for (int i = 0; i < Math.min(CHANNELS, saved.size()); i++) stacks.set(i, saved.get(i));
            }
        }
    };
    private final IItemHandler automationInventory = new InsertOnlyItemHandler(inventory);
    private final MachineEnergyStorage energy = new MachineEnergyStorage(
            ServerConfig.get(ServerConfig.LAUNCHER_CAPACITY), ServerConfig.get(ServerConfig.LAUNCHER_CAPACITY), this::setChanged);
    private final Channel[] channels = new Channel[CHANNELS];
    /** Refunded energy that did not fit in the buffer; used first by the next scans. */
    private long bank;
    /** Usable channels: the base ones plus one per relay in range (refreshed every {@link #RELAY_CHECK_TICKS}). */
    private int activeChannels = BASE_CHANNELS;
    private int relayTimer;
    /** Whether the casing station around the array is complete (relays only count then). */
    private boolean station;
    /** Relays counted, shown as slewing dishes (their blocks are {@link TargetingRelayBlock#FORMED}). */
    private List<BlockPos> relays = List.of();
    /** Energy / Item Ports in the station's lower layer (server). */
    private List<BlockPos> ports = List.of();
    /** Client only: current dish aim (yaw, elevation in radians), eased toward the scan target. */
    public float aimYaw = Float.NaN, aimElevation;
    public float aimTime;

    /** One scan in progress, plus the last asteroid it found (shown on the scanner). */
    public static final class Channel {
        @Nullable
        private ResourceLocation target;
        private long charge;
        private int ticks;
        private int duration;
        private int status = STATUS_IDLE;
        @Nullable
        private ResourceLocation lastTarget;
        private int lastClass = -1;
        private int lastNumber;
        private int serial;

        @Nullable
        public ResourceLocation lastTarget() {
            return lastTarget;
        }

        @Nullable
        public AsteroidClass lastClass() {
            return lastClass < 0 ? null : AsteroidClass.byId(lastClass);
        }

        /** Number of the last asteroid found for its resource ("Iron #2"). */
        public int lastNumber() {
            return lastNumber;
        }

        /** Increases with every asteroid found, so the client can play the reveal once. */
        public int serial() {
            return serial;
        }

        public int status() {
            return status;
        }

        public int progress() {
            return duration <= 0 ? 0 : (int) Math.min(1000, (long) ticks * 1000 / duration);
        }

        public long charge() {
            return charge;
        }
    }

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index == 0) return energy.getEnergyStored();
            if (index == 1) return energy.getMaxEnergyStored();
            if (index == DATA_ACTIVE_CHANNELS) return activeChannels;
            int channel = (index - 2) / 2;
            if (channel < 0 || channel >= CHANNELS) return 0;
            return (index - 2) % 2 == 0 ? channels[channel].progress() : channels[channel].status;
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public TargetingArrayBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TARGETING_ARRAY.get(), pos, state);
        for (int i = 0; i < CHANNELS; i++) channels[i] = new Channel();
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

    public Channel channel(int index) {
        return channels[index];
    }

    /** Client: game time when this array last found an asteroid (from a serial change), for the hologram. */
    private float lastFoundTime = -1000;
    private int lastSerialSum = -1;

    /**
     * Client: 1 right after an asteroid is found, fading to 0 over 3 seconds. Uses the channels' serials, so it only
     * lights for finds that happen while the block is loaded.
     */
    public float foundGlow(float time) {
        int sum = 0;
        for (Channel ch : channels) sum += ch.serial;
        if (lastSerialSum >= 0 && sum != lastSerialSum) lastFoundTime = time;
        lastSerialSum = sum;
        float t = (time - lastFoundTime) / 60f;
        return t < 0 || t > 1 ? 0 : 1 - t;
    }

    /** Number of usable channels (base + relays). */
    public int activeChannels() {
        return activeChannels;
    }

    /** World positions of the relay blocks (on top of their masts) of an array facing {@code facing}. */
    public static List<BlockPos> relaySlots(BlockPos pos, Direction facing) {
        Direction right = facing.getCounterClockWise();
        Direction back = facing.getOpposite();
        List<BlockPos> slots = new ArrayList<>(RELAY_SLOTS.size());
        for (int[] o : RELAY_SLOTS) slots.add(pos.relative(right, o[0]).relative(back, o[1]).above(RELAY_MAST));
        return slots;
    }

    /**
     * Machine Casing cells of the station: 3x3, two high, behind and around the array (which fills the front middle).
     * The first {@link #LOWER_CELLS} are the lower layer, where Energy / Item Ports may replace casings.
     */
    public static List<BlockPos> stationCells(BlockPos pos, Direction facing) {
        Direction right = facing.getCounterClockWise();
        Direction back = facing.getOpposite();
        List<BlockPos> cells = new ArrayList<>(17);
        for (int y = 0; y <= 1; y++) {
            for (int r = -1; r <= 1; r++) {
                for (int b = 0; b <= 2; b++) {
                    if (y == 0 && r == 0 && b == 0) continue;
                    cells.add(pos.relative(right, r).relative(back, b).above(y));
                }
            }
        }
        return cells;
    }

    public static final int LOWER_CELLS = 8;

    /** Center of the station's roof (where the big hologram stands): the block above the station's top middle. */
    public static BlockPos roof(BlockPos pos, Direction facing) {
        return pos.relative(facing.getOpposite()).above(2);
    }

    private Direction facing() {
        return getBlockState().hasProperty(OwnedMachineBlock.FACING)
                ? getBlockState().getValue(OwnedMachineBlock.FACING) : Direction.NORTH;
    }

    /** True once the casing station around the array is complete. */
    public boolean isStation() {
        return station;
    }

    /** Relays currently counted (server), or drawn (client). */
    public List<BlockPos> relays() {
        return relays;
    }

    /**
     * Checks the station and counts the relays on their slots (on two Dish Masts, under the open sky), then updates
     * the usable channels and which relays are drawn as dishes.
     */
    public void refreshRelays(ServerLevel level) {
        Direction facing = facing();
        List<BlockPos> cells = stationCells(worldPosition, facing);
        List<BlockPos> foundPorts = new ArrayList<>();
        boolean built = true;
        for (int i = 0; i < cells.size() && built; i++) {
            BlockState cell = level.getBlockState(cells.get(i));
            if (i < LOWER_CELLS && cell.getBlock() instanceof PortBlock) {
                foundPorts.add(cells.get(i).immutable());
            } else {
                built = StructureBlock.is(cell, StructureBlock.Part.CASING);
            }
        }
        if (!built) foundPorts.clear();
        List<BlockPos> found = new ArrayList<>();
        if (built) {
            int max = ServerConfig.get(ServerConfig.MAX_RELAYS);
            for (BlockPos slot : relaySlots(worldPosition, facing)) {
                if (found.size() >= max) break;
                if (relayStands(level, slot)) found.add(slot.immutable());
            }
        }
        int channels = Math.min(CHANNELS, BASE_CHANNELS + found.size());
        if (channels != activeChannels || built != station || !found.equals(relays) || !foundPorts.equals(ports)) {
            for (BlockPos old : relays) if (!found.contains(old)) TargetingRelayBlock.setFormed(level, old, false);
            for (BlockPos now : found) TargetingRelayBlock.setFormed(level, now, true);
            PortLinks.relink(level, worldPosition, ports, foundPorts);
            ports = List.copyOf(foundPorts);
            activeChannels = channels;
            station = built;
            relays = List.copyOf(found);
            BlockState state = getBlockState();
            if (state.hasProperty(TargetingArrayBlock.STATION) && state.getValue(TargetingArrayBlock.STATION) != built) {
                level.setBlock(worldPosition, state.setValue(TargetingArrayBlock.STATION, built), Block.UPDATE_ALL);
            }
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private static boolean relayStands(ServerLevel level, BlockPos slot) {
        if (!(level.getBlockState(slot).getBlock() instanceof TargetingRelayBlock) || !level.canSeeSky(slot.above())) {
            return false;
        }
        for (int i = 1; i <= RELAY_MAST; i++) {
            if (!StructureBlock.is(level.getBlockState(slot.below(i)), StructureBlock.Part.DISH_MAST)) return false;
        }
        return true;
    }

    /** The array is gone: its relays show their own model again and its ports are unbound. */
    public void releaseStation(net.minecraft.world.level.Level level) {
        for (BlockPos relay : relays) TargetingRelayBlock.setFormed(level, relay, false);
        relays = List.of();
        PortLinks.relink(level, worldPosition, ports, List.of());
        ports = List.of();
    }

    /** Ports bound to the array (server). */
    public List<BlockPos> ports() {
        return ports;
    }

    @Nullable
    @Override
    public net.neoforged.neoforge.energy.IEnergyStorage portEnergy() {
        return station ? energy : null;
    }

    @Nullable
    @Override
    public IItemHandler portItems() {
        return station ? automationInventory : null;
    }

    public void serverTick(ServerLevel level) {
        if (relayTimer-- <= 0) {
            relayTimer = RELAY_CHECK_TICKS;
            refreshRelays(level);
        }
        boolean active = false;
        for (int i = 0; i < CHANNELS; i++) {
            active |= tickChannel(level, i);
        }
        setActiveState(active);
    }

    private boolean tickChannel(ServerLevel level, int index) {
        Channel ch = channels[index];
        ItemStack stack = inventory.getStackInSlot(index);
        ResourceLocation target = stack.isEmpty() ? null : TargetingBeaconItem.target(stack);
        if (target == null) {
            reset(ch, STATUS_IDLE);
            return false;
        }
        if (index >= activeChannels) {
            reset(ch, STATUS_NO_RELAY);
            return false;
        }
        if (owner() == null) {
            reset(ch, STATUS_NO_OWNER);
            return false;
        }
        Asteroid asteroid = level.registryAccess().registryOrThrow(ModRegistries.ASTEROID).get(target);
        if (asteroid == null || !AsteroidResolver.isAvailable(asteroid)) {
            reset(ch, STATUS_INVALID_TARGET);
            return false;
        }
        if (!target.equals(ch.target)) {
            reset(ch, STATUS_IDLE);
            ch.target = target;
        }
        long cost = FleetMath.launchCost(asteroid.tier());
        ch.duration = FleetMath.scanTicks(asteroid.tier());
        // the FE cost is spread over the scan: each tick needs its share, or the scan pauses
        long due = (long) Math.min(cost, (double) cost * (ch.ticks + 1) / ch.duration);
        if (ch.charge < due) ch.charge += draw(due - ch.charge);
        if (ch.charge >= due) {
            ch.ticks = Math.min(ch.duration, ch.ticks + 1);
            ch.status = STATUS_SCANNING;
        } else {
            ch.status = STATUS_NO_ENERGY;
        }
        if (ch.ticks >= ch.duration && ch.charge >= cost) {
            complete(level, index, ch, target, asteroid);
        }
        setChanged();
        return ch.status == STATUS_SCANNING;
    }

    private void complete(ServerLevel level, int index, Channel ch, ResourceLocation target, Asteroid asteroid) {
        OrbitalData orbit = OrbitalData.get(level.getServer());
        Fleet fleet = orbit.fleet(owner());
        AsteroidClass found = AsteroidClass.roll(level.random, !fleet.isUnlocked(target));
        int number = fleet.addAsteroid(target, found);
        orbit.setDirty();
        FleetAdvancements.check(level.getServer(), owner());
        inventory.extractItem(index, 1, false);
        ch.charge = 0;
        ch.ticks = 0;
        ch.lastTarget = target;
        ch.lastClass = found.id();
        ch.lastNumber = number;
        ch.serial++;
        announce(level, asteroid, found, number);
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    private void announce(ServerLevel level, Asteroid asteroid, AsteroidClass found, int number) {
        SoundEvent sound = switch (found) {
            case FRAGMENT, STANDARD -> SoundEvents.EXPERIENCE_ORB_PICKUP;
            case RICH -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case MOTHERLODE -> SoundEvents.PLAYER_LEVELUP;
            case LEGENDARY -> SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;
        };
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 1.0f, 1.0f);
        if (!found.isRare()) return;
        MinecraftServer server = level.getServer();
        Component resource = AsteroidResolver.outputStack(asteroid).getHoverName();
        ServerPlayer player = server.getPlayerList().getPlayer(owner());
        if (player != null) {
            player.sendSystemMessage(Component.translatable("message.stellarharvest.scan.found", found.displayName(),
                    resource, number, Format.compact(found.capacity()), Format.compact(found.richness())));
        }
        if (found == AsteroidClass.LEGENDARY && ServerConfig.get(ServerConfig.BROADCAST_LEGENDARY)) {
            Component message = Component.translatable("message.stellarharvest.scan.legendary", ownerName(),
                    found.displayName(), resource);
            for (ServerPlayer other : server.getPlayerList().getPlayers()) {
                if (other != player) other.sendSystemMessage(message);
            }
        }
    }

    /** Takes energy for a scan: refunded energy first, then the buffer. */
    private long draw(long amount) {
        long fromBank = Math.min(bank, amount);
        bank -= fromBank;
        return fromBank + energy.consume(amount - fromBank);
    }

    /** Stops a scan: the energy it already used goes back into the buffer (or the bank if it is full). */
    private void reset(Channel ch, int newStatus) {
        if (ch.charge != 0 || ch.ticks != 0 || ch.status != newStatus || ch.target != null) {
            long back = energy.refund(ch.charge);
            bank += ch.charge - back;
            ch.charge = 0;
            ch.ticks = 0;
            ch.target = null;
            ch.status = newStatus;
            setChanged();
        }
    }

    /** True while at least one channel is scanning. */
    public boolean isScanning() {
        for (Channel ch : channels) {
            if (ch.status == STATUS_SCANNING) return true;
        }
        return false;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.stellarharvest.targeting_array");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new TargetingArrayMenu(containerId, playerInventory, this, data);
    }

    // ---- persistence and client sync (the client only needs the last results, for the scanner display)

    private ListTag saveChannels(boolean full) {
        ListTag list = new ListTag();
        for (Channel ch : channels) {
            CompoundTag c = new CompoundTag();
            if (full) {
                if (ch.target != null) c.putString("Target", ch.target.toString());
                c.putLong("Charge", ch.charge);
                c.putInt("Ticks", ch.ticks);
            }
            if (ch.lastTarget != null) {
                c.putString("LastTarget", ch.lastTarget.toString());
                c.putInt("LastClass", ch.lastClass);
                c.putInt("LastNumber", ch.lastNumber);
            }
            c.putInt("Serial", ch.serial);
            list.add(c);
        }
        return list;
    }

    private void loadChannels(ListTag list, boolean full) {
        for (int i = 0; i < CHANNELS && i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            Channel ch = channels[i];
            if (full) {
                ch.target = c.contains("Target") ? ResourceLocation.tryParse(c.getString("Target")) : null;
                ch.charge = c.getLong("Charge");
                ch.ticks = c.getInt("Ticks");
            }
            ch.lastTarget = c.contains("LastTarget") ? ResourceLocation.tryParse(c.getString("LastTarget")) : null;
            ch.lastClass = ch.lastTarget == null ? -1 : c.getInt("LastClass");
            ch.lastNumber = c.getInt("LastNumber");
            ch.serial = c.getInt("Serial");
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.put("Energy", energy.serializeNBT(registries));
        tag.putLong("Bank", bank);
        tag.putInt("ActiveChannels", activeChannels);
        tag.put("Channels", saveChannels(true));
        saveStation(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        if (tag.contains("Energy")) energy.deserializeNBT(registries, tag.get("Energy"));
        bank = tag.getLong("Bank");
        if (tag.contains("ActiveChannels")) activeChannels = Math.clamp(tag.getInt("ActiveChannels"), BASE_CHANNELS, CHANNELS);
        // worlds from before scanning stored a single launch charge: give it back as banked energy
        bank += tag.getLong("Progress");
        if (tag.contains("Channels")) loadChannels(tag.getList("Channels", Tag.TAG_COMPOUND), true);
        if (tag.contains("Results")) loadChannels(tag.getList("Results", Tag.TAG_COMPOUND), false);
        if (tag.contains("Relays")) activeChannels = Math.clamp(tag.getInt("Relays"), BASE_CHANNELS, CHANNELS);
        station = tag.getBoolean("Station");
        List<BlockPos> loaded = new ArrayList<>();
        for (long p : tag.getLongArray("RelayPos")) loaded.add(BlockPos.of(p));
        relays = List.copyOf(loaded);
        List<BlockPos> loadedPorts = new ArrayList<>();
        for (long p : tag.getLongArray("PortPos")) loadedPorts.add(BlockPos.of(p));
        ports = List.copyOf(loadedPorts);
    }

    private void saveStation(CompoundTag tag) {
        tag.putBoolean("Station", station);
        tag.putLongArray("RelayPos", relays.stream().mapToLong(BlockPos::asLong).toArray());
        tag.putLongArray("PortPos", ports.stream().mapToLong(BlockPos::asLong).toArray());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("Results", saveChannels(false));
        tag.putInt("Relays", activeChannels);
        saveStation(tag);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
