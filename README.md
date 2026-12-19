<p align="center"><img src="docs/publishing/logo.png" width="160" alt="Stellar Harvest logo"></p>

# Stellar Harvest

[![Build](https://github.com/Seazs/Stellar-Harvest/actions/workflows/build.yml/badge.svg)](https://github.com/Seazs/Stellar-Harvest/actions/workflows/build.yml)
![Minecraft 1.21.1](https://img.shields.io/badge/Minecraft-1.21.1-62B47A)
![NeoForge 21.1.x](https://img.shields.io/badge/NeoForge-21.1.x-E68C37)
![Java 21](https://img.shields.io/badge/Java-21-5382A1)
![License](https://img.shields.io/badge/license-All%20Rights%20Reserved-lightgrey)

**Mine the asteroid belt for resources.** Stellar Harvest is a late-game resource generation mod for
NeoForge. You lock onto asteroids with targeting beacons and send fleets of permanent mining drones into
orbit. The ores they mine arrive at an orbital receiver on the ground. Small fleets are cheap but slow.
Huge fleets of high-tier drones can outproduce anything else in a modpack, if your power grid can keep up.

Built for **All The Mods 10** and works with any 1.21.1 NeoForge pack: every resource is resolved through
common `c:` tags, and asteroids for mods you don't have are hidden.

> Status: early development (0.1.x). Textures are placeholders, and balance values may still change between
> versions.

---

## Features

- **~155 asteroids**, one per resource, with the same tiers as Mystical Agriculture's seeds: vanilla ores,
  modded metals and gems, mob drops, MA essences, and Allthemodium, Vibranium and Unobtainium.
- **6 drone tiers**, from Iron to Unobtainium. Each tier is 4× stronger than the last. Any drone can mine any
  asteroid, but drones below the asteroid's tier are heavily penalized.
- **Asteroid scanning**: the Targeting Array scans up to 6 beacons at once (with relays) on a telescope screen. Each beacon
  finds one asteroid of a random class, from a small Fragment (32 drones, ×0.5) to a Legendary find (192 drones,
  ×10). Grow your asteroids and your drones together.
- **Multiblocks**: a **launch complex** whose service tower (iron, diamond, netherite, allthemodium, unobtainium) unlocks drone tiers 3 to 6,
  a **capture dish** that receives at half the energy cost, and a **targeting station** whose relay dishes take
  the Targeting Array from 1 to 6 scan channels.
- **One receiver for your whole fleet**: production lands in one block, ready for pipes, AE2 or Refined
  Storage. The buffer is kept in orbit, so breaking the receiver loses nothing.
- **Fleet terminal**: assign drones to asteroids per tier, auto-balance them, and see live throughput. Search,
  filter by tier and sort by name or production; totals in items/s and FE/s.
- **39 advancements** that guide you from the first targeting core to 100,000 drones and 100,000 items/s.
- **Powered by FE**: launches and deliveries consume Forge Energy, which makes big fleets a real power sink.
- **Fully automatable**: the launcher, array and receiver take FE and items from any side (pipes, AE2, RS).
- **Packmaker friendly**: asteroids are a datapack registry, recipes are plain JSON (KubeJS-ready) and every
  balance value is in the server config.
- **In-game guide** (with GuideME): book + Targeting Core, with 3D views of every multiblock.
- **JEI & Jade integration**: info pages for every block, drone and beacon, and tooltips showing launch progress,
  receiver state and production.

## Getting started

1. **Craft a Targeting Core** from a compass, glass and redstone. Almost everything uses it.
2. **Build the four machines**:

   | Block | Role |
   |---|---|
   | **Targeting Array** | Scans targeting beacons (1 at a time, up to 6 with relays). Each beacon finds one asteroid of a random class; the first one unlocks the resource. |
   | **Orbital Launcher** | Launches mining drones (tiers 1-2) into your orbital fleet. Tiers 3-6 need a launch complex. |
   | **Orbital Receiver** | Receives everything your fleet mines and pushes it into adjacent inventories. Uses FE per item. |
   | **Fleet Terminal** | A standing console (2 blocks tall) whose screen shows your fleet's rate live; opens the fleet overview to assign drones to asteroids. |

3. **Craft a targeting beacon** for the resource you want: 4 storage blocks of that resource, 4 tier
   materials and a Targeting Core. Feed the beacon and FE to the Targeting Array.
4. **Craft mining drones**: tier 1 uses iron, thrusters and a Targeting Core. Each higher tier wraps the
   previous drone in the next tier's material. Feed them and FE to the Orbital Launcher.
5. **Assign drones** in the Fleet Terminal. Click **+/−** to add or remove drones (Shift ×10, Ctrl ×100,
   right-click for all or none), or press **Auto**.
6. **Power the receiver** and pipe its output wherever you want.

Then grow into the multiblocks (see the in-game guide or JEI's info pages):

- **Launch complex**: a 7×7 pad with a Launch Pad Controller in the middle of one edge and Energy / Item Ports
  on the edge; a 3×3 launch table two blocks high in the middle (Machine Casing corners, open flame trenches,
  Launch Well on top); a water tower (Machine Casing column + Deluge Tank) on a corner. A 2×2 service tower on
  another corner (one material, each column topped by a cap) sets the max drone tier: iron T2 (3 floors),
  diamond T3 (4), netherite T4 (5), allthemodium T5 (6), unobtainium T6 (7); the water tower needs as many
  casings as the tower has floors. Each launch raises a 5-block rocket
  out of the well, lights it on the table and sends it up.
- **Capture dish**: a 3×3×2 base of Machine Casing with the controller and ports, a stepped 5×5 dish, two masts
  and a focus under the open sky. Half the FE per item of the Orbital Receiver. Once formed, it turns into a
  tilted radio-telescope dish.
- **Targeting station**: the Targeting Array has 1 scan channel alone. Built into the front of a 3×3×2 Machine
  Casing station (Energy / Item Ports allowed in its lower layer), each relay on one of its 5 slots (a horseshoe around the station, on two Dish Masts, under the
  sky) adds one, up to 6. The relays turn into dishes that slew together while scanning; the hologram moves to
  the roof.

Your fleet is tied to you, not to a block: you can move, break or rebuild any machine without losing
progress. Only one receiver is active per player: the last one you placed, or the one you sneak-use.

## Progression

| Tier | Drone material | Example resources | Launch / install cost | Capture dish cost per item |
|---|---|---|---|---|
| 1 (Inferium) | Iron | stone, dirt, wood, ice, deepslate, inferium, elemental essences | 50 k FE | 100 FE |
| 2 (Prudentium) | Gold | coal, aluminum, amethyst, slime, netherrack, animals, nature, dye | 200 k FE | 250 FE |
| 3 (Tertium) | Diamond | iron, copper, tin, lead, silver, redstone, certus quartz, prosperity, zombie | 800 k FE | 625 FE |
| 4 (Imperium) | Netherite | gold, lapis, osmium, nickel, steel, fluorite, blaze, enderman, experience | 3.2 M FE | 1.6 k FE |
| 5 (Supremium) | Allthemodium | diamond, emerald, netherite, platinum, iridium, wither skeleton | 12.8 M FE | 3.9 k FE |
| 6 (Insanium + ATM) | Unobtainium + Nether Star | nether star, dragon egg, neutronium, allthemodium, vibranium, unobtainium | 51.2 M FE | 9.8 k FE |

The single-block Orbital Receiver pays twice that and only takes in tier 1 and 2 resources; tier 3 and above
(iron included) need the capture dish.

Resource tiers follow Mystical Agriculture exactly (see
[docs/reference/mystical_agriculture_tiers.md](docs/reference/mystical_agriculture_tiers.md)); Agradditions'
Insanium seeds and ATM10's Allthemodium/Vibranium/Unobtainium share tier 6.

On packs without Allthemodium or Unobtainium, tier 5 and 6 drones fall back to recipes that use netherite
blocks and nether stars.

### Mining speed

`items/s = 0.01 × power^0.9 / 2.5^(resource tier − 1)`

A drone's power is ×4 per tier up to the asteroid's tier, then only ×2 for each tier above it. A drone below the
asteroid's tier keeps its own lower power, divided by 2 for each missing tier: it can help early on, but never
pays off. **Auto** fills each tier's own asteroids first, then lower tiers, and higher tiers only as a last resort.

Production of one full Standard asteroid (64 drones):

| Drones ↓ / asteroid tier → | 1 (stone) | 2 (coal) | 3 (iron) | 4 (gold) | 5 (diamond) | 6 (unobtainium) |
|---|---|---|---|---|---|---|
| Tier 1 | **0.42/s** | 5.4/min | 1.2/min | 15/h | 3/h | 1/h |
| Tier 2 | 0.79/s | **0.59/s** | 0.13/s | 1.6/min | 21/h | 4/h |
| Tier 3 | 1.5/s | 1.1/s | **0.82/s** | 0.18/s | 2.3/min | 29/h |
| Tier 4 | 2.7/s | 2.1/s | 1.5/s | **1.1/s** | 0.24/s | 3.1/min |
| Tier 5 | 5.1/s | 3.8/s | 2.9/s | 2.1/s | **1.6/s** | 0.34/s |
| Tier 6 | 9.6/s | 7.1/s | 5.3/s | 4.0/s | 3.0/s | **2.2/s** |

With 10 Standard asteroids (640 tier 6 drones): 76/s of iron or 18/s of unobtainium. Returns diminish per
resource but there is no hard cap. Every value can be changed in the config.

### Asteroid classes

Every scanned beacon rolls a class. Drones fill the richest asteroids first.

| Class | Chance | Drones | Richness |
|---|---|---|---|
| Fragment | 30 % | 32 | ×0.5 |
| Standard | 45 % | 64 | ×1 |
| Rich | 17 % | 96 | ×2 |
| Motherlode | 6.5 % | 128 | ×4 |
| Legendary | 1.5 % | 192 | ×10 |

The first asteroid of a resource is never a Fragment. A scan takes 8 s × 1.5^(tier − 1) (8 s to ~61 s) and draws
its FE cost as it goes.

## Configuration

`config/stellarharvest-server.toml` (per world, synced to clients):

| Option | Default | Effect |
|---|---|---|
| `mining.baseRate` | `0.01` | Items/s of one tier 1 drone on a tier 1 asteroid |
| `mining.fleetExponent` | `0.9` | < 1 diminishing returns, 1 linear, > 1 rewards big fleets |
| `mining.robotPowerMultiplier` | `4.0` | Power gained per drone tier, up to the asteroid's tier |
| `mining.overtierPowerMultiplier` | `2.0` | Power gained per drone tier above the asteroid's tier |
| `mining.undertierPowerDivisor` | `2.0` | Extra power divisor per tier a drone is below the asteroid |
| `mining.resourceTierSlowdown` | `2.5` | Speed divisor per resource tier |
| `scanning.scanTimeSeconds` | `8.0` | Scan time of a tier 1 beacon (× `scanTimeMultiplier` 1.5 per tier) |
| `scanning.classes.<class>` | see above | Weight, drone capacity and richness of each asteroid class |
| `scanning.maxRelaySlots` | `5` | Relays that each add a scan channel to a Targeting Array (base: 1 channel) |
| `launcher.singleBlockMaxTier` | `2` | Highest drone tier the single-block Orbital Launcher can launch |
| `receiver.captureDishEnergyMultiplier` | `0.5` | Capture dish FE per item, relative to `receiver.itemEnergyCost` |
| `receiver.singleBlockMaxTier` | `2` | Highest resource tier the single-block Orbital Receiver takes in |
| `scanning.broadcastLegendary` | `true` | Announce Legendary asteroids to the whole server |
| `launcher.baseLaunchCost` | `50000` | FE to launch a tier 1 drone or scan a tier 1 beacon |
| `launcher.launchCostMultiplier` | `4.0` | Cost multiplier per tier |
| `launcher.energyBuffer` | `50000000` | Energy buffer of the launcher and the targeting array. No input limit: the faster it is fed, the faster drones launch |
| `receiver.itemEnergyCost` | `200` | FE per tier 1 item received by the single-block receiver |
| `receiver.itemEnergyTierMultiplier` | `2.5` | Receiver cost multiplier per resource tier |
| `receiver.exportStacksPerSecond` | `64` | Stacks pushed into adjacent inventories per second |

`config/stellarharvest-common.toml` has `preferredNamespaces`: when a tag contains several items, the first
matching namespace wins (default: `minecraft`, `alltheores`, `allthemodium`, `mekanism`, `thermal`, …).

## For modpack makers

Asteroids are a datapack registry. Add or override them at
`data/<namespace>/stellarharvest/asteroid/<name>.json`:

```json
{
  "output": "#c:ingots/iron",
  "tier": 1,
  "beacon_block": "#c:storage_blocks/iron",
  "shape": "ingot",
  "color": "#D8D8D8"
}
```

- `output`: an item id or `#tag`. If nothing matches, the asteroid is hidden.
- `beacon_block`: the beacon's corner ingredient. Built-in beacon recipes fall back to the output item when
  the tag is empty.
- `shape` (`rock`, `ingot`, `gem`, `dust`, `mob`, `star`) and `color` only change the beacon icon.

Beacon recipes live under `data/stellarharvest/recipe/targeting_beacon/` and are regular shaped recipes, so
you can replace them with a datapack or KubeJS.

## Compatibility

- **Energy**: any FE source (Powah, Flux Networks, Mekanism, …) through NeoForge's energy capability.
- **Items**: hoppers, pipes, AE2 and Refined Storage through NeoForge's item handler capability.
- **JEI**: recipes plus info pages for all content.
- **GuideME** (optional): in-game guide; its recipe only exists when GuideME is installed (it is in ATM10).
- **Jade**: owner, launch progress, receiver state, production and buffer.
- Only tested with All The Mods 10 so far (NeoForge 21.1.265).

## Building from source

```sh
./gradlew build              # jar in build/libs/
./gradlew runClient          # dev client
./gradlew runData            # regenerate recipes, models, lang and built-in asteroids
./gradlew runGameTestServer  # automated in-game tests
```

Requires JDK 21 (Gradle downloads it through the toolchain if needed). See [CHANGELOG.md](CHANGELOG.md) for
changes. Design notes are in
[docs/DESIGN.md](docs/DESIGN.md), and modpack integration notes are in
[docs/ATM10_COMPAT.md](docs/ATM10_COMPAT.md).

## Credits & license

- Gameplay loosely inspired by the idea of space-based resource harvesting in *Dyson Sphere Program*. No
  assets or code are taken from it, and this mod is not affiliated with it.
- Asteroid list based on the resources of *Mystical Agriculture* and *Mystical Agradditions* by
  BlakeBr0, used for compatibility only.
- License: All Rights Reserved (for now).
