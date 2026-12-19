# Design

Source of truth for gameplay decisions. Every decision the author validates is recorded here.

## Vision
Space-based resource harvesting: instead of collecting energy from a star, players mine **ores from asteroids**.
Balance goal: once a player has launched enough drones, the mod should be able to **outproduce the best
generators in ATM10**. That only happens after a massive late-game investment.

## Core rules (validated 2026-12-13)
1. **One asteroid per resource type.**
2. **Finding asteroids**: craft a **targeting beacon** from the material to automate and scan it in the
   Targeting Array. Each beacon finds one asteroid of that resource (see "Asteroid scanning"); the first one
   unlocks the resource.
3. **Drone fleet**: permanent mining drones are launched into orbit. More drones mine faster.
4. **Explicit fleet assignment** (replaced the earlier weight system): for each drone tier, the player picks how
   many drones work on each unlocked asteroid. The terminal has one tab per tier, ±1/±10/±100 buttons, Auto
   and Clear. Unassigned drones are **idle** and mine nothing. Any drone can work on any asteroid (2026-12-18);
   below the asteroid's tier it is heavily penalized (see 7). Auto fills the drones' own tier first, then lower
   tiers, then higher tiers only as a last resort.
5. **Diminishing returns, no cap**: an asteroid's speed ≈ (power of its assigned drones)^0.9. The exponent is
   configurable, up to 2 to reward huge fleets.
6. **Resource tiers**: every resource has a tier (see table below).
7. **Drone tiers**: power is ×4 per tier up to the asteroid's tier, then only ×2 per tier above it (2026-12-18):
   high-tier drones still mine basic resources faster, but no longer trivialize them. A drone below the
   asteroid's tier keeps its own power, divided by 2 per missing tier (config `undertierPowerDivisor`): a tier 1
   drone mines a tier 4 resource ~300× slower than a tier 4 drone. The beacon (4 storage blocks of the resource)
   and the per-asteroid capacity keep this from short-circuiting progression.
8. **Crafting difficulty** (beacons and drones) scales with tier.
9. **Four blocks**:
   - **Orbital Launcher** (FE): launches drones only. The FE cost per launch scales with tier, and the launcher
     itself needs no upgrades. It is a simple block in v1, with a multiblock planned for later.
   - **Targeting Array** (FE): scans beacons, 3 at a time (see "Asteroid scanning").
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

