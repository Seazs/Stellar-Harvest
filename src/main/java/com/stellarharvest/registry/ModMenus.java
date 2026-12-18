package com.stellarharvest.registry;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.menu.OrbitalLauncherMenu;
import com.stellarharvest.menu.TargetingArrayMenu;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, StellarHarvest.MOD_ID);

    public static final Supplier<MenuType<OrbitalLauncherMenu>> ORBITAL_LAUNCHER =
            MENUS.register("orbital_launcher", () -> IMenuTypeExtension.create(OrbitalLauncherMenu::new));

    public static final Supplier<MenuType<TargetingArrayMenu>> TARGETING_ARRAY =
            MENUS.register("targeting_array", () -> IMenuTypeExtension.create(TargetingArrayMenu::new));

    private ModMenus() {}
}
