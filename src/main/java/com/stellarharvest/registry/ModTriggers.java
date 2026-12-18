package com.stellarharvest.registry;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.advancement.FleetTrigger;
import java.util.function.Supplier;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModTriggers {
    public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS =
            DeferredRegister.create(Registries.TRIGGER_TYPE, StellarHarvest.MOD_ID);

    public static final Supplier<FleetTrigger> FLEET = TRIGGERS.register("fleet", FleetTrigger::new);

    private ModTriggers() {}
}