## Beacons and capacity (2026-12-13, replaced by "Asteroid scanning" on 2026-12-18)
- The **Targeting Array** (4th block) takes beacons, and can be automated. It charges FE (the launch cost of the
  asteroid's tier), then **consumes** the beacon. Removing the beacon before it finishes refunds the energy.
- The first beacon on an asteroid unlocks it. **Each beacon adds room for 64 drones** of any tier (config
  `robotsPerBeacon`). Capacity is permanent.
- The Orbital Launcher only accepts drones.
- Producing more takes more beacons (capacity) **and** higher-tier drones (power per drone), so players have to
  grow both.
- Assignment is capped by capacity. Drones above the cap (after a config change, or in an old world) are
  unassigned, starting with the lowest tiers. In old worlds, each unlocked asteroid counts as 1 beacon.

## Asteroid scanning (validated and implemented 2026-12-18)
Replaces the "beacon = +64 capacity on one asteroid" model above. Goal: make unlocking a visible, slightly
lucky moment instead of an energy bar.

- **Targeting Array screen** (mockup "B – telescope" with 3 channels, chosen by the author): three beacon slots
  (scan channels) on the left, a telescope view of the selected channel on the right, a signal panel and an
  energy gauge. While scanning, a faint asteroid drifts into a closing reticle and the signal turns from noise
  into a clean wave. When the scan ends the asteroid found is revealed (flash in the class color, glow, rays for
  Legendary) with its ore spots tinted in the resource color. Mockups: `python tools/scan_screen_concepts.py .`;
  in-game textures from `tools/gui_textures.py`.
- **3 channels per array**, plus as many arrays as you like, all scanning in parallel.
- **Scan time**: 8 s × 1.5^(tier − 1) (8 s at tier 1, ~61 s at tier 6), config `scanTimeSeconds` /
  `scanTimeMultiplier`. The FE cost (unchanged) is drawn progressively over the scan; without energy the scan
  pauses. Removing the beacon mid-scan refunds the energy already spent.
- **One beacon = one distinct asteroid** ("Iron #1", "Iron #2"…), each with its own drone capacity.
- **Asteroid classes**, rolled when the scan ends. They must feel like an event, not a ±20 % tweak:

  | Class | Chance | Drone capacity | Richness |
  |---|---|---|---|
  | Fragment | 30 % | 32 | ×0.5 |
  | Standard | 45 % | 64 | ×1 |
  | Rich | 17 % | 96 | ×2 |
  | Motherlode | 6.5 % | 128 | ×4 |
  | Legendary | 1.5 % | 192 | ×10 |

  Richness multiplies the power of the drones working on that asteroid. The first asteroid of a resource is
  always Standard or better, so an unlock never feels bad. Every find plays a sound; Rich and better also send a
  chat message to the owner, and Legendary is broadcast to the server (config `broadcastLegendary`). Classes,
  chances and values live in the server config (`scanning.classes`).
- **No asteroid removal and no pity timer** (author, 2026-12-18): capacity is unlimited, more beacons always
  add more, so there is no reason to abandon a poor asteroid or to guarantee rare ones.
- **Balance kept as today**: diminishing returns apply to the **whole resource**, not per asteroid:
  rate = baseRate × (Σ drones × robotPower × richness)^0.9 / slowdown^(tier − 1). The resource's capacity is
  the sum of its asteroids' capacities.
- **Assignment stays per resource and drone tier**. Inside a resource, drones fill the richest asteroids first.
- **Terminal**: one line per resource (as today); clicking its name expands a line with its asteroids per class.
- **Old worlds**: every beacon already installed becomes a Standard asteroid (64 drones, ×1). Nothing is lost.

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
- The launcher has **no speed cap** (2026-12-18): no FE input limit per tick, and it launches as many drones per
  tick as its energy pays for. Buffer: 50M FE.
  Cost = 50 k FE × 4^(tier − 1): tier 1 = 50 k FE, tier 6 ≈ 51 M FE.
- **Receiver**: paid **per item received**, based on the resource tier: 200 FE × 2.5^(tier − 1) per item for the
  single-block receiver, half for the capture dish (revised 2026-12-19, was 50 FE × 2^(tier − 1)).
  A big fleet needs a big power plant. Without enough energy, throughput is throttled: production waits in the
  buffer, and that buffer is capped.
- Every value is in the server config.

## Tiers
**6 tiers = Mystical Agriculture's seed tiers** (2026-12-18, validated by the author): MA tier N → tier N;
Agradditions' Insanium and ATM10's "magical" crops (allthemodium, vibranium, unobtainium) share tier 6.
Reference: `docs/reference/mystical_agriculture_tiers.md` (regenerate with `tools/extract_ma_tiers.py`).

| Tier | MA tier | Drone material | Asteroids | Examples |
|---|---|---|---|---|
| 1 | Inferium | iron | 10 | stone, dirt, wood, ice, deepslate, inferium, air/earth/water/fire essences |
| 2 | Prudentium | gold | 30 | coal, aluminum, amethyst, slime, netherrack, animals, nature/dye/coral essences |
| 3 | Tertium | diamond | 43 | iron, copper, tin, lead, silver, redstone, certus quartz, prosperity, zombie, skeleton |
| 4 | Imperium | netherite | 40 | gold, lapis, osmium, nickel, steel, fluorite, blaze, enderman, experience, soulium |
| 5 | Supremium | allthemodium | 23 | diamond, emerald, netherite, platinum, iridium, entro, sky steel, wither skeleton |
| 6 | Insanium + ATM | unobtainium + nether star | 9 | nether star, dragon egg, neutronium, gaia spirit, allthemodium, vibranium, unobtainium |

The list and the tiers are defined by **datapack** (`data/<ns>/stellarharvest/asteroid/*.json`), so packmakers
can change them.

## Asteroid list (2026-12-13)
- Covers the farmable resources of **Mystical Agriculture + Agradditions**, plus ATM10's additions (azure silver,
  crimson iron, black quartz, xychorium, kivi, darkstone, entro, sky steel…): 155 asteroids. Asteroids whose item
  doesn't exist in the instance are hidden (ATM10 disables 21 MA seeds, e.g. Thermal/Tinkers alloys).
