# Stellar Harvest (nom provisoire)

Mod Minecraft de génération de ressources inspiré de *Dyson Sphere Project* :
au lieu d'extraire de l'énergie du soleil, on lance des satellites et des beams
pour extraire des **ressources**.

## Cible
- Minecraft **1.21.1** / **NeoForge 21.1.x** (comme le modpack **All The Mods 10**)
- Java **21** (Gradle le télécharge automatiquement via la toolchain)
- Distribution : **CurseForge**

## Commandes
| Commande | Effet |
|---|---|
| `./gradlew build` | Compile le jar dans `build/libs/` |
| `./gradlew runClient` | Lance un client de dev |
| `./gradlew runServer` | Lance un serveur de dev |
| `./gradlew runData` | Génère les données (recettes, modèles…) dans `src/generated/` |

## Structure
- `src/main/java/com/stellarharvest/` — code du mod
- `src/main/resources/assets/stellarharvest/` — textures, modèles, langues
- `src/main/resources/data/stellarharvest/` — recettes, tags, loot tables
- `src/main/templates/META-INF/neoforge.mods.toml` — métadonnées (rempli depuis `gradle.properties`)
- `docs/` — notes de design et compatibilité ATM10

## Renommer le mod
Changer `mod_id`, `mod_name`, `mod_group_id` dans `gradle.properties`, la constante
`MOD_ID` et le package Java, et le dossier `assets/<mod_id>`.
