# ATM10 / CurseForge compatibility

## Versions
- MC 1.21.1, NeoForge 21.1.x. `neo_version_range` in `gradle.properties` keeps a low minimum so the mod loads on
  the NeoForge version that ships with ATM10.
- Tested on ATM10 8.5 (NeoForge 21.1.265). Check ATM10's exact NeoForge version before each release.

## Integration guidelines
- Use **common `c:` tags** (e.g. `c:ores/iron`, `c:ingots/copper`) rather than hard-coded items.
- Energy goes through NeoForge's `Capabilities.EnergyStorage` capability (FE), which is compatible with Powah,
  Mekanism, AE2, Flux Networks, etc.
- Items go through `Capabilities.ItemHandler` for automation (pipes, AE2, RS…).
- Recipes are JSON (datapack) so packmakers can change them (KubeJS).
- Optional integrations: JEI (done), EMI and Jade (planned).
- Balance values live in the server config (`ModConfigSpec`).

## Publishing on CurseForge
- Create the project at https://authors.curseforge.com/
- Upload `build/libs/stellarharvest-<version>.jar` with game versions 1.21.1 + NeoForge and Java 21.
- Choose a license (currently `All Rights Reserved` in `gradle.properties`).
- Later: automate uploads (mc-publish GitHub Action or a Gradle plugin).
