package com.stellarharvest;

import com.mojang.logging.LogUtils;
import com.stellarharvest.asteroid.AsteroidResolver;
import com.stellarharvest.config.CommonConfig;
import com.stellarharvest.config.ServerConfig;
import com.stellarharvest.datagen.DataGenerators;
import com.stellarharvest.network.ModNetwork;
import com.stellarharvest.registry.ModBlockEntities;
import com.stellarharvest.registry.ModBlocks;
import com.stellarharvest.registry.ModCapabilities;
import com.stellarharvest.registry.ModCreativeTabs;
import com.stellarharvest.registry.ModDataComponents;
import com.stellarharvest.registry.ModIngredients;
import com.stellarharvest.registry.ModItems;
import com.stellarharvest.registry.ModMenus;
import com.stellarharvest.registry.ModRegistries;
import com.stellarharvest.registry.ModTriggers;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import org.slf4j.Logger;

@Mod(StellarHarvest.MOD_ID)
public final class StellarHarvest {
    public static final String MOD_ID = "stellarharvest";
    public static final Logger LOGGER = LogUtils.getLogger();

    public StellarHarvest(IEventBus modBus, ModContainer container) {
        ModDataComponents.REGISTER.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModIngredients.INGREDIENT_TYPES.register(modBus);
        ModTriggers.TRIGGERS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);

        modBus.addListener(ModRegistries::onNewRegistry);
        modBus.addListener(ModCapabilities::register);
        modBus.addListener(ModNetwork::register);
        modBus.addListener(DataGenerators::gather);

        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> AsteroidResolver.clearCache());

        container.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        container.registerConfig(ModConfig.Type.COMMON, CommonConfig.SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
