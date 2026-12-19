package com.stellarharvest.client;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.client.screen.OrbitalLauncherScreen;
import com.stellarharvest.client.screen.TargetingArrayScreen;
import com.stellarharvest.client.render.CaptureDishRenderer;
import com.stellarharvest.client.render.FleetTerminalRenderer;
import com.stellarharvest.client.render.LaunchPadRenderer;
import com.stellarharvest.client.render.LaunchRenderer;
import com.stellarharvest.client.render.TargetingArrayRenderer;
import com.stellarharvest.registry.ModBlockEntities;
import com.stellarharvest.registry.ModMenus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = StellarHarvest.MOD_ID, dist = Dist.CLIENT)
public final class StellarHarvestClient {
    public StellarHarvestClient(IEventBus modBus, ModContainer container) {
        modBus.addListener(StellarHarvestClient::registerScreens);
        modBus.addListener(BeaconColors::registerColors);
        modBus.addListener(StellarHarvestClient::registerRenderers);
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(BeaconColors::registerProperties));
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.TARGETING_ARRAY.get(), TargetingArrayRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.FLEET_TERMINAL.get(), FleetTerminalRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.CAPTURE_DISH_CONTROLLER.get(), CaptureDishRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ORBITAL_LAUNCHER.get(), LaunchRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.LAUNCH_PAD_CONTROLLER.get(), LaunchPadRenderer::new);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.ORBITAL_LAUNCHER.get(), OrbitalLauncherScreen::new);
        event.register(ModMenus.TARGETING_ARRAY.get(), TargetingArrayScreen::new);
    }
}
