# Compatibilité ATM10 / CurseForge

## Versions
- MC 1.21.1, NeoForge 21.1.x. `neo_version_range` dans `gradle.properties`
  garde un minimum bas pour charger sur la version de NeoForge livrée par ATM10.
- Vérifier la version exacte de NeoForge d'ATM10 avant chaque release.

## Bonnes pratiques d'intégration
- Utiliser les **tags communs** `c:` (ex. `c:ores/iron`, `c:ingots/copper`) plutôt que des items en dur.
- Énergie via la capability NeoForge `Capabilities.EnergyStorage` (FE) — compatible Mekanism, AE2, etc.
- Items via `Capabilities.ItemHandler` pour l'automatisation (pipes, AE2, RS…).
- Recettes en JSON (datapack) pour que les packmakers puissent les modifier (KubeJS).
- Intégrations optionnelles : JEI/EMI (affichage des recettes), Jade (tooltips).
- Config serveur (`ModConfigSpec`) pour l'équilibrage.

## Publication CurseForge
- Créer le projet sur https://authors.curseforge.com/
- Uploader `build/libs/stellarharvest-<version>.jar`, versions : 1.21.1 + NeoForge, Java 21.
- Choisir une licence (actuellement `All Rights Reserved` dans `gradle.properties`).
- Plus tard : automatiser l'upload (plugin Gradle CurseGradle / mc-publish GitHub Action).
