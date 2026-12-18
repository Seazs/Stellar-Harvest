package com.stellarharvest.gametest;

import com.stellarharvest.block.OwnedMachineBlock;
import com.stellarharvest.block.entity.TargetingArrayBlockEntity;
import com.stellarharvest.StellarHarvest;
import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.asteroid.AsteroidResolver;
import com.stellarharvest.block.entity.OrbitalLauncherBlockEntity;
import com.stellarharvest.block.entity.OrbitalReceiverBlockEntity;
import com.stellarharvest.orbit.Fleet;
import com.stellarharvest.orbit.FleetMath;
import com.stellarharvest.orbit.OrbitalData;
import com.stellarharvest.registry.ModBlocks;
import com.stellarharvest.registry.ModItems;
import com.stellarharvest.registry.ModRegistries;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Run with: gradlew runGameTestServer */
@GameTestHolder(StellarHarvest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StellarHarvestGameTests {
    private static final String EMPTY = "empty";
    private static final BlockPos MACHINE = new BlockPos(1, 1, 1);

    private StellarHarvestGameTests() {}

    @GameTest(template = EMPTY)
    public static void asteroidRegistryLoaded(GameTestHelper helper) {
        Registry<Asteroid> registry = helper.getLevel().registryAccess().registryOrThrow(ModRegistries.ASTEROID);
        Asteroid iron = registry.get(StellarHarvest.id("iron"));
        Asteroid coal = registry.get(StellarHarvest.id("coal"));
        helper.assertTrue(iron != null && coal != null, "builtin asteroids missing");
        helper.assertTrue(AsteroidResolver.outputStack(iron).is(Items.IRON_INGOT), "iron asteroid should produce iron ingots");
        helper.assertTrue(AsteroidResolver.outputStack(coal).is(Items.COAL), "coal asteroid should produce coal");
        Asteroid unobtainium = registry.get(StellarHarvest.id("unobtainium"));
        // visible exactly when the mod providing it is installed (Allthemodium is in the dev runtime)
        helper.assertTrue(unobtainium != null
                        && AsteroidResolver.isAvailable(unobtainium) == ModList.get().isLoaded("allthemodium"),
                "unobtainium must be shown only when its mod is installed");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void launcherLaunchesDrone(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        helper.setBlock(MACHINE, ModBlocks.ORBITAL_LAUNCHER.get());
        OrbitalLauncherBlockEntity launcher = helper.getBlockEntity(MACHINE);
        launcher.setOwner(owner, "test");
        launcher.automationInventory().insertItem(0, new ItemStack(ModItems.drone(1)), false);
        launcher.energy().receiveEnergy(1_000_000, false);
        Fleet fleet = OrbitalData.get(helper.getLevel().getServer()).fleet(owner);
        helper.succeedWhen(() -> {
            helper.assertTrue(fleet.robots(1) == 1, "drone not launched");
            helper.assertTrue(launcher.inventory().getStackInSlot(0).isEmpty(), "drone not consumed");
        });
    }

    @GameTest(template = EMPTY)
    public static void launcherShowsActiveState(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.ORBITAL_LAUNCHER.get());
        OrbitalLauncherBlockEntity launcher = helper.getBlockEntity(MACHINE);
        launcher.setOwner(UUID.randomUUID(), "test");
        // not enough energy to finish: the launcher keeps charging, so it stays active
        launcher.energy().receiveEnergy(1_000, false);
        launcher.automationInventory().insertItem(0, new ItemStack(ModItems.drone(1)), false);
        helper.runAfterDelay(5, () -> {
            helper.assertBlockProperty(MACHINE, OwnedMachineBlock.ACTIVE, true);
            launcher.inventory().setStackInSlot(0, ItemStack.EMPTY);
            helper.runAfterDelay(5, () -> {
                helper.assertBlockProperty(MACHINE, OwnedMachineBlock.ACTIVE, false);
                helper.succeed();
            });
        });
    }

    @GameTest(template = EMPTY)
    public static void arrayInstallsBeacons(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        helper.setBlock(MACHINE, ModBlocks.TARGETING_ARRAY.get());
        TargetingArrayBlockEntity array = helper.getBlockEntity(MACHINE);
        array.setOwner(owner, "test");
        array.inventory().setStackInSlot(0,
                ModItems.TARGETING_BEACON.get().forTarget(StellarHarvest.id("iron")).copyWithCount(2));
        for (int i = 0; i < 10; i++) array.energy().receiveEnergy(1_000_000, false); // 2 beacons of iron's tier
        Fleet fleet = OrbitalData.get(helper.getLevel().getServer()).fleet(owner);
        helper.succeedWhen(() -> {
            helper.assertTrue(fleet.beacons(StellarHarvest.id("iron")) == 2, "both beacons should be installed");
            helper.assertTrue(fleet.capacity(StellarHarvest.id("iron")) == 2 * FleetMath.capacity(1), "wrong capacity");
            helper.assertTrue(array.inventory().getStackInSlot(0).isEmpty(), "beacons not consumed");
        });
    }

    @GameTest(template = EMPTY)
    public static void launcherRejectsBeacons(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.ORBITAL_LAUNCHER.get());
        OrbitalLauncherBlockEntity launcher = helper.getBlockEntity(MACHINE);
        ItemStack beacon = ModItems.TARGETING_BEACON.get().forTarget(StellarHarvest.id("iron"));
        ItemStack left = launcher.automationInventory().insertItem(0, beacon, false);
        helper.assertTrue(left.getCount() == 1, "launcher should not accept beacons");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void beaconsCapAssignment(GameTestHelper helper) {
        Fleet fleet = OrbitalData.get(helper.getLevel().getServer()).fleet(UUID.randomUUID());
        ResourceLocation iron = StellarHarvest.id("iron");
        long perBeacon = FleetMath.capacity(1);
        fleet.unlock(iron);
        fleet.addRobots(1, perBeacon * 3);
        fleet.addRobots(2, 5);
        fleet.setAssigned(iron, 1, perBeacon * 3);
        helper.assertTrue(fleet.assignedOn(iron) == perBeacon, "assignment should stop at one beacon's capacity");
        fleet.setAssigned(iron, 2, 5);
        helper.assertTrue(fleet.assigned(iron, 2) == 0, "full asteroid should refuse more robots");
        fleet.addBeacons(iron, 1);
        fleet.setAssigned(iron, 1, perBeacon * 3);
        helper.assertTrue(fleet.assignedOn(iron) == perBeacon * 2, "second beacon should double the capacity");
        // a fleet saved with more robots than its beacons allow gets trimmed, weakest tiers first
        Fleet loaded = Fleet.load(fleet.save());
        loaded.setAssigned(iron, 1, 0);
        loaded.setAssigned(iron, 2, 5);
        loaded.setAssigned(iron, 1, perBeacon * 2);
        helper.assertTrue(loaded.assigned(iron, 2) == 5 && loaded.assignedOn(iron) == perBeacon * 2, "reload/assign mismatch");
        helper.assertTrue(!loaded.trimToCapacity(), "nothing to trim within capacity");
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void receiverProducesAndUsesEnergy(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        OrbitalData data = OrbitalData.get(helper.getLevel().getServer());
        Fleet fleet = data.fleet(owner);
        fleet.addBeacons(StellarHarvest.id("iron"), 16);
        fleet.addRobots(3, 1000);
        fleet.setAssigned(StellarHarvest.id("iron"), 3, 1000);

        helper.setBlock(MACHINE, ModBlocks.ORBITAL_RECEIVER.get());
        OrbitalReceiverBlockEntity receiver = helper.getBlockEntity(MACHINE);
        receiver.setOwner(owner, "test");
        fleet.setReceiver(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(MACHINE)));
        receiver.energy().receiveEnergy(1_000_000, false);

        helper.succeedWhen(() -> {
            helper.assertTrue(receiver.isActive(), "receiver should be active");
            ItemStack out = receiver.output().extractItem(0, 64, true);
            helper.assertTrue(out.is(Items.IRON_INGOT) && !out.isEmpty(), "no iron produced");
            helper.assertTrue(receiver.energy().getEnergyStored() < 1_000_000, "no energy consumed");
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 60)
    public static void inactiveReceiverProducesNothing(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        Fleet fleet = OrbitalData.get(helper.getLevel().getServer()).fleet(owner);
        fleet.unlock(StellarHarvest.id("iron"));
        fleet.addRobot(1);
        fleet.setAssigned(StellarHarvest.id("iron"), 1, 1);

        helper.setBlock(MACHINE, ModBlocks.ORBITAL_RECEIVER.get());
        OrbitalReceiverBlockEntity receiver = helper.getBlockEntity(MACHINE);
        receiver.setOwner(owner, "test");
        receiver.energy().receiveEnergy(1_000_000, false);
        // no fleet.setReceiver(): this receiver is not the active one
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(!receiver.isActive() && receiver.bufferedTotal() == 0, "inactive receiver produced items");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void overtierPowerIsReduced(GameTestHelper helper) {
        Registry<Asteroid> registry = helper.getLevel().registryAccess().registryOrThrow(ModRegistries.ASTEROID);
        ResourceLocation iron = StellarHarvest.id("iron");
        // a tier 6 robot beats a tier 1 robot on iron, but by far less than on its own tier
        helper.assertTrue(FleetMath.robotPower(6, 1) > FleetMath.robotPower(1, 1), "higher tier should still help");
        helper.assertTrue(FleetMath.robotPower(6, 1) < FleetMath.robotPower(6, 6), "overtier bonus should be smaller");
        helper.assertTrue(FleetMath.robotPower(3, 3) == FleetMath.robotPower(3), "matched tier keeps full power");
        Fleet fleet = new Fleet();
        fleet.unlock(iron);
        fleet.addRobots(6, 1);
        fleet.setAssigned(iron, 6, 1);
        helper.assertTrue(FleetMath.power(fleet, iron, registry.get(iron)) == FleetMath.robotPower(6, registry.get(iron).tier()),
                "asteroid power should use the asteroid's tier");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void assignmentDrivesRates(GameTestHelper helper) {
        Registry<Asteroid> registry = helper.getLevel().registryAccess().registryOrThrow(ModRegistries.ASTEROID);
        ResourceLocation iron = StellarHarvest.id("iron");
        ResourceLocation coal = StellarHarvest.id("coal");
        ResourceLocation diamond = StellarHarvest.id("diamond");
        Fleet fleet = new Fleet();
        fleet.unlock(iron);
        fleet.unlock(coal);
        fleet.unlock(diamond);
        fleet.addRobots(1, 10);

        helper.assertTrue(FleetMath.rates(fleet, registry).get(iron) == 0, "idle robots must not mine");

        fleet.setAssigned(iron, 1, 10);
        Map<ResourceLocation, Double> rates = FleetMath.rates(fleet, registry);
        helper.assertTrue(rates.get(iron) > 0 && rates.get(coal) == 0, "only iron should be mined");
        helper.assertTrue(fleet.free(1) == 0, "all tier 1 robots should be assigned");

        fleet.setAssigned(coal, 1, 5);
        helper.assertTrue(fleet.assigned(coal, 1) == 0, "cannot assign more robots than free");

        fleet.setAssigned(iron, 1, 4);
        fleet.setAssigned(coal, 1, 6);
        rates = FleetMath.rates(fleet, registry);
        helper.assertTrue(rates.get(coal) > rates.get(iron), "coal (6 robots) should beat iron (4 robots)");

        // auto-assign fills the robots' own tier first (iron is tier 3), never the higher diamond while room is left
        fleet.addRobots(3, 3);
        FleetMath.autoAssign(fleet, registry, 3);
        helper.assertTrue(fleet.free(3) == 0 && fleet.assigned(iron, 3) == 3 && fleet.assigned(diamond, 3) == 0,
                "tier 3 auto-assign should go to tier 3 iron first");
        double ironBefore = rates.get(iron);
        helper.assertTrue(FleetMath.rates(fleet, registry).get(iron) > ironBefore, "tier 3 robots should boost iron");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void undertierRobotsMineSlowly(GameTestHelper helper) {
        Registry<Asteroid> registry = helper.getLevel().registryAccess().registryOrThrow(ModRegistries.ASTEROID);
        ResourceLocation diamond = StellarHarvest.id("diamond");
        int diamondTier = registry.get(diamond).tier();
        Fleet weak = new Fleet();
        weak.unlock(diamond);
        weak.addRobots(1, 64);
        weak.setAssigned(diamond, 1, 64);
        helper.assertTrue(weak.assigned(diamond, 1) == 64, "any robot tier can be assigned to any asteroid");
        Fleet matched = new Fleet();
        matched.unlock(diamond);
        matched.addRobots(diamondTier, 64);
        matched.setAssigned(diamond, diamondTier, 64);
        double weakRate = FleetMath.rates(weak, registry).get(diamond);
        double matchedRate = FleetMath.rates(matched, registry).get(diamond);
        helper.assertTrue(weakRate > 0, "under-tier robots should still mine");
        helper.assertTrue(weakRate * 100 < matchedRate, "under-tier robots should be far slower");
        // without free robots of their own tier left, auto-assign may still use higher asteroids
        Fleet spill = new Fleet();
        spill.unlock(diamond);
        spill.addRobots(1, 10);
        FleetMath.autoAssign(spill, registry, 1);
        helper.assertTrue(spill.assigned(diamond, 1) == 10, "auto-assign should use higher asteroids as a last resort");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void removedItemRefundsLaunchCharge(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.ORBITAL_LAUNCHER.get());
        OrbitalLauncherBlockEntity launcher = helper.getBlockEntity(MACHINE);
        launcher.setOwner(UUID.randomUUID(), "test");
        launcher.inventory().setStackInSlot(0, new ItemStack(ModItems.drone(1)));
        // less than the tier 1 launch cost (50k FE): the launcher charges but cannot launch
        launcher.energy().receiveEnergy(30_000, false);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(launcher.energy().getEnergyStored() == 0 && launcher.launchCharge() == 30_000,
                    "energy should have moved into the launch charge");
            launcher.inventory().setStackInSlot(0, ItemStack.EMPTY);
            helper.runAfterDelay(2, () -> {
                helper.assertTrue(launcher.energy().getEnergyStored() == 30_000 && launcher.launchCharge() == 0,
                        "charge should be refunded to the energy buffer");
                helper.succeed();
            });
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 120)
    public static void brokenReceiverKeepsBuffer(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        Fleet fleet = OrbitalData.get(helper.getLevel().getServer()).fleet(owner);
        fleet.addBeacons(StellarHarvest.id("iron"), 16);
        fleet.addRobots(3, 1000);
        fleet.setAssigned(StellarHarvest.id("iron"), 3, 1000);

        helper.setBlock(MACHINE, ModBlocks.ORBITAL_RECEIVER.get());
        OrbitalReceiverBlockEntity first = helper.getBlockEntity(MACHINE);
        first.setOwner(owner, "test");
        fleet.setReceiver(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(MACHINE)));
        first.energy().receiveEnergy(1_000_000, false);

        helper.runAfterDelay(25, () -> {
            long produced = fleet.buffer().count(Items.IRON_INGOT);
            helper.assertTrue(produced > 0, "first receiver produced nothing");
            helper.destroyBlock(MACHINE);
            helper.assertTrue(fleet.buffer().count(Items.IRON_INGOT) == produced, "buffer lost when the receiver broke");

            BlockPos second = MACHINE.east();
            helper.setBlock(second, ModBlocks.ORBITAL_RECEIVER.get());
            OrbitalReceiverBlockEntity replacement = helper.getBlockEntity(second);
            replacement.setOwner(owner, "test");
            fleet.setReceiver(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(second)));
            helper.succeedWhen(() -> helper.assertTrue(
                    replacement.output().extractItem(0, 64, true).is(Items.IRON_INGOT),
                    "new receiver should give access to the stored items"));
        });
    }

    @GameTest(template = EMPTY)
    public static void asteroidShapesAndColorsLoaded(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(ModRegistries.ASTEROID);
        Asteroid iron = registry.get(StellarHarvest.id("iron"));
        Asteroid zombie = registry.get(StellarHarvest.id("zombie"));
        helper.assertTrue(iron != null && iron.shape() == com.stellarharvest.asteroid.AsteroidShape.INGOT
                && iron.color() == 0xD8D8D8, "iron asteroid shape/color not loaded");
        helper.assertTrue(zombie != null && AsteroidResolver.isAvailable(zombie), "zombie asteroid should be available");
        helper.assertTrue(registry.size() > 100, "expected the Mystical Agriculture resource list, got " + registry.size());
        helper.succeed();
    }
}
