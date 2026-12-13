# Design

Source of truth for gameplay decisions. Every decision the author validates is recorded here.

## Vision
Space-based resource harvesting: instead of collecting energy from a star, players mine **ores from asteroids**.
Balance goal: once a player has launched enough drones, the mod should be able to **outproduce the best
generators in ATM10**. That only happens after a massive late-game investment.

## Core rules (validated 2026-12-13)
1. **One asteroid per resource type.**
2. **Unlocking an asteroid**: craft a **targeting beacon** from the material to automate and install it in the
   Targeting Array. This is done once per resource, and later once per team.
3. **Drone fleet**: permanent mining drones are launched into orbit. More drones mine faster.
4. **Explicit fleet assignment** (replaced the earlier weight system): for each drone tier, the player picks how
   many drones work on each unlocked asteroid. The terminal has one tab per tier, ±1/±10/±100 buttons, Auto
   and Clear. Unassigned drones are **idle** and mine nothing. A drone can only work on an asteroid of its own
   tier or lower.
5. **Diminishing returns, no cap**: an asteroid's speed ≈ (power of its assigned drones)^0.9. The exponent is
   configurable, up to 2 to reward huge fleets.
6. **Resource tiers**: every resource has a tier (see table below).
7. **Drone tiers**: a tier N drone mines resources of tier ≤ N. Power is ×4 per tier, so a high-tier drone also
   mines lower-tier resources faster.
8. **Crafting difficulty** (beacons and drones) scales with tier.
9. **Four blocks**:
   - **Orbital Launcher** (FE): launches drones only. The FE cost per launch scales with tier, and the launcher
     itself needs no upgrades. It is a simple block in v1, with a multiblock planned for later.
   - **Targeting Array** (FE): installs beacons (see "Beacons and capacity").
   - **Fleet Terminal**: a small block with a dedicated screen to view and manage the fleet: unlocked asteroids,
     drones per tier, assignment and throughput.
   - **Orbital Receiver** (FE): **a single receiver collects all of an owner's production**. Players then move
     the items wherever they want with pipes, AE2, RS and so on.
10. **High throughput**: a virtual buffer, computed per cycle rather than every tick.
    - The buffer (delivered items plus production waiting for energy) is **stored in orbit with the fleet**, not
      in the block. Breaking the receiver loses nothing, and a new active receiver gets access to the buffer.
    - Launcher and array: removing the item being charged **refunds the energy**. Any surplus beyond the
      energy capacity is banked for the next launch.
11. **Drones are permanent** once in orbit.
12. **Output = the form most recipes use**: ingots, gems, redstone dust, coal, **netherite ingots** directly, etc.

## Beacons and capacity (2026-12-13)
- The **Targeting Array** (4th block) takes beacons, and can be automated. It charges FE (the launch cost of the
  asteroid's tier), then **consumes** the beacon. Removing the beacon before it finishes refunds the energy.
- The first beacon on an asteroid unlocks it. **Each beacon adds room for 64 drones** of any tier (config
  `robotsPerBeacon`). Capacity is permanent.
- The Orbital Launcher only accepts drones.
- Producing more takes more beacons (capacity) **and** higher-tier drones (power per drone), so players have to
  grow both.
- Assignment is capped by capacity. Drones above the cap (after a config change, or in an old world) are
  unassigned, starting with the lowest tiers. In old worlds, each unlocked asteroid counts as 1 beacon.

## Team progression
Decisions:
- The fleet **stays with the team** when a player leaves.
- When teams merge, their fleets are **added together**.
- Production **continues while the team is offline**, as long as the receiver is loaded and powered, like
  other generators (chunk loaded through FTB Chunks). There is no catch-up for time spent unloaded.

Delivery plan: **v1 is per player**, with data keyed by an abstract "owner ID" (`Owners`). The **teams update**
(optional FTB Teams) will only change where that ID comes from.

## Energy
- **Launcher / array**: paid **per launch**, charged up before departure.
  Cost = 50 k FE × 4^(tier − 1): tier 1 = 50 k FE, tier 6 ≈ 51 M FE.
- **Receiver**: paid **per item received**, based on the resource tier: 50 FE × 2^(tier − 1) per item.
  A big fleet needs a big power plant. Without enough energy, throughput is throttled: production waits in the
  buffer, and that buffer is capped.
- Every value is in the server config.

## Tiers
**6 tiers**, matching Mystical Agriculture in ATM10 (Inferium → Supremium, plus Insanium from Agradditions).

| Tier | Drone material | Example resources |
|---|---|---|
| 1 | iron | coal, iron, copper, tin, zinc, aluminum, quartz, redstone, silver, lead, skeleton |
| 2 | gold | gold, lapis, nickel, osmium, uranium, steel, blaze, enderman |
| 3 | diamond | diamond, emerald, platinum, iridium, enderium, uraninite |
| 4 | netherite | netherite, nether star, neutronium, awakened draconium |
| 5 | allthemodium | allthemodium, vibranium |
| 6 | unobtainium + nether star | unobtainium |

The list and the tiers are defined by **datapack** (`data/<ns>/stellarharvest/asteroid/*.json`), so packmakers
can change them.

## Asteroid list (2026-12-13)
- Covers the farmable resources of **Mystical Agriculture + Agradditions**, plus ATM10's additions (azure silver,
  crimson iron, black quartz, xychorium, kivi, darkstone, …): about 140 asteroids. Asteroids whose item doesn't
  exist in the instance are hidden.
