package com.stellarharvest.compat.jei;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.item.TargetingBeaconItem;
import com.stellarharvest.registry.ModItems;
import javax.annotation.Nullable;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.ISubtypeRegistration;
import com.stellarharvest.Tiers;
import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.asteroid.AsteroidResolver;
import com.stellarharvest.orbit.FleetInfo;
import com.stellarharvest.registry.ModBlocks;
import com.stellarharvest.registry.ModRegistries;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Optional JEI integration, only loaded by JEI itself. Never reference this class from mod code. */
@JeiPlugin
public class StellarHarvestJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return StellarHarvest.id("jei");
    }

    /** One JEI entry per targeting beacon target (iron beacon, gold beacon...). */
    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(ModItems.TARGETING_BEACON.get(), new ISubtypeInterpreter<ItemStack>() {
            @Nullable
            @Override
            public Object getSubtypeData(ItemStack stack, UidContext context) {
                return TargetingBeaconItem.target(stack);
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                ResourceLocation target = TargetingBeaconItem.target(stack);
                return target == null ? "" : target.toString();
            }
        });
    }

    /** Information pages: drone power comparison, per-asteroid beacon numbers, block roles. */
    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (int tier = 1; tier <= Tiers.MAX; tier++) {
            registration.addIngredientInfo(new ItemStack(ModItems.drone(tier)), VanillaTypes.ITEM_STACK,
                    FleetInfo.droneDetails(tier).toArray(Component[]::new));
        }
        registration.addIngredientInfo(new ItemStack(ModBlocks.ORBITAL_LAUNCHER.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("info.stellarharvest.launcher"));
        registration.addIngredientInfo(new ItemStack(ModBlocks.TARGETING_ARRAY.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("info.stellarharvest.array"));
        registration.addIngredientInfo(new ItemStack(ModBlocks.TARGETING_RELAY.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("info.stellarharvest.relay"));
        registration.addIngredientInfo(new ItemStack(ModBlocks.LAUNCH_PAD_CONTROLLER.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("info.stellarharvest.launch_pad"));
        for (var tower : ModBlocks.SERVICE_TOWERS) {
            registration.addIngredientInfo(new ItemStack(tower.get()), VanillaTypes.ITEM_STACK,
                    Component.translatable("info.stellarharvest.service_tower"));
        }
        registration.addIngredientInfo(new ItemStack(ModBlocks.CAPTURE_DISH_CONTROLLER.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("info.stellarharvest.capture_dish"));
        registration.addIngredientInfo(java.util.List.of(new ItemStack(ModBlocks.ENERGY_PORT.get()),
                new ItemStack(ModBlocks.ITEM_PORT.get())), VanillaTypes.ITEM_STACK,
                Component.translatable("info.stellarharvest.port"));
        registration.addIngredientInfo(new ItemStack(ModBlocks.ORBITAL_RECEIVER.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("info.stellarharvest.receiver"));
        registration.addIngredientInfo(new ItemStack(ModBlocks.FLEET_TERMINAL.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("info.stellarharvest.terminal"));
        registration.addIngredientInfo(new ItemStack(ModItems.TARGETING_CORE.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("info.stellarharvest.core"));

        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        level.registryAccess().registry(ModRegistries.ASTEROID).ifPresent(registry -> registry.entrySet().forEach(entry -> {
            Asteroid asteroid = entry.getValue();
            ItemStack output = AsteroidResolver.outputStack(asteroid);
            if (output.isEmpty()) return;
            ItemStack beacon = ModItems.TARGETING_BEACON.get().forTarget(entry.getKey().location());
            registration.addIngredientInfo(beacon, VanillaTypes.ITEM_STACK,
                    FleetInfo.beaconDetails(asteroid, output.getHoverName()).toArray(Component[]::new));
        }));
    }
}
