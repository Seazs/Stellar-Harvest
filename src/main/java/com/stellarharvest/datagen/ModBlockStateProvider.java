package com.stellarharvest.datagen;

import com.stellarharvest.block.OwnedMachineBlock;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import com.stellarharvest.block.FleetTerminalBlock;
import com.stellarharvest.block.TargetingArrayBlock;
import com.stellarharvest.block.TargetingRelayBlock;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import com.stellarharvest.StellarHarvest;
import com.stellarharvest.registry.ModBlocks;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModBlockStateProvider extends BlockStateProvider {
    public ModBlockStateProvider(PackOutput output, ExistingFileHelper files) {
        super(output, StellarHarvest.MOD_ID, files);
    }

    @Override
    protected void registerStatesAndModels() {
        machine(ModBlocks.ORBITAL_LAUNCHER.get(), "orbital_launcher", true, true);
        hologramTable();
        relay();
        multiblocks();
        machine(ModBlocks.ORBITAL_RECEIVER.get(), "orbital_receiver", true, true);
        terminal();
    }

    /** Horizontal machine: front faces the player; front (and top) switch to their _on textures while active. */
    private void machine(Block block, String name, boolean activeFront, boolean activeTop) {
        ModelFile idle = models().orientableWithBottom(name,
                tex(name + "_side"), tex(name + "_front"), tex("machine_bottom"), tex(name + "_top"));
        ModelFile active = activeFront || activeTop
                ? models().orientableWithBottom(name + "_on", tex(name + "_side"),
                        tex(name + (activeFront ? "_front_on" : "_front")), tex("machine_bottom"),
                        tex(name + (activeTop ? "_top_on" : "_top")))
                : idle;
        getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(OwnedMachineBlock.ACTIVE) ? active : idle)
                .rotationY(((int) state.getValue(OwnedMachineBlock.FACING).toYRot() + 180) % 360)
                .build());
        simpleBlockItem(block, idle);
    }

    /** Fleet terminal: standing console, pedestal + sloped keyboard below, screen housing above. Front = north. */
    private void terminal() {
        BlockModelBuilder lower = terminalTextures(models().withExistingParent("fleet_terminal_lower", mcLoc("block/block")));
        consoleLower(lower, 0);
        BlockModelBuilder upper = terminalTextures(models().withExistingParent("fleet_terminal_upper", mcLoc("block/block")));
        consoleUpper(upper, 0);
        getVariantBuilder(ModBlocks.FLEET_TERMINAL.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(FleetTerminalBlock.HALF) == DoubleBlockHalf.LOWER ? lower : upper)
                .rotationY(((int) state.getValue(OwnedMachineBlock.FACING).toYRot() + 180) % 360)
                .build());
        BlockModelBuilder item = terminalTextures(models().withExistingParent("fleet_terminal_item", mcLoc("block/block")));
        consoleLower(item, 0);
        consoleUpper(item, 16);
        item.transforms()
                .transform(ItemDisplayContext.GUI).rotation(30, 225, 0).translation(0, -3, 0).scale(0.38f).end()
                .transform(ItemDisplayContext.GROUND).translation(0, 2, 0).scale(0.2f).end()
                .transform(ItemDisplayContext.FIXED).translation(0, -4, 0).scale(0.4f).end()
                .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(75, 45, 0).translation(0, 1.5f, 0).scale(0.3f).end()
                .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0, 45, 0).translation(0, -2, 0).scale(0.3f).end()
                .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(0, 225, 0).translation(0, -2, 0).scale(0.3f).end();
        itemModels().getBuilder("fleet_terminal").parent(item);
    }

    private BlockModelBuilder terminalTextures(BlockModelBuilder b) {
        return b.texture("front", tex("fleet_terminal_front")).texture("side", tex("fleet_terminal_side"))
                .texture("side_upper", tex("fleet_terminal_side_upper")).texture("back", tex("fleet_terminal_back"))
                .texture("back_upper", tex("fleet_terminal_back_upper")).texture("top", tex("fleet_terminal_top"))
                .texture("bottom", tex("machine_bottom")).texture("keyboard", tex("fleet_terminal_keyboard"))
                .texture("screen", tex("fleet_terminal_screen")).texture("particle", tex("fleet_terminal_back"));
    }

    /**
     * Pedestal x1-15 y0-13 z2-16 and desk x1-15 y13-16 z0-16 (keyboard on its top), flush with the back of the block. Faces use automatic UVs (the
     * textures are drawn at those pixels); west faces are mirrored so both sides share one texture.
     */
    private static void consoleLower(BlockModelBuilder b, float y) {
        b.element().from(1, y, 2).to(15, y + 13, 16)
                .face(Direction.NORTH).texture("#front").end()
                .face(Direction.SOUTH).texture("#back").end()
                .face(Direction.EAST).texture("#side").end()
                .face(Direction.WEST).texture("#side").uvs(14, 3, 0, 16).end()
                .face(Direction.DOWN).texture("#bottom").end()
                .end();
        b.element().from(1, y + 13, 0).to(15, y + 16, 16)
                .face(Direction.NORTH).texture("#front").end()
                .face(Direction.SOUTH).texture("#back").end()
                .face(Direction.EAST).texture("#side").end()
                .face(Direction.WEST).texture("#side").uvs(16, 0, 0, 3).end()
                .face(Direction.UP).texture("#keyboard").end()
                .face(Direction.DOWN).texture("#bottom").end()
                .end();
    }

    /** Screen panel x1-15 y0-16 z6-16 and the screen bezel x1-15 y0-15 z5-6 in front of it. */
    private static void consoleUpper(BlockModelBuilder b, float y) {
        b.element().from(1, y, 6).to(15, y + 16, 16)
                .face(Direction.NORTH).texture("#screen").end()
                .face(Direction.SOUTH).texture("#back_upper").end()
                .face(Direction.EAST).texture("#side_upper").end()
                .face(Direction.WEST).texture("#side_upper").uvs(10, 0, 0, 16).end()
                .face(Direction.UP).texture("#top").end()
                .end();
        b.element().from(1, y, 5).to(15, y + 15, 6)
                .face(Direction.NORTH).texture("#screen").emissivity(15, 15).end()
                .face(Direction.EAST).texture("#side_upper").end()
                .face(Direction.WEST).texture("#side_upper").uvs(11, 1, 10, 16).end()
                .face(Direction.UP).texture("#top").end()
                .end();
    }

    /** Launch pad, capture dish and shared parts. */
    private void multiblocks() {
        controller(ModBlocks.LAUNCH_PAD_CONTROLLER.get(), "launch_pad_controller", tex("launch_plate"));
        controller(ModBlocks.CAPTURE_DISH_CONTROLLER.get(), "capture_dish_controller", tex("machine_casing"));
        simpleBlockWithItem(ModBlocks.LAUNCH_PLATE.get(),
                models().cubeBottomTop("launch_plate", tex("machine_casing"), tex("machine_bottom"), tex("launch_plate")));
        simpleBlockWithItem(ModBlocks.LAUNCH_PLATE_HAZARD.get(), models().cubeBottomTop("launch_plate_hazard",
                tex("machine_casing"), tex("machine_bottom"), tex("launch_plate_hazard")));
        ModelFile well = models().cubeBottomTop("launch_well", tex("machine_casing"), tex("machine_bottom"), tex("launch_well"));
        ModelFile wellOn = models().cubeBottomTop("launch_well_on", tex("machine_casing"), tex("machine_bottom"),
                tex("launch_well_on"));
        getVariantBuilder(ModBlocks.LAUNCH_WELL.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(OwnedMachineBlock.ACTIVE) ? wellOn : well).build());
        simpleBlockItem(ModBlocks.LAUNCH_WELL.get(), well);
        for (int i = 0; i < ModBlocks.SERVICE_TOWERS.size(); i++) {
            String name = "service_tower_" + ModBlocks.TOWER_MATERIALS.get(i);
            simpleBlockWithItem(ModBlocks.SERVICE_TOWERS.get(i).get(), models().cubeAll(name, tex(name)));
        }
        simpleBlockWithItem(ModBlocks.SERVICE_TOWER_CAP.get(),
                models().cubeColumn("service_tower_cap", tex("service_tower_cap_side"), tex("service_tower_cap_top")));
        simpleBlockWithItem(ModBlocks.MACHINE_CASING.get(), models().cubeAll("machine_casing", tex("machine_casing")));
        simpleBlockWithItem(ModBlocks.DELUGE_TANK.get(),
                models().cubeColumn("deluge_tank", tex("deluge_tank_side"), tex("deluge_tank_top")));
        simpleBlockWithItem(ModBlocks.ENERGY_PORT.get(), models().cubeAll("energy_port", tex("energy_port")));
        simpleBlockWithItem(ModBlocks.ITEM_PORT.get(), models().cubeAll("item_port", tex("item_port")));
        simpleBlockWithItem(ModBlocks.DISH_PANEL.get(),
                models().cubeBottomTop("dish_panel", tex("dish_panel_side"), tex("machine_bottom"), tex("dish_panel")));
        BlockModelBuilder mast = models().withExistingParent("dish_mast", mcLoc("block/block"))
                .texture("side", tex("dish_mast")).texture("particle", tex("dish_mast"));
        mast.element().from(5, 0, 5).to(11, 16, 11).allFaces((dir, face) -> {
            face.texture("#side");
            if (dir.getAxis() == Direction.Axis.Y) face.cullface(dir).uvs(5, 5, 11, 11);
            else face.uvs(5, 0, 11, 16);
        }).end();
        simpleBlockWithItem(ModBlocks.DISH_MAST.get(), mast);
        BlockModelBuilder focus = models().withExistingParent("dish_focus", mcLoc("block/block"))
                .texture("all", tex("dish_focus")).texture("particle", tex("dish_focus"));
        focus.element().from(0, 0, 0).to(16, 16, 16)
                .allFaces((dir, face) -> face.texture("#all").cullface(dir).emissivity(15, 15)).end();
        simpleBlockWithItem(ModBlocks.DISH_FOCUS.get(), focus);
    }

    /** Multiblock controller: lit front while working, casing sides, given top. */
    private void controller(Block block, String name, ResourceLocation top) {
        ModelFile idle = models().orientableWithBottom(name, tex("machine_casing"), tex(name + "_front"),
                tex("machine_bottom"), top);
        ModelFile active = models().orientableWithBottom(name + "_on", tex("machine_casing"), tex(name + "_front_on"),
                tex("machine_bottom"), top);
        getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(OwnedMachineBlock.ACTIVE) ? active : idle)
                .rotationY(((int) state.getValue(OwnedMachineBlock.FACING).toYRot() + 180) % 360)
                .build());
        simpleBlockItem(block, idle);
    }

    /** Targeting array: a 12-high holographic table (the hologram itself is a block entity renderer). */
    private void hologramTable() {
        String name = "targeting_array";
        ModelFile idle = table(name, tex(name + "_front"), tex(name + "_top"));
        ModelFile active = table(name + "_on", tex(name + "_front_on"), tex(name + "_top_on"));
        // built into a station: a full controller block, flush with the casings around it
        ModelFile station = models().orientableWithBottom("targeting_station", tex("machine_casing"),
                tex("targeting_station_front"), tex("machine_bottom"), tex("machine_casing"));
        ModelFile stationOn = models().orientableWithBottom("targeting_station_on", tex("machine_casing"),
                tex("targeting_station_front_on"), tex("machine_bottom"), tex("machine_casing"));
        getVariantBuilder(ModBlocks.TARGETING_ARRAY.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(TargetingArrayBlock.STATION)
                        ? (state.getValue(OwnedMachineBlock.ACTIVE) ? stationOn : station)
                        : (state.getValue(OwnedMachineBlock.ACTIVE) ? active : idle))
                .rotationY(((int) state.getValue(OwnedMachineBlock.FACING).toYRot() + 180) % 360)
                .build());
        simpleBlockItem(ModBlocks.TARGETING_ARRAY.get(), idle);
    }

    private ModelFile table(String name, ResourceLocation front, ResourceLocation top) {
        BlockModelBuilder b = models().withExistingParent(name, mcLoc("block/block"))
                .texture("front", front).texture("side", tex("targeting_array_side")).texture("top", top)
                .texture("bottom", tex("machine_bottom")).texture("particle", tex("targeting_array_side"));
        b.element().from(0, 0, 0).to(16, 12, 16)
                .face(Direction.NORTH).texture("#front").uvs(0, 4, 16, 16).cullface(Direction.NORTH).end()
                .face(Direction.SOUTH).texture("#side").uvs(0, 4, 16, 16).cullface(Direction.SOUTH).end()
                .face(Direction.EAST).texture("#side").uvs(0, 4, 16, 16).cullface(Direction.EAST).end()
                .face(Direction.WEST).texture("#side").uvs(0, 4, 16, 16).cullface(Direction.WEST).end()
                .face(Direction.UP).texture("#top").end()
                .face(Direction.DOWN).texture("#bottom").cullface(Direction.DOWN).end()
                .end();
        return b;
    }

    /** Targeting relay: casing foot, pole, stepped mini-dish tilted toward its front, glowing feed. */
    private void relay() {
        BlockModelBuilder b = models().withExistingParent("targeting_relay", mcLoc("block/block"))
                .texture("base", tex("machine_casing")).texture("pole", tex("dish_mast"))
                .texture("dish", tex("dish_panel")).texture("rim", tex("dish_panel_side"))
                .texture("tip", tex("relay_tip")).texture("particle", tex("machine_casing"));
        box(b, 4, 0, 4, 12, 3, 12, "#base", "#base", 0);
        box(b, 7, 3, 7, 9, 10, 9, "#pole", "#pole", 0);
        float tilt = -22.5f;
        box(b, 5, 10, 5, 11, 11, 11, "#dish", "#rim", tilt);
        box(b, 3, 11, 3, 13, 12, 5, "#dish", "#rim", tilt);
        box(b, 3, 11, 11, 13, 12, 13, "#dish", "#rim", tilt);
        box(b, 3, 11, 5, 5, 12, 11, "#dish", "#rim", tilt);
        box(b, 11, 11, 5, 13, 12, 11, "#dish", "#rim", tilt);
        box(b, 2, 12, 2, 14, 13, 3, "#dish", "#rim", tilt);
        box(b, 2, 12, 13, 14, 13, 14, "#dish", "#rim", tilt);
        box(b, 2, 12, 3, 3, 13, 13, "#dish", "#rim", tilt);
        box(b, 13, 12, 3, 14, 13, 13, "#dish", "#rim", tilt);
        box(b, 7.5f, 11, 7.5f, 8.5f, 14, 8.5f, "#pole", "#pole", tilt);
        b.element().from(7, 14, 7).to(9, 16, 9).allFaces((dir, face) -> face.texture("#tip").emissivity(15, 15))
                .rotation().origin(8, 10, 8).axis(Direction.Axis.X).angle(tilt).end().end();
        // formed (drawn by the array): only the mount stays, the dish is animated
        BlockModelBuilder mount = models().withExistingParent("targeting_relay_mount", mcLoc("block/block"))
                .texture("base", tex("machine_casing")).texture("pole", tex("dish_mast"))
                .texture("particle", tex("machine_casing"));
        box(mount, 5, 0, 5, 11, 2, 11, "#base", "#base", 0);
        box(mount, 7, 2, 7, 9, 9, 9, "#pole", "#pole", 0);
        getVariantBuilder(ModBlocks.TARGETING_RELAY.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(TargetingRelayBlock.FORMED) ? mount : b)
                .rotationY(((int) state.getValue(TargetingRelayBlock.FACING).toYRot() + 180) % 360)
                .build());
        simpleBlockItem(ModBlocks.TARGETING_RELAY.get(), b);
    }

    /** One element: `top` texture on up/down, `side` on the four sides; optional tilt around X at the dish hub. */
    private static void box(BlockModelBuilder b, float x0, float y0, float z0, float x1, float y1, float z1,
            String top, String side, float tilt) {
        var e = b.element().from(x0, y0, z0).to(x1, y1, z1)
                .allFaces((dir, face) -> face.texture(dir.getAxis() == Direction.Axis.Y ? top : side));
        if (tilt != 0) e.rotation().origin(8, 10, 8).axis(Direction.Axis.X).angle(tilt).end();
        e.end();
    }

    private static ResourceLocation tex(String name) {
        return StellarHarvest.id("block/" + name);
    }
}
