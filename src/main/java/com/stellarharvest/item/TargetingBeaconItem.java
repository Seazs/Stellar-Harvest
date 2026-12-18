package com.stellarharvest.item;

import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.asteroid.AsteroidResolver;
import com.stellarharvest.registry.ModDataComponents;
import com.stellarharvest.registry.ModRegistries;
import com.stellarharvest.orbit.AsteroidClass;
import com.stellarharvest.orbit.FleetMath;
import com.stellarharvest.util.Format;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Launched once to unlock an asteroid. The target asteroid id is stored in a data component. */
public class TargetingBeaconItem extends Item {
    public TargetingBeaconItem(Properties properties) {
        super(properties);
    }

    public ItemStack forTarget(ResourceLocation asteroid) {
        ItemStack stack = new ItemStack(this);
        stack.set(ModDataComponents.TARGET.get(), asteroid);
        return stack;
    }

    @Nullable
    public static ResourceLocation target(ItemStack stack) {
        return stack.get(ModDataComponents.TARGET.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ResourceLocation id = target(stack);
        if (id == null) {
            tooltip.add(Component.translatable("tooltip.stellarharvest.beacon.no_target").withStyle(ChatFormatting.RED));
            return;
        }
        HolderLookup.Provider registries = context.registries();
        Optional<Asteroid> asteroid = registries == null ? Optional.empty()
                : registries.lookup(ModRegistries.ASTEROID)
                        .flatMap(l -> l.get(ResourceKey.create(ModRegistries.ASTEROID, id)))
                        .map(h -> h.value());
        if (asteroid.isPresent()) {
            ItemStack output = AsteroidResolver.outputStack(asteroid.get());
            Component name = output.isEmpty() ? Component.literal(id.toString()) : output.getHoverName();
            tooltip.add(Component.translatable("tooltip.stellarharvest.beacon.target", name).withStyle(ChatFormatting.AQUA));
            int tier = asteroid.get().tier();
            tooltip.add(Component.translatable("info.stellarharvest.beacon.tier", tier, tier).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("info.stellarharvest.beacon.capacity",
                    Format.compact(AsteroidClass.FRAGMENT.capacity()), Format.compact(AsteroidClass.LEGENDARY.capacity()))
                    .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("info.stellarharvest.beacon.scan_time",
                    Format.compact(FleetMath.scanTicks(tier) / 20.0)).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("info.stellarharvest.install_cost", Format.compact(FleetMath.launchCost(tier)))
                    .withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.stellarharvest.beacon.target", id.toString()).withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("tooltip.stellarharvest.beacon.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
