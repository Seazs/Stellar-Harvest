# Changelog

All notable changes are listed here. The format follows [Keep a Changelog](https://keepachangelog.com/).

## [Unreleased]
### Changed
- Rebalanced drone tiers: a drone above the asteroid's tier only gains ×2 per extra tier (was ×4), and each
  resource tier is 2.5× slower (was 2×). 64 tier 6 drones now mine ≈ 10 iron/s (was 216/s) and ≈ 2 unobtainium/s.
  New config option `overtierPowerMultiplier`.
- Mining drones now stack to 64.
- Asteroid tiers now follow Mystical Agriculture's seed tiers exactly (Insanium + ATM10's magical crops = tier 6).
- Any drone can mine any asteroid; below the asteroid's tier it loses ×2 power per missing tier
  (`undertierPowerDivisor`). Auto fills the drones' own tier first.

### Added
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
