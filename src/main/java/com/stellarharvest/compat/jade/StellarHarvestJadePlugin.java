package com.stellarharvest.compat.jade;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.block.FleetTerminalBlock;
import com.stellarharvest.block.OrbitalLauncherBlock;
import com.stellarharvest.block.OrbitalReceiverBlock;
import com.stellarharvest.block.TargetingArrayBlock;
import com.stellarharvest.block.entity.OrbitalLauncherBlockEntity;
import com.stellarharvest.block.entity.OrbitalReceiverBlockEntity;
import com.stellarharvest.block.entity.OwnedBlockEntity;
import com.stellarharvest.block.entity.TargetingArrayBlockEntity;
import com.stellarharvest.util.Format;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade tooltips: owner, launch progress, receiver state. Only loaded by Jade, so Jade stays optional. */
@WailaPlugin
public class StellarHarvestJadePlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(Owner.INSTANCE, OwnedBlockEntity.class);
        registration.registerBlockDataProvider(Launcher.INSTANCE, OrbitalLauncherBlockEntity.class);
        registration.registerBlockDataProvider(Receiver.INSTANCE, OrbitalReceiverBlockEntity.class);
        registration.registerBlockDataProvider(Array.INSTANCE, TargetingArrayBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Owner.INSTANCE, OrbitalLauncherBlock.class);
        registration.registerBlockComponent(Owner.INSTANCE, OrbitalReceiverBlock.class);
        registration.registerBlockComponent(Owner.INSTANCE, FleetTerminalBlock.class);
        registration.registerBlockComponent(Owner.INSTANCE, TargetingArrayBlock.class);
        registration.registerBlockComponent(Array.INSTANCE, TargetingArrayBlock.class);
        registration.registerBlockComponent(Launcher.INSTANCE, OrbitalLauncherBlock.class);
        registration.registerBlockComponent(Receiver.INSTANCE, OrbitalReceiverBlock.class);
    }

    enum Owner implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        private static final ResourceLocation UID = StellarHarvest.id("owner");

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof OwnedBlockEntity owned && owned.owner() != null) {
                data.putString("Owner", owned.ownerName());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (data.contains("Owner")) {
                tooltip.add(Component.translatable("jade.stellarharvest.owner", data.getString("Owner"))
                        .withStyle(ChatFormatting.GRAY));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }

    enum Launcher implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        private static final ResourceLocation UID = StellarHarvest.id("launcher");

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof OrbitalLauncherBlockEntity launcher
                    && launcher.status() == OrbitalLauncherBlockEntity.STATUS_CHARGING && launcher.launchCost() > 0) {
                data.putLong("Charge", launcher.launchCharge());
                data.putLong("Cost", launcher.launchCost());
                ItemStack stack = launcher.inventory().getStackInSlot(0);
                data.put("Item", stack.copyWithCount(1).saveOptional(accessor.getLevel().registryAccess()));
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (!data.contains("Cost")) return;
            long charge = data.getLong("Charge");
            long cost = Math.max(1, data.getLong("Cost"));
            ItemStack stack = ItemStack.parseOptional(accessor.getLevel().registryAccess(), data.getCompound("Item"));
            tooltip.add(Component.translatable("jade.stellarharvest.launching",
                    stack.getHoverName(), Math.min(100, charge * 100 / cost)));
            tooltip.add(Component.translatable("jade.stellarharvest.charge",
                    Format.compact(charge), Format.compact(cost)).withStyle(ChatFormatting.GRAY));
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }

    enum Array implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        private static final ResourceLocation UID = StellarHarvest.id("array");

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (!(accessor.getBlockEntity() instanceof TargetingArrayBlockEntity array)) return;
            ListTag scans = new ListTag();
            for (int i = 0; i < TargetingArrayBlockEntity.CHANNELS; i++) {
                TargetingArrayBlockEntity.Channel ch = array.channel(i);
                int status = ch.status();
                if (status != TargetingArrayBlockEntity.STATUS_SCANNING && status != TargetingArrayBlockEntity.STATUS_NO_ENERGY) {
                    continue;
                }
                CompoundTag scan = new CompoundTag();
                scan.put("Item", array.inventory().getStackInSlot(i).copyWithCount(1)
                        .saveOptional(accessor.getLevel().registryAccess()));
                scan.putInt("Progress", ch.progress());
                scan.putBoolean("Stalled", status == TargetingArrayBlockEntity.STATUS_NO_ENERGY);
                scans.add(scan);
            }
            data.put("Scans", scans);
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            for (Tag t : accessor.getServerData().getList("Scans", Tag.TAG_COMPOUND)) {
                CompoundTag scan = (CompoundTag) t;
                ItemStack stack = ItemStack.parseOptional(accessor.getLevel().registryAccess(), scan.getCompound("Item"));
                Component line = Component.translatable("jade.stellarharvest.scanning", stack.getHoverName(),
                        scan.getInt("Progress") / 10);
                tooltip.add(scan.getBoolean("Stalled")
                        ? line.copy().append(" ").append(Component.translatable("gui.stellarharvest.array.no_energy"))
                                .withStyle(ChatFormatting.RED)
                        : line);
            }
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }

    enum Receiver implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        private static final ResourceLocation UID = StellarHarvest.id("receiver");

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof OrbitalReceiverBlockEntity receiver) {
                data.putBoolean("Active", receiver.isActive());
                data.putLong("Buffered", receiver.bufferedTotal());
                data.putDouble("Rate", receiver.lastRates().values().stream().mapToDouble(Double::doubleValue).sum());
                data.putInt("Blocked", receiver.blockedTier());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (!data.contains("Active")) return;
            if (!data.getBoolean("Active")) {
                tooltip.add(Component.translatable("jade.stellarharvest.receiver.inactive").withStyle(ChatFormatting.RED));
                return;
            }
            tooltip.add(Component.translatable("jade.stellarharvest.receiver.active").withStyle(ChatFormatting.GREEN));
            tooltip.add(Component.translatable("jade.stellarharvest.receiver.rate", Format.rate(data.getDouble("Rate"))));
            tooltip.add(Component.translatable("jade.stellarharvest.receiver.buffer",
                    Format.compact(data.getLong("Buffered"))).withStyle(ChatFormatting.GRAY));
            if (data.getInt("Blocked") > 0) {
                tooltip.add(Component.translatable("jade.stellarharvest.receiver.tier_limit", data.getInt("Blocked"))
                        .withStyle(ChatFormatting.GOLD));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }
}
