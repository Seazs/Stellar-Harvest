package com.stellarharvest.gametest;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.mojang.authlib.GameProfile;
import com.stellarharvest.advancement.FleetAdvancements;
import com.stellarharvest.advancement.FleetTrigger;
import com.stellarharvest.block.OwnedMachineBlock;
import com.stellarharvest.block.entity.TargetingArrayBlockEntity;
import com.stellarharvest.StellarHarvest;
import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.asteroid.AsteroidResolver;
import com.stellarharvest.block.entity.OrbitalLauncherBlockEntity;
import com.stellarharvest.block.entity.OrbitalReceiverBlockEntity;
import com.stellarharvest.orbit.AsteroidClass;
import com.stellarharvest.orbit.Fleet;
import com.stellarharvest.orbit.FleetMath;
import com.stellarharvest.datagen.ModAdvancementProvider;
import com.stellarharvest.orbit.OrbitalData;
import com.stellarharvest.orbit.Owners;
import com.stellarharvest.recipe.FluidBucketIngredient;
import com.stellarharvest.registry.ModBlocks;
import com.stellarharvest.registry.ModItems;
import com.stellarharvest.registry.ModRegistries;
import java.util.Map;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.items.ItemStackHandler;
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

    /** Every advancement the datagen writes is loaded by the server. */
    @GameTest(template = EMPTY)
    public static void advancementsLoaded(GameTestHelper helper) {
        for (String name : ModAdvancementProvider.NAMES) {
            helper.assertTrue(helper.getLevel().getServer().getAdvancements().get(StellarHarvest.id(name)) != null,
                    "advancement " + name + " missing");
        }
        helper.succeed();
    }

    /** The fleet criterion compares each optional threshold with the fleet's state. */
    @GameTest(template = EMPTY)
    public static void fleetCriterionMatchesFleetState(GameTestHelper helper) {
        Registry<Asteroid> registry = helper.getLevel().registryAccess().registryOrThrow(ModRegistries.ASTEROID);
        Fleet fleet = new Fleet();
        ResourceLocation stone = StellarHarvest.id("stone");
        fleet.addAsteroid(stone, AsteroidClass.STANDARD);
        fleet.addAsteroid(stone, AsteroidClass.RICH);
        fleet.addRobots(2, 10);
        fleet.setAssigned(stone, 2, 10);
        FleetTrigger.Stats stats = FleetTrigger.Stats.of(fleet, registry);
        helper.assertTrue(stats.robots() == 10 && stats.maxTier() == 2 && stats.asteroids() == 2 && stats.resources() == 1,
                "wrong fleet stats: " + stats);
        helper.assertTrue(stats.bestClass() == AsteroidClass.RICH.id() && stats.rate() > 0, "wrong best class or rate: " + stats);
        helper.assertTrue(stats.distinctClasses() == 2 && stats.legendary() == 0 && stats.maxResourceTier() == 1
                && stats.producing() == 1, "wrong class, tier or producing stats: " + stats);
        helper.assertTrue(Math.abs(stats.energy() - stats.rate() * FleetMath.energyPerItem(1)) < 1e-6,
                "energy should be the receiver's FE/s for the production: " + stats);
        helper.assertTrue(((FleetTrigger.Instance) FleetTrigger.robots(10).triggerInstance()).matches(stats), "10 robots");
        helper.assertFalse(((FleetTrigger.Instance) FleetTrigger.robots(11).triggerInstance()).matches(stats), "not 11 robots");
        helper.assertTrue(((FleetTrigger.Instance) FleetTrigger.asteroidClass(AsteroidClass.RICH).triggerInstance()).matches(stats),
                "a Rich asteroid was found");
        helper.assertFalse(((FleetTrigger.Instance) FleetTrigger.asteroidClass(AsteroidClass.MOTHERLODE).triggerInstance())
                .matches(stats), "no Motherlode was found");
        helper.assertFalse(((FleetTrigger.Instance) FleetTrigger.droneTier(3).triggerInstance()).matches(stats), "no tier 3 drone");
        helper.assertTrue(((FleetTrigger.Instance) FleetTrigger.rate(stats.rate()).triggerInstance()).matches(stats), "rate reached");
        helper.assertFalse(((FleetTrigger.Instance) FleetTrigger.distinctClasses(3).triggerInstance()).matches(stats),
                "only 2 classes found");
        helper.assertFalse(((FleetTrigger.Instance) FleetTrigger.resourceTier(2).triggerInstance()).matches(stats),
                "only a tier 1 resource");
        helper.assertTrue(((FleetTrigger.Instance) FleetTrigger.criterion(t -> {
            t.robots = 10L;
            t.producing = 1;
        }).triggerInstance()).matches(stats), "combined thresholds that all hold");
        helper.succeed();
    }

    /** Launching a drone, then checking the owner's fleet, grants "Liftoff". */
    @GameTest(template = EMPTY)
    public static void fleetCheckGrantsAdvancement(GameTestHelper helper) {
        // a player that is not logged in: the check is called directly instead of going through the player list
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "fleet-test"), ClientInformation.createDefault());
        AdvancementHolder liftoff = helper.getLevel().getServer().getAdvancements().get(StellarHarvest.id("first_drone"));
        helper.assertFalse(player.getAdvancements().getOrStartProgress(liftoff).isDone(), "already granted");
        helper.setBlock(MACHINE, ModBlocks.ORBITAL_LAUNCHER.get());
        OrbitalLauncherBlockEntity launcher = helper.getBlockEntity(MACHINE);
        launcher.setOwner(Owners.ownerOf(player), "test");
        launcher.energy().receiveEnergy(1_000_000, false);
        launcher.automationInventory().insertItem(0, new ItemStack(ModItems.drone(1)), false);
        launcher.serverTick(helper.getLevel());
        FleetAdvancements.check(player);
        helper.assertTrue(player.getAdvancements().getOrStartProgress(liftoff).isDone(), "Liftoff should be granted");
        AdvancementHolder swarm = helper.getLevel().getServer().getAdvancements().get(StellarHarvest.id("swarm"));
        helper.assertFalse(player.getAdvancements().getOrStartProgress(swarm).isDone(), "Swarm needs 1,000 drones");
        helper.succeed();
    }

    /** No rate cap: with energy fed fast enough, a whole stack of drones launches in a single tick. */
    @GameTest(template = EMPTY)
    public static void launcherLaunchesWholeStackInOneTick(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        helper.setBlock(MACHINE, ModBlocks.ORBITAL_LAUNCHER.get());
        OrbitalLauncherBlockEntity launcher = helper.getBlockEntity(MACHINE);
        launcher.setOwner(owner, "test");
        int fed = launcher.energy().receiveEnergy(50_000_000, false);
        helper.assertTrue(fed == 50_000_000, "the launcher should accept 50M FE in one go, got " + fed);
        launcher.automationInventory().insertItem(0, new ItemStack(ModItems.drone(1), 64), false);
        launcher.serverTick(helper.getLevel());
        Fleet fleet = OrbitalData.get(helper.getLevel().getServer()).fleet(owner);
        helper.assertTrue(fleet.robots(1) == 64, "64 drones should launch in one tick, got " + fleet.robots(1));
        helper.assertTrue(launcher.energy().getEnergyStored() == 50_000_000 - 64 * FleetMath.launchCost(1),
                "each drone should cost exactly its launch cost");
        helper.succeed();
    }

    /** The experience beacon takes any liquid experience bucket: the ingredient matches buckets of a fluid tag. */
    @GameTest(template = EMPTY)
    public static void fluidBucketIngredientMatchesTaggedBuckets(GameTestHelper helper) {
        FluidBucketIngredient water = new FluidBucketIngredient(Tags.Fluids.WATER);
        helper.assertTrue(water.test(new ItemStack(Items.WATER_BUCKET)), "a water bucket should match c:water");
        helper.assertFalse(water.test(new ItemStack(Items.BUCKET)), "an empty bucket must not match");
        helper.assertFalse(water.test(new ItemStack(Items.LAVA_BUCKET)), "a lava bucket must not match c:water");
        helper.assertTrue(water.getItems().anyMatch(stack -> stack.is(Items.WATER_BUCKET)), "JEI should list the water bucket");
        helper.assertTrue(water.toVanilla().test(new ItemStack(Items.WATER_BUCKET)), "the vanilla wrapper should match too");
        // the exact JSON shape the beacon recipes use must load
        JsonObject json = new JsonObject();
        json.addProperty("type", StellarHarvest.id("fluid_bucket").toString());
        json.addProperty("tag", "c:water");
        Ingredient parsed = Ingredient.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        helper.assertTrue(parsed.test(new ItemStack(Items.WATER_BUCKET)), "the recipe JSON should parse into the ingredient");
        helper.succeed();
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

    /** Stone is tier 1: one scan lasts 8 s (160 ticks), so two beacons only finish in time if scanned in parallel. */
    @GameTest(template = EMPTY, timeoutTicks = 240)
    public static void arrayScansInParallel(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        ResourceLocation stone = StellarHarvest.id("stone");
        helper.setBlock(MACHINE, ModBlocks.TARGETING_ARRAY.get());
        TargetingArrayBlockEntity array = helper.getBlockEntity(MACHINE);
        array.setOwner(owner, "test");
        array.energy().receiveEnergy(1_000_000, false);
        ItemStack beacon = ModItems.TARGETING_BEACON.get().forTarget(stone);
        array.automationInventory().insertItem(0, beacon.copy(), false);
        array.automationInventory().insertItem(1, beacon.copy(), false);
        Fleet fleet = OrbitalData.get(helper.getLevel().getServer()).fleet(owner);
        helper.runAfterDelay(20, () -> helper.assertBlockProperty(MACHINE, OwnedMachineBlock.ACTIVE, true));
        helper.succeedWhen(() -> {
            helper.assertTrue(fleet.asteroidCount(stone) == 2, "both beacons should be scanned");
            helper.assertTrue(fleet.asteroids(stone).get(0) != AsteroidClass.FRAGMENT, "first asteroid cannot be a Fragment");
            helper.assertTrue(array.inventory().getStackInSlot(0).isEmpty() && array.inventory().getStackInSlot(1).isEmpty(),
                    "beacons not consumed");
            helper.assertTrue(array.channel(0).lastClass() != null && array.channel(0).serial() == 1, "result not recorded");
        });
    }

    /** An array saved before scan channels (1 inventory slot) must load with 3 channels and keep its beacon. */
    @GameTest(template = EMPTY)
    public static void oldArrayLoadsWithChannels(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.TARGETING_ARRAY.get());
        TargetingArrayBlockEntity array = helper.getBlockEntity(MACHINE);
        var registries = helper.getLevel().registryAccess();
        ItemStackHandler oldInventory = new ItemStackHandler(1);
        oldInventory.setStackInSlot(0, ModItems.TARGETING_BEACON.get().forTarget(StellarHarvest.id("stone")));
        CompoundTag old = new CompoundTag();
        old.put("Inventory", oldInventory.serializeNBT(registries));
        old.putLong("Progress", 1_000);
        array.loadWithComponents(old, registries);
        helper.assertTrue(array.inventory().getSlots() == TargetingArrayBlockEntity.CHANNELS, "array should have 3 channels");
        helper.assertTrue(!array.inventory().getStackInSlot(0).isEmpty(), "the old beacon should be kept");
        array.serverTick(helper.getLevel());
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void arrayRefundsRemovedBeacon(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.TARGETING_ARRAY.get());
        TargetingArrayBlockEntity array = helper.getBlockEntity(MACHINE);
        array.setOwner(UUID.randomUUID(), "test");
        array.energy().receiveEnergy(100_000, false);
        array.inventory().setStackInSlot(0, ModItems.TARGETING_BEACON.get().forTarget(StellarHarvest.id("stone")));
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(array.energy().getEnergyStored() < 100_000, "the scan should draw energy as it goes");
            helper.assertTrue(array.channel(0).progress() > 0, "the scan should progress");
            array.inventory().setStackInSlot(0, ItemStack.EMPTY);
            helper.runAfterDelay(2, () -> {
                helper.assertTrue(array.energy().getEnergyStored() == 100_000, "removing the beacon should refund the energy");
                helper.succeed();
            });
        });
    }

    @GameTest(template = EMPTY)
    public static void asteroidClassRolls(GameTestHelper helper) {
        RandomSource random = RandomSource.create(42);
        int[] counts = new int[AsteroidClass.values().length];
        for (int i = 0; i < 20_000; i++) {
            helper.assertTrue(AsteroidClass.roll(random, true) != AsteroidClass.FRAGMENT, "first roll gave a Fragment");
            counts[AsteroidClass.roll(random, false).id()]++;
        }
        for (AsteroidClass c : AsteroidClass.values()) {
            helper.assertTrue(counts[c.id()] > 0, c + " never rolled");
        }
        double legendary = counts[AsteroidClass.LEGENDARY.id()] / 20_000.0;
        helper.assertTrue(legendary > 0.008 && legendary < 0.025, "Legendary chance off: " + legendary);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void dronesFillRichestAsteroidsFirst(GameTestHelper helper) {
        Registry<Asteroid> registry = helper.getLevel().registryAccess().registryOrThrow(ModRegistries.ASTEROID);
        ResourceLocation stone = StellarHarvest.id("stone");
        Asteroid asteroid = registry.get(stone);
        Fleet fleet = new Fleet();
        fleet.addAsteroid(stone, AsteroidClass.FRAGMENT);
        fleet.addAsteroid(stone, AsteroidClass.LEGENDARY);
        long fragment = AsteroidClass.FRAGMENT.capacity(), legendary = AsteroidClass.LEGENDARY.capacity();
        helper.assertTrue(fleet.capacity(stone) == fragment + legendary, "capacity should add up");
        double p = FleetMath.robotPower(asteroid.tier(), asteroid.tier());
        fleet.addRobots(asteroid.tier(), fragment + legendary);
        fleet.setAssigned(stone, asteroid.tier(), legendary);
        helper.assertTrue(Math.abs(FleetMath.power(fleet, stone, asteroid) - legendary * p * AsteroidClass.LEGENDARY.richness()) < 1e-6,
                "drones should go to the Legendary asteroid first");
        fleet.setAssigned(stone, asteroid.tier(), fragment + legendary);
        double expected = legendary * p * AsteroidClass.LEGENDARY.richness() + fragment * p * AsteroidClass.FRAGMENT.richness();
        helper.assertTrue(Math.abs(FleetMath.power(fleet, stone, asteroid) - expected) < 1e-6, "overflow should go to the Fragment");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void oldBeaconCountsBecomeStandardAsteroids(GameTestHelper helper) {
        ResourceLocation iron = StellarHarvest.id("iron");
        CompoundTag old = new CompoundTag();
        CompoundTag beacons = new CompoundTag();
        beacons.putInt(iron.toString(), 3);
        old.put("Beacons", beacons);
        Fleet fleet = Fleet.load(old);
        helper.assertTrue(fleet.asteroidCount(iron) == 3, "3 beacons should give 3 asteroids");
        helper.assertTrue(fleet.capacity(iron) == 3 * AsteroidClass.STANDARD.capacity(), "old asteroids should be Standard");
        fleet.addAsteroid(iron, AsteroidClass.MOTHERLODE);
        Fleet reloaded = Fleet.load(fleet.save());
        helper.assertTrue(reloaded.asteroids(iron).equals(fleet.asteroids(iron)), "classes should survive a save");
        helper.succeed();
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
        long perBeacon = AsteroidClass.STANDARD.capacity();
        fleet.unlock(iron);
        fleet.addRobots(1, perBeacon * 3);
        fleet.addRobots(2, 5);
        fleet.setAssigned(iron, 1, perBeacon * 3);
        helper.assertTrue(fleet.assignedOn(iron) == perBeacon, "assignment should stop at one beacon's capacity");
        fleet.setAssigned(iron, 2, 5);
        helper.assertTrue(fleet.assigned(iron, 2) == 0, "full asteroid should refuse more robots");
        fleet.addStandardAsteroids(iron, 1);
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
        fleet.addStandardAsteroids(StellarHarvest.id("iron"), 16);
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
        fleet.addStandardAsteroids(StellarHarvest.id("iron"), 16);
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
