package com.stellarharvest.gametest;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.mojang.authlib.GameProfile;
import com.stellarharvest.advancement.FleetAdvancements;
import com.stellarharvest.advancement.FleetTrigger;
import com.stellarharvest.block.OwnedMachineBlock;
import com.stellarharvest.block.FormedPartBlock;
import com.stellarharvest.block.TargetingArrayBlock;
import com.stellarharvest.block.TargetingRelayBlock;
import com.stellarharvest.block.FleetTerminalBlock;
import com.stellarharvest.block.entity.CaptureDishControllerBlockEntity;
import com.stellarharvest.block.entity.FleetTerminalBlockEntity;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import com.stellarharvest.block.entity.LaunchPadControllerBlockEntity;
import com.stellarharvest.block.entity.TargetingArrayBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.capabilities.Capabilities;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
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
    /** 9 x 12 x 9 of air, for the multiblocks. */
    private static final String LARGE = "large";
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

    /** The first launch plays the effects (sound + animation event) at once; the next ones wait for the cooldown. */
    @GameTest(template = EMPTY)
    public static void launchEffectsThrottled(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.ORBITAL_LAUNCHER.get());
        OrbitalLauncherBlockEntity launcher = helper.getBlockEntity(MACHINE);
        launcher.setOwner(UUID.randomUUID(), "test");
        launcher.energy().receiveEnergy(1_000_000, false);
        launcher.automationInventory().insertItem(0, new ItemStack(ModItems.drone(1)), false);
        long now = helper.getLevel().getGameTime();
        launcher.serverTick(helper.getLevel());
        helper.assertTrue(launcher.lastEffect() == now, "the first launch should play its effects");
        launcher.automationInventory().insertItem(0, new ItemStack(ModItems.drone(1)), false);
        helper.runAfterDelay(5, () -> {
            launcher.serverTick(helper.getLevel());
            helper.assertTrue(launcher.lastEffect() == now, "effects should wait for the cooldown");
            helper.succeed();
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
    @GameTest(template = LARGE, timeoutTicks = 240)
    public static void arrayScansInParallel(GameTestHelper helper) {
        BlockPos ARRAY = new BlockPos(4, 1, 4);
        UUID owner = UUID.randomUUID();
        ResourceLocation stone = StellarHarvest.id("stone");
        helper.setBlock(ARRAY, ModBlocks.TARGETING_ARRAY.get());
        // the array has one channel alone: heading a station, one relay on its west slot opens the second
        for (BlockPos cell : TargetingArrayBlockEntity.stationCells(helper.absolutePos(ARRAY), Direction.NORTH)) {
            helper.getLevel().setBlockAndUpdate(cell, ModBlocks.MACHINE_CASING.get().defaultBlockState());
        }
        helper.setBlock(new BlockPos(1, 1, 4), ModBlocks.DISH_MAST.get());
        helper.setBlock(new BlockPos(1, 2, 4), ModBlocks.DISH_MAST.get());
        helper.setBlock(new BlockPos(1, 3, 4), ModBlocks.TARGETING_RELAY.get());
        TargetingArrayBlockEntity array = helper.getBlockEntity(ARRAY);
        array.refreshRelays(helper.getLevel());
        array.setOwner(owner, "test");
        array.energy().receiveEnergy(1_000_000, false);
        ItemStack beacon = ModItems.TARGETING_BEACON.get().forTarget(stone);
        array.automationInventory().insertItem(0, beacon.copy(), false);
        array.automationInventory().insertItem(1, beacon.copy(), false);
        Fleet fleet = OrbitalData.get(helper.getLevel().getServer()).fleet(owner);
        helper.runAfterDelay(20, () -> helper.assertBlockProperty(ARRAY, OwnedMachineBlock.ACTIVE, true));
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
        // coal is tier 2: within the single-block receiver's reach
        fleet.addStandardAsteroids(StellarHarvest.id("coal"), 16);
        fleet.addRobots(3, 1000);
        fleet.setAssigned(StellarHarvest.id("coal"), 3, 1000);

        helper.setBlock(MACHINE, ModBlocks.ORBITAL_RECEIVER.get());
        OrbitalReceiverBlockEntity receiver = helper.getBlockEntity(MACHINE);
        receiver.setOwner(owner, "test");
        fleet.setReceiver(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(MACHINE)));
        receiver.energy().receiveEnergy(1_000_000, false);

        helper.succeedWhen(() -> {
            helper.assertTrue(receiver.isActive(), "receiver should be active");
            ItemStack out = receiver.output().extractItem(0, 64, true);
            helper.assertTrue(out.is(Items.COAL) && !out.isEmpty(), "no coal produced");
            helper.assertTrue(receiver.energy().getEnergyStored() < 1_000_000, "no energy consumed");
        });
    }

    /** The single-block receiver turns away tier 3+ production (iron is tier 3): that needs a capture dish. */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    public static void singleReceiverStopsAtTier2(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        Fleet fleet = OrbitalData.get(helper.getLevel().getServer()).fleet(owner);
        fleet.addStandardAsteroids(StellarHarvest.id("iron"), 16);
        fleet.addRobots(3, 1000);
        fleet.setAssigned(StellarHarvest.id("iron"), 3, 1000);
        helper.setBlock(MACHINE, ModBlocks.ORBITAL_RECEIVER.get());
        OrbitalReceiverBlockEntity receiver = helper.getBlockEntity(MACHINE);
        receiver.setOwner(owner, "test");
        fleet.setReceiver(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(MACHINE)));
        receiver.energy().receiveEnergy(1_000_000, false);
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(receiver.blockedTier() == 3, "tier 3 should be turned away");
            helper.assertTrue(receiver.lastRates().isEmpty(), "no rate should be kept");
            helper.assertTrue(receiver.output().extractItem(0, 64, true).isEmpty(), "no iron should arrive");
            helper.assertTrue(receiver.energy().getEnergyStored() == 1_000_000, "no energy should be spent");
            helper.succeed();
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
        fleet.addStandardAsteroids(StellarHarvest.id("coal"), 16);
        fleet.addRobots(3, 1000);
        fleet.setAssigned(StellarHarvest.id("coal"), 3, 1000);

        helper.setBlock(MACHINE, ModBlocks.ORBITAL_RECEIVER.get());
        OrbitalReceiverBlockEntity first = helper.getBlockEntity(MACHINE);
        first.setOwner(owner, "test");
        fleet.setReceiver(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(MACHINE)));
        first.energy().receiveEnergy(1_000_000, false);

        helper.runAfterDelay(25, () -> {
            long produced = fleet.buffer().count(Items.COAL);
            helper.assertTrue(produced > 0, "first receiver produced nothing");
            helper.destroyBlock(MACHINE);
            helper.assertTrue(fleet.buffer().count(Items.COAL) == produced, "buffer lost when the receiver broke");

            BlockPos second = MACHINE.east();
            helper.setBlock(second, ModBlocks.ORBITAL_RECEIVER.get());
            OrbitalReceiverBlockEntity replacement = helper.getBlockEntity(second);
            replacement.setOwner(owner, "test");
            fleet.setReceiver(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(second)));
            helper.succeedWhen(() -> helper.assertTrue(
                    replacement.output().extractItem(0, 64, true).is(Items.COAL),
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
    // ---- multiblocks

    /**
     * Builds a launch complex whose controller sits at (4, 1, 0) facing north: pad x 1..7, z 0..6 around (4, 1, 3),
     * launch table at y 2..3 (well at (4, 3, 3)), water tower (7 casings, tall enough for tier 6) on the (7, z 0)
     * corner, ports on the edge. No service tower.
     */
    private static LaunchPadControllerBlockEntity buildPad(GameTestHelper helper) {
        BlockPos controller = new BlockPos(4, 1, 0);
        helper.setBlock(controller, ModBlocks.LAUNCH_PAD_CONTROLLER.get().defaultBlockState()
                .setValue(OwnedMachineBlock.FACING, Direction.NORTH));
        for (int x = 1; x <= 7; x++) {
            for (int z = 0; z <= 6; z++) {
                BlockPos p = new BlockPos(x, 1, z);
                if (!p.equals(controller)) helper.setBlock(p, (x + z) % 2 == 0 ? ModBlocks.LAUNCH_PLATE.get() : ModBlocks.LAUNCH_PLATE_HAZARD.get());
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 && dz != 0) helper.setBlock(new BlockPos(4 + dx, 2, 3 + dz), ModBlocks.MACHINE_CASING.get());
                helper.setBlock(new BlockPos(4 + dx, 3, 3 + dz), ModBlocks.LAUNCH_PLATE_HAZARD.get());
            }
        }
        helper.setBlock(PAD_WELL, ModBlocks.LAUNCH_WELL.get());
        for (int y = 2; y <= 8; y++) helper.setBlock(new BlockPos(7, y, 0), ModBlocks.MACHINE_CASING.get());
        helper.setBlock(PAD_TANK, ModBlocks.DELUGE_TANK.get());
        helper.setBlock(new BlockPos(7, 1, 1), ModBlocks.ENERGY_PORT.get());
        helper.setBlock(new BlockPos(1, 1, 3), ModBlocks.ITEM_PORT.get());
        return helper.getBlockEntity(controller);
    }

    private static final BlockPos PAD_WELL = new BlockPos(4, 3, 3), PAD_TANK = new BlockPos(7, 9, 0);

    /** Service tower on the x 1..2, z 5..6 corner: four columns of {@code floors} segments, capped or not. */
    private static void tower(GameTestHelper helper, int material, int floors, boolean cap) {
        for (int x = 1; x <= 2; x++) {
            for (int z = 5; z <= 6; z++) {
                for (int y = 2; y <= 11; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                for (int i = 0; i < floors; i++) helper.setBlock(new BlockPos(x, 2 + i, z), ModBlocks.SERVICE_TOWERS.get(material - 2).get());
                if (cap) helper.setBlock(new BlockPos(x, 2 + floors, z), ModBlocks.SERVICE_TOWER_CAP.get());
            }
        }
    }

    /** The pad forms with plates, a well and edge ports; its tower sets the tier (material, floors - 1, cap needed). */
    @GameTest(template = LARGE)
    public static void launchPadTierFollowsTower(GameTestHelper helper) {
        LaunchPadControllerBlockEntity pad = buildPad(helper);
        pad.recheck(helper.getLevel());
        helper.assertTrue(pad.isFormed(), "the pad should be formed");
        // clients get the well's position for the launch animation
        CompoundTag sync = pad.getUpdateTag(helper.getLevel().registryAccess());
        helper.assertTrue(sync.contains("Well") && BlockPos.of(sync.getLong("Well")).equals(helper.absolutePos(PAD_WELL)),
                "the update tag should carry the launch well");
        helper.assertTrue(sync.contains("Tank") && BlockPos.of(sync.getLong("Tank")).equals(helper.absolutePos(PAD_TANK)),
                "the update tag should carry the deluge tank");
        // the deluge tank hides behind the drawn water tower and keeps a full collision box
        helper.assertBlockProperty(PAD_TANK, FormedPartBlock.FORMED, true);
        helper.assertTrue(collision(helper, PAD_TANK).equals(Shapes.block()), "the tank stays solid");
        helper.assertTrue(pad.maxTier() == 1, "no tower: tier 1, got " + pad.maxTier());
        helper.assertTrue(pad.shape().ports().size() == 2, "both ports should be found");
        tower(helper, 2, 3, true);
        pad.recheck(helper.getLevel());
        helper.assertTrue(pad.maxTier() == 2, "iron, 3 floors: tier 2, got " + pad.maxTier());
        helper.assertTrue(helper.absolutePos(new BlockPos(2, 2, 5)).equals(pad.shape().tower()),
                "the tower position is its column nearest the table");
        helper.setBlock(new BlockPos(1, 4, 6), ModBlocks.SERVICE_TOWERS.get(1).get());
        pad.recheck(helper.getLevel());
        helper.assertTrue(pad.isFormed() && pad.maxTier() == 1, "a mixed column breaks the tower, got " + pad.maxTier());
        tower(helper, 3, 3, true);
        pad.recheck(helper.getLevel());
        helper.assertTrue(pad.maxTier() == 2, "diamond, 3 floors: still tier 2, got " + pad.maxTier());
        tower(helper, 6, 7, true);
        pad.recheck(helper.getLevel());
        helper.assertTrue(pad.maxTier() == 6, "unobtainium, 7 floors: tier 6, got " + pad.maxTier());
        // the water tower must keep up: 4 casings cap the tier at 3
        helper.setBlock(new BlockPos(7, 6, 0), ModBlocks.DELUGE_TANK.get());
        for (int y = 7; y <= 9; y++) helper.setBlock(new BlockPos(7, y, 0), Blocks.AIR);
        pad.recheck(helper.getLevel());
        helper.assertTrue(pad.maxTier() == 3, "a 4-casing water tower caps at tier 3, got " + pad.maxTier());
        helper.setBlock(new BlockPos(7, 6, 0), ModBlocks.MACHINE_CASING.get());
        helper.setBlock(new BlockPos(7, 7, 0), ModBlocks.MACHINE_CASING.get());
        helper.setBlock(new BlockPos(7, 8, 0), ModBlocks.MACHINE_CASING.get());
        helper.setBlock(PAD_TANK, ModBlocks.DELUGE_TANK.get());
        pad.recheck(helper.getLevel());
        helper.assertTrue(pad.maxTier() == 6, "water tower restored: tier 6, got " + pad.maxTier());
        tower(helper, 6, 7, false);
        pad.recheck(helper.getLevel());
        helper.assertTrue(pad.maxTier() == 1, "no cap: tier 1, got " + pad.maxTier());
        // the flame trenches must stay open
        helper.setBlock(new BlockPos(4, 2, 2), ModBlocks.MACHINE_CASING.get());
        pad.recheck(helper.getLevel());
        helper.assertFalse(pad.isFormed(), "a blocked trench breaks the complex");
        helper.setBlock(new BlockPos(4, 2, 2), Blocks.AIR);
        // no water tower, no complex; the tank shows again
        helper.setBlock(new BlockPos(7, 3, 0), Blocks.AIR);
        pad.recheck(helper.getLevel());
        helper.assertFalse(pad.isFormed(), "without its water tower the complex must not form");
        helper.assertBlockProperty(PAD_TANK, FormedPartBlock.FORMED, false);
        helper.setBlock(new BlockPos(7, 3, 0), ModBlocks.MACHINE_CASING.get());
        pad.recheck(helper.getLevel());
        helper.assertTrue(pad.isFormed(), "the water tower is back");
        helper.setBlock(PAD_WELL, ModBlocks.LAUNCH_PLATE.get());
        pad.recheck(helper.getLevel());
        helper.assertFalse(pad.isFormed(), "without its well the pad must not form");
        helper.succeed();
    }

    /** Ports forward the controller's capabilities only while the structure is formed. */
    @GameTest(template = LARGE)
    public static void launchPadPortsForwardCapabilities(GameTestHelper helper) {
        LaunchPadControllerBlockEntity pad = buildPad(helper);
        pad.recheck(helper.getLevel());
        var energy = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(new BlockPos(7, 1, 1)), null);
        helper.assertTrue(energy != null && energy.receiveEnergy(1000, false) == 1000, "the energy port should feed the controller");
        helper.assertTrue(pad.energy().getEnergyStored() == 1000, "the controller should hold the energy");
        var items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(new BlockPos(1, 1, 3)), null);
        helper.assertTrue(items != null && items.insertItem(0, new ItemStack(ModItems.drone(1)), false).isEmpty(),
                "the item port should take drones");
        helper.setBlock(PAD_WELL, Blocks.AIR);
        pad.recheck(helper.getLevel());
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK,
                helper.absolutePos(new BlockPos(7, 1, 1)), null) == null, "an unformed pad's port exposes nothing");
        helper.succeed();
    }

    /** A pad only launches drones up to its tower tier; the single-block launcher stops at tier 2. */
    @GameTest(template = LARGE)
    public static void launchersRespectTheirMaxTier(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        LaunchPadControllerBlockEntity pad = buildPad(helper);
        tower(helper, 2, 3, true);
        pad.setOwner(owner, "test");
        pad.energy().receiveEnergy(50_000_000, false);
        pad.automationInventory().insertItem(0, new ItemStack(ModItems.drone(3)), false);
        pad.serverTick(helper.getLevel());
        helper.assertTrue(pad.status() == OrbitalLauncherBlockEntity.STATUS_TIER_TOO_HIGH, "a T3 drone needs a T3 tower");
        pad.inventory().setStackInSlot(0, new ItemStack(ModItems.drone(2)));
        pad.serverTick(helper.getLevel());
        Fleet fleet = OrbitalData.get(helper.getLevel().getServer()).fleet(owner);
        helper.assertTrue(fleet.robots(2) == 1, "the T2 drone should launch from an iron tower");

        BlockPos single = new BlockPos(8, 1, 8);
        helper.setBlock(single, ModBlocks.ORBITAL_LAUNCHER.get());
        OrbitalLauncherBlockEntity launcher = helper.getBlockEntity(single);
        launcher.setOwner(owner, "test");
        launcher.energy().receiveEnergy(50_000_000, false);
        launcher.automationInventory().insertItem(0, new ItemStack(ModItems.drone(3)), false);
        launcher.serverTick(helper.getLevel());
        helper.assertTrue(launcher.status() == OrbitalLauncherBlockEntity.STATUS_TIER_TOO_HIGH,
                "the single-block launcher should refuse T3 drones");
        helper.succeed();
    }

    /** Capture dish: base 3x3x2 with the controller in a side, stepped 5x5 dish, mast and focus. */
    @GameTest(template = LARGE)
    public static void captureDishForms(GameTestHelper helper) {
        BlockPos controller = new BlockPos(4, 2, 2);
        for (int y = 1; y <= 2; y++) {
            for (int x = 3; x <= 5; x++) {
                for (int z = 2; z <= 4; z++) helper.setBlock(new BlockPos(x, y, z), ModBlocks.MACHINE_CASING.get());
            }
        }
        helper.setBlock(controller, ModBlocks.CAPTURE_DISH_CONTROLLER.get().defaultBlockState()
                .setValue(OwnedMachineBlock.FACING, Direction.NORTH));
        helper.setBlock(new BlockPos(5, 1, 3), ModBlocks.ITEM_PORT.get());
        helper.setBlock(new BlockPos(3, 1, 3), ModBlocks.ENERGY_PORT.get());
        CaptureDishControllerBlockEntity dish = helper.getBlockEntity(controller);
        dish.recheck(helper.getLevel());
        helper.assertFalse(dish.shape().formed(), "no dish yet");
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int ring = Math.max(Math.abs(dx), Math.abs(dz));
                helper.setBlock(new BlockPos(4 + dx, 3 + ring, 3 + dz), ModBlocks.DISH_PANEL.get());
            }
        }
        helper.setBlock(new BlockPos(4, 4, 3), ModBlocks.DISH_MAST.get());
        helper.setBlock(new BlockPos(4, 5, 3), ModBlocks.DISH_MAST.get());
        helper.setBlock(new BlockPos(4, 6, 3), ModBlocks.DISH_FOCUS.get());
        dish.recheck(helper.getLevel());
        helper.assertTrue(dish.shape().formed(), "the dish should be formed");
        helper.assertTrue(dish.shape().ports().size() == 2, "both ports should be found");
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                helper.absolutePos(new BlockPos(5, 1, 3)), null) != null, "the item port should expose the buffer");
        // formed: the dish blocks hide behind the smooth render; broken: they show again
        helper.assertBlockProperty(new BlockPos(2, 5, 1), FormedPartBlock.FORMED, true);
        helper.assertBlockProperty(new BlockPos(4, 5, 3), FormedPartBlock.FORMED, true);
        // formed shapes: the yoke's foot (center panel) and masts stay solid, the swept panels and focus go empty
        helper.assertTrue(collision(helper, new BlockPos(4, 3, 3)).equals(Shapes.block()), "the center panel stays solid");
        helper.assertTrue(collision(helper, new BlockPos(4, 4, 3)).equals(Shapes.block()), "the masts stay solid");
        helper.assertTrue(collision(helper, new BlockPos(2, 5, 1)).isEmpty(), "outer panels lose their collision");
        helper.assertTrue(collision(helper, new BlockPos(4, 6, 3)).isEmpty(), "the focus loses its collision");
        helper.setBlock(new BlockPos(4, 6, 3), Blocks.AIR);
        dish.recheck(helper.getLevel());
        helper.assertFalse(dish.shape().formed(), "no focus, no dish");
        helper.assertBlockProperty(new BlockPos(2, 5, 1), FormedPartBlock.FORMED, false);
        helper.assertBlockProperty(new BlockPos(4, 4, 3), FormedPartBlock.FORMED, false);
        helper.assertFalse(collision(helper, new BlockPos(2, 5, 1)).isEmpty(), "unformed panels are solid again");
        helper.succeed();
    }

    private static VoxelShape collision(GameTestHelper helper, BlockPos rel) {
        BlockPos pos = helper.absolutePos(rel);
        return helper.getLevel().getBlockState(pos).getCollisionShape(helper.getLevel(), pos);
    }

    /**
     * The array alone has 1 channel. Heading a 3x3x2 casing station, each relay on one of its 5 slots (on two Dish
     * Masts, under the sky) adds one and is drawn by the array (FORMED); anything missing drops channels back.
     */
    @GameTest(template = LARGE)
    public static void relaysAddScanChannels(GameTestHelper helper) {
        BlockPos at = new BlockPos(4, 1, 2);
        helper.setBlock(at, ModBlocks.TARGETING_ARRAY.get().defaultBlockState().setValue(OwnedMachineBlock.FACING, Direction.NORTH));
        TargetingArrayBlockEntity array = helper.getBlockEntity(at);
        array.refreshRelays(helper.getLevel());
        helper.assertTrue(array.activeChannels() == 1, "1 channel without relays, got " + array.activeChannels());
        ItemStack beacon = ModItems.TARGETING_BEACON.get().forTarget(StellarHarvest.id("stone"));
        helper.assertFalse(array.inventory().isItemValid(1, beacon), "channel 2 is locked without a relay");
        // relays on their poles, but no station yet
        List<BlockPos> slots = TargetingArrayBlockEntity.relaySlots(helper.absolutePos(at), Direction.NORTH);
        helper.assertTrue(slots.contains(helper.absolutePos(new BlockPos(4, 3, 7))), "the back middle should be a slot");
        helper.assertTrue(slots.contains(helper.absolutePos(new BlockPos(1, 3, 2))), "the sides should be slots");
        for (BlockPos slot : slots) {
            helper.getLevel().setBlockAndUpdate(slot.below(2), ModBlocks.DISH_MAST.get().defaultBlockState());
            helper.getLevel().setBlockAndUpdate(slot.below(), ModBlocks.DISH_MAST.get().defaultBlockState());
            helper.getLevel().setBlockAndUpdate(slot, ModBlocks.TARGETING_RELAY.get().defaultBlockState());
        }
        array.refreshRelays(helper.getLevel());
        helper.assertTrue(array.activeChannels() == 1, "relays need the station, got " + array.activeChannels());
        for (BlockPos cell : TargetingArrayBlockEntity.stationCells(helper.absolutePos(at), Direction.NORTH)) {
            helper.getLevel().setBlockAndUpdate(cell, ModBlocks.MACHINE_CASING.get().defaultBlockState());
        }
        array.refreshRelays(helper.getLevel());
        helper.assertTrue(array.isStation(), "the station should be complete");
        helper.assertTrue(array.activeChannels() == 6, "5 relays give 6 channels, got " + array.activeChannels());
        helper.assertTrue(array.inventory().isItemValid(5, beacon), "channel 6 is open with 5 relays");
        helper.assertTrue(helper.getLevel().getBlockState(slots.get(0)).getValue(TargetingRelayBlock.FORMED), "counted relays are drawn by the array");
        helper.assertBlockProperty(at, TargetingArrayBlock.STATION, true);
        // ports may replace casings of the lower layer and feed the array
        helper.setBlock(new BlockPos(3, 1, 3), ModBlocks.ENERGY_PORT.get());
        helper.setBlock(new BlockPos(5, 1, 4), ModBlocks.ITEM_PORT.get());
        array.refreshRelays(helper.getLevel());
        helper.assertTrue(array.isStation() && array.ports().size() == 2, "both ports should be part of the station");
        var energy = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(new BlockPos(3, 1, 3)), null);
        helper.assertTrue(energy != null && energy.receiveEnergy(1000, false) == 1000 && array.energy().getEnergyStored() == 1000,
                "the energy port should feed the array");
        var items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(new BlockPos(5, 1, 4)), null);
        helper.assertTrue(items != null && items.insertItem(0, beacon.copy(), false).isEmpty(), "the item port should take beacons");
        helper.setBlock(new BlockPos(4, 2, 3), ModBlocks.ITEM_PORT.get());
        array.refreshRelays(helper.getLevel());
        helper.assertFalse(array.isStation(), "ports only fit in the lower layer");
        helper.setBlock(new BlockPos(4, 2, 3), ModBlocks.MACHINE_CASING.get());
        array.refreshRelays(helper.getLevel());
        // a relay without its full pole stops counting and shows its own model again
        helper.getLevel().setBlockAndUpdate(slots.get(2).below(2), Blocks.AIR.defaultBlockState());
        array.refreshRelays(helper.getLevel());
        helper.assertTrue(array.activeChannels() == 5, "4 relays: 5 channels, got " + array.activeChannels());
        helper.assertFalse(helper.getLevel().getBlockState(slots.get(2)).getValue(TargetingRelayBlock.FORMED), "the lost relay is unformed");
        // a missing casing breaks the station
        helper.setBlock(new BlockPos(4, 2, 4), Blocks.AIR);
        array.refreshRelays(helper.getLevel());
        helper.assertTrue(array.activeChannels() == 1 && !array.isStation(), "no station, no relays, got " + array.activeChannels());
        helper.assertFalse(helper.getLevel().getBlockState(slots.get(0)).getValue(TargetingRelayBlock.FORMED), "relays are released");
        helper.assertBlockProperty(at, TargetingArrayBlock.STATION, false);
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK,
                helper.absolutePos(new BlockPos(3, 1, 3)), null) == null, "a broken station's port exposes nothing");
        // breaking the array releases its relays too
        helper.setBlock(new BlockPos(4, 2, 4), ModBlocks.MACHINE_CASING.get());
        array.refreshRelays(helper.getLevel());
        helper.assertTrue(helper.getLevel().getBlockState(slots.get(0)).getValue(TargetingRelayBlock.FORMED), "counted again");
        helper.setBlock(at, Blocks.AIR);
        helper.assertFalse(helper.getLevel().getBlockState(slots.get(0)).getValue(TargetingRelayBlock.FORMED),
                "a broken array releases its relays");
        helper.succeed();
    }

    /** With GuideME installed, book + Targeting Core crafts the Stellar Harvest guide. */
    @GameTest(template = EMPTY)
    public static void guideRecipeLoadsWithGuideMe(GameTestHelper helper) {
        var recipe = helper.getLevel().getRecipeManager().byKey(StellarHarvest.id("guide"));
        helper.assertTrue(recipe.isPresent() == ModList.get().isLoaded("guideme"),
                "the guide recipe must load exactly when GuideME is installed");
        recipe.ifPresent(holder -> helper.assertTrue(BuiltInRegistries.ITEM.getKey(
                        holder.value().getResultItem(helper.getLevel().registryAccess()).getItem())
                .equals(ResourceLocation.fromNamespaceAndPath("guideme", "guide")), "the recipe should give the guide"));
        helper.succeed();
    }
    /** The console is two blocks: the lower half holds the fleet summary, breaking the screen removes both. */
    @GameTest(template = LARGE)
    public static void terminalConsoleHalvesAndSummary(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        BlockPos lower = new BlockPos(4, 1, 4);
        var state = ModBlocks.FLEET_TERMINAL.get().defaultBlockState().setValue(OwnedMachineBlock.FACING, Direction.NORTH);
        helper.setBlock(lower, state.setValue(FleetTerminalBlock.HALF, DoubleBlockHalf.LOWER));
        helper.setBlock(lower.above(), state.setValue(FleetTerminalBlock.HALF, DoubleBlockHalf.UPPER));
        FleetTerminalBlockEntity terminal = helper.getBlockEntity(lower);
        helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(lower.above())) == null,
                "only the lower half holds the block entity");
        terminal.setOwner(owner, "test");
        terminal.sample(helper.getLevel());
        helper.assertFalse(terminal.hasReceiver(), "no receiver yet");
        Fleet fleet = OrbitalData.get(helper.getLevel().getServer()).fleet(owner);
        fleet.setReceiver(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(new BlockPos(0, 1, 0))));
        terminal.sample(helper.getLevel());
        helper.assertTrue(terminal.hasReceiver(), "the summary should see the receiver");
        helper.assertTrue(terminal.robots() == 0 && terminal.rate() == 0, "an empty fleet produces nothing");
        helper.getLevel().destroyBlock(helper.absolutePos(lower.above()), false);
        helper.assertBlockNotPresent(ModBlocks.FLEET_TERMINAL.get(), lower);
        helper.succeed();
    }
}
