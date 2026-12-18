package com.stellarharvest.menu;

import com.stellarharvest.block.entity.OrbitalLauncherBlockEntity;
import com.stellarharvest.block.entity.TargetingArrayBlockEntity;
import com.stellarharvest.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Targeting Array: 3 beacon slots (one per scan channel) and the player inventory. */
public class TargetingArrayMenu extends AbstractContainerMenu {
    public static final int WIDTH = 210;
    public static final int HEIGHT = 214;
    public static final int CHANNEL_X = 9;
    public static final int CHANNEL_Y = 21;
    public static final int CHANNEL_SPACING = 27;
    public static final int INVENTORY_Y = 133;

    private final ContainerLevelAccess access;
    private final ContainerData data;
    private final BlockPos pos;

    /** Client constructor. */
    public TargetingArrayMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extra) {
        this(containerId, playerInventory, new ItemStackHandler(TargetingArrayBlockEntity.CHANNELS) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return OrbitalLauncherBlockEntity.isBeacon(stack);
            }
        }, new SimpleContainerData(TargetingArrayBlockEntity.DATA_COUNT), ContainerLevelAccess.NULL, extra.readBlockPos());
    }

    /** Server constructor. */
    public TargetingArrayMenu(int containerId, Inventory playerInventory, TargetingArrayBlockEntity array, ContainerData data) {
        this(containerId, playerInventory, array.inventory(), data,
                ContainerLevelAccess.create(array.getLevel(), array.getBlockPos()), array.getBlockPos());
    }

    private TargetingArrayMenu(int containerId, Inventory playerInventory, IItemHandler input, ContainerData data,
            ContainerLevelAccess access, BlockPos pos) {
        super(ModMenus.TARGETING_ARRAY.get(), containerId);
        this.access = access;
        this.data = data;
        this.pos = pos;
        for (int i = 0; i < TargetingArrayBlockEntity.CHANNELS; i++) {
            addSlot(new SlotItemHandler(input, i, CHANNEL_X, CHANNEL_Y + i * CHANNEL_SPACING));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }
        addDataSlots(data);
    }

    public BlockPos pos() {
        return pos;
    }

    public int energy() {
        return data.get(0);
    }

    public int capacity() {
        return data.get(1);
    }

    /** Scan progress of {@code channel}, 0..1000. */
    public int progress(int channel) {
        return data.get(2 + channel * 2);
    }

    public int status(int channel) {
        return data.get(3 + channel * 2);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        int channels = TargetingArrayBlockEntity.CHANNELS;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < channels) {
            if (!moveItemStackTo(stack, channels, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, channels, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, p) -> level.getBlockEntity(p) instanceof TargetingArrayBlockEntity
                && player.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) <= 64.0, true);
    }
}
