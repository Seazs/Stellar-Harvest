package com.stellarharvest.client;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.client.screen.OrbitalLauncherScreen;
import com.stellarharvest.client.screen.TargetingArrayScreen;
import com.stellarharvest.registry.ModMenus;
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
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(BeaconColors::registerProperties));
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.ORBITAL_LAUNCHER.get(), OrbitalLauncherScreen::new);
        event.register(ModMenus.TARGETING_ARRAY.get(), TargetingArrayScreen::new);
    }
}
