# Changelog

All notable changes are listed here. The format follows [Keep a Changelog](https://keepachangelog.com/).

## [Unreleased]
### Changed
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
