package com.stellarharvest.menu;

import com.stellarharvest.block.entity.OrbitalLauncherBlockEntity;
import com.stellarharvest.registry.ModMenus;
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

public class OrbitalLauncherMenu extends AbstractContainerMenu {
    public static final int INPUT_X = 80;
    public static final int INPUT_Y = 35;

    private final ContainerLevelAccess access;
    private final ContainerData data;

    /** Client constructor. */
    public OrbitalLauncherMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extra) {
        this(containerId, playerInventory, new ItemStackHandler(1) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return OrbitalLauncherBlockEntity.isLaunchable(stack);
            }
        }, new SimpleContainerData(5), ContainerLevelAccess.NULL);
    }

    /** Server constructor. */
    public OrbitalLauncherMenu(int containerId, Inventory playerInventory, OrbitalLauncherBlockEntity launcher, ContainerData data) {
        this(containerId, playerInventory, launcher.inventory(), data,
                ContainerLevelAccess.create(launcher.getLevel(), launcher.getBlockPos()));
    }

    private OrbitalLauncherMenu(int containerId, Inventory playerInventory, IItemHandler input, ContainerData data,
            ContainerLevelAccess access) {
        super(ModMenus.ORBITAL_LAUNCHER.get(), containerId);
        this.access = access;
        this.data = data;
        addSlot(new SlotItemHandler(input, 0, INPUT_X, INPUT_Y));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
        addDataSlots(data);
    }

    public int energy() {
        return data.get(0);
    }

    public int capacity() {
        return data.get(1);
    }

    /** Launch progress, 0..1000. */
    public int progress() {
        return data.get(2);
    }

    public int status() {
        return data.get(3);
    }

    /** True for the targeting array (beacons), false for the orbital launcher (drones). */
    public boolean isBeaconArray() {
        return data.get(4) == 1;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == 0) {
            if (!moveItemStackTo(stack, 1, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) -> level.getBlockEntity(pos) instanceof OrbitalLauncherBlockEntity
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0, true);
    }
}