- Tier mapping: MA 1-3 → 1, MA 4 → 2, MA 5 → 3, netherite and MA 6 → 4, Allthemodium/Vibranium → 5,
  Unobtainium → 6.
- Mobs: the asteroid produces the mob's main drop (zombie → rotten flesh, skeleton → bone, enderman → pearl…).
- Excluded: MA-specific essences (inferium, soulium, elementals, experience) and crops with ambiguous or multiple
  outputs (nature, dye, coral, mystical flower, entro, sky steel, unexplored wood, dragon egg).

## Off-ATM10 compatibility
- Each asteroid references its resource by **common tag** (`#c:ingots/osmium`…). If the tag is empty because the
  mod is missing, the asteroid is simply **hidden**.
- When several items share a tag, the namespaces listed in the common config win (minecraft, alltheores…).
- Tier 5 and 6 drones have fallback recipes (netherite blocks + nether stars) when allthemodium or unobtainium
  don't exist.

## Recipes
- **Targeting beacon**: 4 storage blocks of the target resource in the corners, 4 tier materials on the edges and
  a **Targeting Core** in the center.
  - There is a single beacon item, and the targeted resource is stored inside it. Recipes are generated per
    asteroid and are plain JSON.
  - Resources without a storage block: the recipe falls back to the resource itself.
- **Drones**: tier N = 5 tier-N materials around the tier N−1 drone, on two thrusters. Tier 1 uses a Targeting
  Core in the center. Recipes are JSON and can be changed with KubeJS.

## Visual identity (2026-12-13)
- Target style: **AE2 / Refined Storage**, with light gray casings, colored accents, readable silhouettes, and
  no black outlines or noise.
- Beacon: "cell" design (gray casing, window colored per resource) with an icon per family: ingot, gem, dust,
  rock, mob, star. These come from the `shape` and `color` fields of the asteroid JSON. No enchantment glint,
  because it hid the colors.
- Drone: "rocket" design with a drill head, colored per tier.

## Default values (server config `stellarharvest-server.toml`)
- Asteroid speed: 0.01 items/s × power^0.9 / 2^(resource tier − 1), where
  power = Σ assigned drones × 4^(drone tier − 1).
  History: nerfed on 2026-12-13 (was 0.05 × power^0.8), then buffed ×2 the same day (0.005 → 0.01) when beacon
  capacity was added.
  Reference points (iron, tier 1 drones): 64 (1 beacon) → 0.42/s · 640 → 3.4/s. With 64 tier 6 drones: 216/s on
  iron, 6.8/s on unobtainium.
- Launch / install: 50 k FE × 4^(tier − 1). Receiver: 50 FE × 2^(tier − 1) per item.
- Receiver: one active receiver per player (the last one placed, or the one sneak-used). It pushes up to 64
  stacks/s into adjacent inventories and can be extracted from by pipes or AE2.

## v1 scope — implemented
- Launcher, targeting array, fleet terminal, receiver: **simple blocks**.
- Targeting beacon (a single item parameterized by resource), targeting core, thruster.
- Drones tiers 1 to 6.
- Resource list and tiers by datapack, values in the server config.
- Per-player progression (ready for teams).
- JEI: info pages for every block, drone and beacon. Jade: owner, launch progress, receiver state.
- Machines face the player (front texture) and switch to "active" textures while working (launcher/array charging,
  receiver producing).
- Not in v1: multiblock, FTB Teams, animations, in-game guide (GuideME, planned together with the multiblock).

## Multiblock launcher (later)
- A **controller** plus a fixed structure of casing blocks, validated by the controller.
- Energy and items enter through **ports**.
- "Formed" rendering and a launch animation in a later update.

## Open questions
- [ ] Tier 6 drone material: should it be at least as rare as vibranium/unobtainium?
- [ ] Shared components for drones and the targeting core.
