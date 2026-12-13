package com.stellarharvest.item;

import com.stellarharvest.orbit.FleetInfo;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A mining robot. Once launched it stays in orbit forever and mines asteroids of tier <= its own. */
public class MiningDroneItem extends Item {
    private final int tier;

    public MiningDroneItem(int tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public int tier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.stellarharvest.tier", tier).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.stellarharvest.drone.mines", tier).withStyle(ChatFormatting.GRAY));
        tooltip.addAll(FleetInfo.droneTooltip(tier));
        tooltip.add(Component.translatable("tooltip.stellarharvest.drone.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
