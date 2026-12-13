package com.stellarharvest.datagen;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.asteroid.AsteroidShape;
import com.stellarharvest.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModItemModelProvider extends ItemModelProvider {
    public ModItemModelProvider(PackOutput output, ExistingFileHelper files) {
        super(output, StellarHarvest.MOD_ID, files);
    }

    @Override
    protected void registerModels() {
        basicItem(ModItems.TARGETING_CORE.get());
        basicItem(ModItems.THRUSTER.get());
        beacon();
        ModItems.DRONES.forEach(drone -> basicItem(drone.get()));
    }

    /** Base frame (layer0) + tinted resource icon (layer1); the icon shape is picked by an item property. */
    private void beacon() {
        ResourceLocation frame = modLoc("item/targeting_beacon");
        ItemModelBuilder main = withExistingParent("targeting_beacon", mcLoc("item/generated"))
                .texture("layer0", frame).texture("layer1", modLoc("item/beacon_icon_rock"));
        for (AsteroidShape shape : AsteroidShape.values()) {
            String name = "targeting_beacon_" + shape.getSerializedName();
            withExistingParent(name, mcLoc("item/generated"))
                    .texture("layer0", frame)
                    .texture("layer1", modLoc("item/beacon_icon_" + shape.getSerializedName()));
            main.override().predicate(AsteroidShape.ICON_PROPERTY, shape.iconValue())
                    .model(new ModelFile.UncheckedModelFile(modLoc("item/" + name))).end();
        }
    }
}