- Tiers: see "Tiers" (MA tiers, since 2026-12-18; the first version compressed MA 1-3 into tier 1).
- Mobs: the asteroid produces the mob's main drop (zombie → rotten flesh, skeleton → bone, enderman → pearl…).
- Every MA seed is covered since 2026-12-18 (author's request), plus **prosperity** (tier 3, prosperity shards).
  Seeds with several outputs give their MA essence, which players craft into what they need with MA's own recipes:
  nature, dye, coral and the four elementals. Inferium → inferium essence, experience → experience droplets,
  soulium → soulium dust, entro → entro crystal, sky steel → sky steel ingot, mystical flower → Botania flowers.
- The experience beacon is crafted with **any liquid experience bucket** (fluid tag `c:experience`: Industrial
  Foregoing, Mob Grinding Utils, PneumaticCraft…) in the corners (author's request, 2026-12-18).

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
- Asteroid speed: 0.01 items/s × power^0.9 / 2.5^(resource tier − 1), where
  power = Σ assigned drones × 4^(min(drone tier, asteroid tier) − 1) × 2^(tiers above the asteroid).
  History: nerfed on 2026-12-13 (was 0.05 × power^0.8), then buffed ×2 the same day (0.005 → 0.01) when beacon
  capacity was added. On 2026-12-18, the overtier bonus (×2 instead of ×4) and the slowdown (2 → 2.5) were tuned
  so that 64 tier 6 drones on iron gave 216/s → now ≈ 10/s, and on unobtainium ≈ 2/s (targets set by the author).
  One full beacon (64 drones), matched tier: T1 on iron 0.42/s … T6 on unobtainium 2.2/s. T6 on iron 9.6/s.
- Launch / install: 50 k FE × 4^(tier − 1). Receiver: 200 FE × 2.5^(tier − 1) per item (dish: half).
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

## Roadmap (2026-12-18)
- **Phase 1 — first release**: CI GameTests, machine textures, Jade: done. In-game guide (GuideME) and
  publication: on hold, the author will say when.
- **Phase 2 — gameplay depth**:
  1. Asteroid scanning (see above): done.
  2. Terminal quality of life: search, tier filter, total items/s and FE/s, sort by rate: done (2026-12-19).
     Search, filter and sort are remembered while the game runs; totals cover every resource, whatever the filter.
  3. Advancements that guide progression: done (2026-12-19), 39 of them, extended on the author's request with
     late-game ladders. Two branches from "Stellar Harvest" (targeting core):
     - scanning: array → first asteroid, then resources found (10 / 25 / 50 / 100), asteroids found
       (50 / 250 / 1 000), classes (Rich → Motherlode → Legendary → 10 Legendaries; every class once) and resource
       tiers (3 / 5 / 6);
     - launching: launcher → first drone, then terminal, drones in orbit (100 / 1 000 / 10 000 / 100 000), drone
       tiers (2 / 4 / 6), and the receiver → total rate (1 → 100 000 items/s, ×10 steps), resources mined at once
       (10 / 50) and receiver energy (100k / 10M FE/s).
     Fleet milestones use one criterion, `stellarharvest:fleet`, checked after each launch and scan and every 5 s
     for online players.
- **Phase 3 — multiblock launcher**: controller, casing, ports, formed rendering and launch animation; the
  GuideME guide comes with it.
- **Phase 4 — multiplayer and modpacks** (later): FTB Teams, admin command, load test and ATM10 balance pass,
  community translations.
- Not planned: drone modules, orbital events (author not convinced).

## Multiblocks and block overhaul (phase 3)
Validated with concept sheets (`tools/multiblock_concepts.py`). Style: **AE2 / Refined Storage**
(light gray casings, one colored accent per machine).

### Launcher: launch pad with an upgradable service tower
> Superseded on 2026-12-19 by the 7×7 **launch complex C3** (see the implementation notes below); the tier
> rule of the tower is unchanged.

- 5×5 pad in front of the **controller** (controller in the middle of one edge, facing out). Center =
  **launch well**; every other cell = **launch plate** (plain or hazard-striped, both accepted) or an
  **energy port** / **item port** (on the edge).
- A **service tower** on any corner: a stack of segments of one material, topped by a **tower cap**.
  Max drone tier = material tier, and each tier needs one more floor:
  no tower T1 · iron T2 (3 floors) · diamond T3 (4) · netherite T4 (5) · allthemodium T5 (6) ·
  unobtainium T6 (7). Effective tier = min(material tier, floors − 1); no cap → T1.
- Upgrading = rebuilding the tower higher with the new material (segments drop as items).
- The pad re-checks its structure once per second; ports forward energy/items to the controller.
- Launch animation: particles rise out of the well.
- The single-block launcher stays for the start, capped at **T2** (config `launcher.singleBlockMaxTier`).
### Receiver: capture dish
- Lore: drones send cargo capsules back; the dish brakes them with a magnetic field
  (= the energy cost per item).
- 3×3 base, 2 high (controller and ports), 5×5 stepped dish on top, 2-block central mast and a
  glowing focus. Needs sky access.
- Once formed, the placed blocks render as one smooth dish; capsules fall onto the focus as
  green trails (visual only).
- **No item filtering**: plain item and energy ports; sorting is left to logistics mods.
- Larger dishes (7×7, 9×9) lower the FE per item.
- The single-block receiver stays for the early game.

### Terminal
- **Option A chosen (2026-12-19): standing console, 1×2**. Lower half: pedestal + sloped keyboard (holds the
  block entity); upper half: screen. Either half opens the fleet screen; breaking either removes both.
- Live in-world screen (implemented): total items/s, drones in orbit, a 16-sample bar graph (one sample every
  5 s); blinking "NO RECEIVER" alert when the owner has no active receiver. Drawn only within 24 blocks.

### Targeting array: holographic table + mini-dish relays
- The targeting array block becomes a **holographic table** (¾ block high): a hologram of the asteroid
  belt turns above it; the targeted asteroid blinks, turns green when found.
- **Relays** (mini-dish on a pole), with sky access: **+1 scan channel each**. Revised 2026-12-19: the array
  has **1 channel** alone and **6 with 5 relays**. The relays go on **imposed slots** (since the T2 station:
  around the station, on two Dish Masts, see the implementation notes). Checked every 2 seconds.
- A channel that loses its relay pauses (energy refunded); its beacon can still be taken out.

### Implementation notes (2026-12-19)
- Shared parts: **Machine Casing**, **Energy Port** and **Item Port** are used by both the launch pad and the
  capture dish. Ports forward the controller's capabilities only while the structure is formed.
- Relays need the open sky; a relay can sit on the slots of two arrays at once.
- Capture dish: ×0.5 FE per item (`receiver.captureDishEnergyMultiplier`).
- Single-block receiver limited to tier 1-2 resources (validated 2026-12-19, `receiver.singleBlockMaxTier`):
  higher-tier production is not received at all while only a single-block receiver is active (it does not pile
  up as pending); Jade shows "Tier N+ resources need a capture dish". Iron being tier 3 (Mystical Agriculture
  tiers), the dish becomes the mid-game goal. Receiver energy cost raised at the same time (config keys renamed
  `itemEnergyCost` / `itemEnergyTierMultiplier` so existing worlds get the new defaults).
- Launch trail: flame/smoke particles are "always visible" and fill the path flown each tick, so the trail
  follows the capsule up to its 110-block ceiling (vanilla drops particles past 32 blocks from the camera).
- Tower segment recipes use `c:ingots/<material>`; when a tag is empty (no Allthemodium / Unobtainium in the pack), a
  fallback recipe upgrades the previous segment with iron blocks, netherite or nether stars.
- In-game guide: **GuideME**, optional (data-driven guide `stellarharvest:guide`, recipe book + Targeting Core,
  only loaded with GuideME). Pages in `assets/stellarharvest/guides/stellarharvest/guide/` (EN, `_fr_fr/` FR).
- Launch effects are throttled (at most one every 2 s, single launcher and pad alike),
  whatever the number of drones launched per tick; the firework sound was replaced by a low whoosh. The launch
  visual itself is to be redesigned (options proposed 2026-12-19).
- Formed capture dish (implemented 2026-12-19): panels, masts and focus get `formed=true` and stop rendering
  (collision kept); the controller's renderer draws the dish instead. Breaking any part restores the blocks within
  1 s.
- Formed dish look (validated 2026-12-19, "radio telescope" option B, after the user found the first smooth dish
  too narrow and floating): faceted reflector Ø 6.5 (focal 2.5, depth ~1.05), paneled rim band with zigzag seams,
  solid back cone down to a round cabin, tilted 30° toward the back of the controller on a yoke (turntable,
  pedestal, two arms, elevation axle 2 blocks above the base), quadrupod to the focus housing, green focus kept.
  Shape constants at the top of `CaptureDishRenderer`; proposal sheet: `report_renders.py` -> `dish_options.png`.
- Dish animation and hitbox (validated 2026-12-19): a dish that forms in front of the player starts level (0°, like
  the blocks it is built from), tilts to 30° over 4 s, then turns slowly on its turntable forever (one turn per
  72 s). Loaded already formed, it shows up tilted and turning. Once formed, the center panel and the masts (where
  the yoke and cabin stand) keep full-block shapes; the other panels and the focus, which the turning dish only
  sweeps, have no collision and no outline. Capsule trails aim 1.7 blocks above the focus block.
- Terminal reworked to match concept A: solid lower half (pedestal + flat keyboard desk), screen panel above;
  textures drawn at the exact pixels of each face.
- Report renders from the real assets: `python tools/report_renders.py .` -> `build/previews/report/`.
- Launch animation (implemented 2026-12-19, option A "capsule"; revised the same day): block event from the server
  at most every 1.5 s, animations overlap (up to 8). Client-side capsule rising out of the well over 0.7 s of
  ignition (smoke ring), then accelerating to 110 blocks in 3.6 s on a flame trail, leaning 2°-7° toward a random
  heading (seeded by the event, the same for every player). Smaller capsule from the top of the single-block
  launcher. Sound: one of the three riptide whooshes, with volume and pitch spread.
- Terminal: both halves reach the back of the block (flush against a wall); inventory icon scaled to fit its slot.
- **Launch complex C3 (validated 2026-12-19, replaces the 5×5 pad)**, chosen from `report_renders.py` ->
  `launch_c_variants.png` (the user wanted the launcher more impressive, on a 7×7 pad):
  - layer 0: 7×7 of launch plates in front of the controller (middle of one edge), ports anywhere on the edge;
  - launch table on the center 3×3, two high: Machine Casing on the 4 lower corners, the lower cross left
    **empty** (flame trenches), launch plates on top around the launch well (well 2 blocks above the pad);
  - **water tower**, required, on a corner cell: a Machine Casing column (height: see the revisions below) + a **Deluge Tank** (new block, hidden once
    formed like the dish parts, solid hitbox kept); drawn as a white tank with a blue band, conical roof, pipe
    down and across to the table;
  - **service tower**, optional, 2×2 on another corner: 4 columns of the same material and height, each with a
    cap (same tier rule as before). Formed: truss arms from its inner corner to the rocket, one per 1.5 blocks of
    height from 2.4. Tower segments craft 8 at a time (4 columns now);
  - animation: a 4.7-block rocket rises out of the well (0.9 s), waits on the table with its engine lit (0.6 s,
    smoke and steam out of the 4 trenches), then climbs to 130 blocks; same lean / overlap / sound rules.
- **Targeting station T2 (validated 2026-12-19)**, chosen from `report_renders.py` -> `targeting_options.png`
  (the single table looked small next to the other two multiblocks):
  - the array alone keeps 1 channel; built into the front middle of a 3×3×2 Machine Casing box (the station), it
    counts relays;
  - relay slots moved around the station (right, back from the array): (−3, 0), (−3, 4), (0, 5), (3, 4), (3, 0),
    front left open; each relay stands on **two Dish Masts**, under the sky;
  - counted relays get `formed=true` (model reduced to the mount) and the array draws their dishes: all aim at the
    same seeded sky point, a new one every 8 s while scanning, parked toward the back at 55° when idle, eased;
  - the hologram moves to the station roof, ×2.4.
- **Revisions (validated 2026-12-19, after the user tested C3 / T2):**
  - targeting station: Energy / Item Ports may replace any casing of the lower layer; once the station is formed
    the array block switches to a full controller model (`station=true`, cyan-accent front) so no gap is left
    under the upper layer;
  - the "umbilical tower" is called **service tower** again (the user found the name unclear);
  - **the water tower grows with the tier**: a column of at least 2 casings under the Deluge Tank, and tier =
    min(material, tower floors − 1, water casings − 1), so tier N needs N + 1 casings;
  - **tower materials follow what each tier farms**: iron T2, diamond T3, netherite T4, allthemodium T5,
    unobtainium T6 (block ids `service_tower_<material>`; copper / steel / vibranium segments already placed disappear from existing worlds).
    Vanilla materials have no fallback; allthemodium falls back to netherite blocks, unobtainium to nether stars.
- Still to do: Jade lines for pad tier / dish state.

## Open questions
- [ ] Tier 6 drone material: should it be at least as rare as vibranium/unobtainium?
- [ ] Shared components for drones and the targeting core.
