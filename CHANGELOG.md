# Changelog

All notable changes are listed here. The format follows [Keep a Changelog](https://keepachangelog.com/).

## [Unreleased]
### Changed
- The Orbital Launcher only launches drones up to tier 2 (`launcher.singleBlockMaxTier`); higher tiers need a
  launch pad.
- The Fleet Terminal is now a standing console two blocks tall, with a live screen: fleet items/s, drones in
  orbit, a rate graph, and an alert when no receiver is active. Terminals already placed pop off as an item the
  next time the block above them changes: place them again.
- Launch animation: a capsule rises out of the launch well (or the launcher's top), with a smoke ring and a flame
  trail high into the sky, leaning a little in a random direction. One every 1.5 seconds at most, and they can
  overlap; a varied low whoosh instead of fireworks.
- New Targeting Array look: a holographic table showing the asteroid belt, with the target blinking during a scan
  and turning green when an asteroid is found.
- Rebalanced drone tiers: a drone above the asteroid's tier only gains ×2 per extra tier (was ×4), and each
  resource tier is 2.5× slower (was 2×). 64 tier 6 drones now mine ≈ 10 iron/s (was 216/s) and ≈ 2 unobtainium/s.
  New config option `overtierPowerMultiplier`.
- Mining drones now stack to 64.
- `mining.robotsPerBeacon` is replaced by the per-class capacities in `scanning.classes`.
- Asteroid tiers now follow Mystical Agriculture's seed tiers exactly (Insanium + ATM10's magical crops = tier 6).
- Any drone can mine any asteroid; below the asteroid's tier it loses ×2 power per missing tier
  (`undertierPowerDivisor`). Auto fills the drones' own tier first.
- The Orbital Launcher has no input limit any more (`launcher.maxEnergyInput` removed) and launches as many
  drones per tick as its energy pays for; its buffer is now 50M FE (`launcher.energyBuffer`, replaces `launcher.energyCapacity`; also used by the Targeting Array).
- The experience targeting beacon is crafted with any liquid experience bucket (fluid tag `c:experience`)
  instead of experience droplets.

### Added
- Launch complex multiblock: 7×7 pad with plates and Energy / Item Ports, a raised launch table (open flame
  trenches, Launch Well on top), a water tower topped by the new Deluge Tank, and an optional 2×2 service tower
  whose material and height set the max drone tier (iron, diamond, netherite, allthemodium, unobtainium); the
  water tower must be as tall as the service tower. Each
  launch raises a 5-block rocket out of the well; it waits on the table while smoke and steam pour out of the
  trenches, then lifts off. Formed, the tower reaches out to the rocket with truss arms and the water tower is
  drawn as a big tank with a pipe to the table. Tower segments now craft 8 at a time.
- The single-block Orbital Receiver only takes in tier 1 and 2 resources; tier 3+ (iron included) needs the
  capture dish. Receiving items costs more: 200 FE × 2.5 per tier above 1 (half for the dish).
- Capture dish multiblock: a receiver that uses half the FE per item (`receiver.captureDishEnergyMultiplier`),
  with Energy / Item Ports and capsule trails into its focus. Needs the open sky. Once formed, it is drawn as a
  radio telescope: a wide, shallow dish on a yoke, with a paneled rim and a glowing focus. It tilts up to 30°
  when it forms, then turns slowly forever; only its yoke keeps a hitbox.
- Targeting station: the Targeting Array now has 1 scan channel alone. Built into the front of a 3×3×2 Machine
  Casing station (Energy / Item Ports allowed in its lower layer; the array then shows as a full controller
  block), each relay on one of its 5 slots around the station (on two Dish Masts, under the sky) adds one,
  up to 6 (`scanning.maxRelaySlots`). Counted relays become dishes that slew together to the scanned sky, and the
  hologram moves to the roof, bigger. Beacons in channels that are now locked pause and can be taken out.
- In-game guide (GuideME, optional): craft a book with a Targeting Core. English and French.
- Fleet Terminal: search box, resource tier filter, sort by tier, name or production, and fleet totals in items/s
  and FE/s (the receiver's energy use).
- 39 advancements guiding progression, from the first targeting core to 100,000 drones, 100,000 items/s and
  10 Legendary asteroids. Datapacks and quest mods can use the `stellarharvest:fleet` criterion (min_robots,
  min_tier, min_asteroids, min_resources, min_resource_tier, min_class, min_distinct_classes, min_legendary,
  min_rate, min_producing, min_energy).
- Asteroid scanning: the Targeting Array now has a screen with 3 scan channels and a telescope view. Each beacon
  is scanned for a few seconds (FE drawn as it goes) and finds one asteroid of a random class: Fragment, Standard,
  Rich, Motherlode or Legendary (drone capacity 32 to 192, richness ×0.5 to ×10). Rare finds are announced.
  Beacons installed in existing worlds become Standard asteroids.
- The Fleet Terminal can expand a resource to show its asteroids per class.
- 16 asteroids: inferium, the four elemental essences, nature, dye, coral, mystical flower, unexplored wood,
  prosperity, experience, soulium, entro, sky steel and dragon egg.
- Machine textures in an AE2-like style: each machine faces the player and lights up while working.
- Jade tooltips: owner, launch progress, receiver state, production and buffer.
- In-game mod list logo, plus links to the source and the issue tracker.
- GameTests now run on every push in GitHub Actions.

## [0.1.0] - 2026-12-13
### Added
- Orbital Launcher, Targeting Array, Orbital Receiver and Fleet Terminal.
- ~140 datapack asteroids covering Mystical Agriculture's resources.
- Mining drones, tiers 1–6, with per-tier assignment in the Fleet Terminal.
- Drone capacity per installed targeting beacon (64 by default).
- Orbital buffer kept with the fleet, FE refund when a charging item is removed.
- JEI info pages.
