# Stellar Harvest — instructions pour Claude

Mod Minecraft de génération de ressources inspiré de *Dyson Sphere Project* : on envoie
des ressources / satellites dans l'espace pour extraire des minerais d'astéroïdes.
Conception de gameplay : voir `docs/DESIGN.md` (source de vérité, à tenir à jour).
Intégration modpack : voir `docs/ATM10_COMPAT.md`.

## Cible technique
- Minecraft **1.21.1**, **NeoForge 21.1.x** (ModDevGradle), Java **21**. Cible : modpack **All The Mods 10**, publication **CurseForge** (+ Modrinth).
- Ne jamais monter de version MC/NeoForge sans demande explicite.
- `mod_id` = `stellarharvest`, package racine `com.stellarharvest`. Nom provisoire.

## Commandes
- Build : `./gradlew build` → `build/libs/`
- Jeu de dev : `./gradlew runClient` / `./gradlew runServer`
- Datagen : `./gradlew runData` → `src/generated/resources/` (ne pas éditer à la main ; relancer après tout changement de recettes, modèles, langues, astéroïdes intégrés)
- Tests automatisés : `./gradlew runGameTestServer` (GameTests dans `com.stellarharvest.gametest`, gabarit `data/stellarharvest/structure/empty.nbt`)
- Mods de test en dev (`localRuntime`, jamais livrés) : Iron Furnaces, Powah (+ Cloth Config, GuideME), JEI. Pas de Mekanism (refusé par l'utilisateur). Versions Modrinth dans `gradle.properties`.
- Textures : `python tools/gen_textures.py .` ; sprites dessinés à la main (grilles de pixels) dans `tools/texture_concepts.py` (balise, icônes, drones). Pistes de design : `python tools/texture_concepts.py .` → `build/previews/`.
- Si `gradlew.bat` échoue dans l'environnement Claude (« -classpath requires class path specification » ou « Unable to establish loopback connection ») : lancer `java -jar gradle/wrapper/gradle-wrapper.jar <tâche>` avec `TMP`/`TEMP` sur un chemin court (ex. `E:\tmp`).

## Conventions de code
- Enregistrement via `DeferredRegister` dans des classes dédiées (`ModBlocks`, `ModItems`, `ModBlockEntities`, `ModMenus`, `ModCreativeTabs`…) sous `com.stellarharvest.registry`.
- Code client uniquement dans `com.stellarharvest.client` (jamais référencé depuis le code commun → crash serveur sinon).
- Recettes, modèles, blockstates, loot tables, tags et langues produits par **datagen** (`com.stellarharvest.datagen`), pas écrits à la main.
- Interop : tags communs `c:` (ex. `c:ores/iron`), énergie via `Capabilities.EnergyStorage` (FE), items via `Capabilities.ItemHandler`. Pas d'items d'autres mods en dur : passer par tags / dépendances optionnelles.
- Valeurs d'équilibrage dans la config serveur (`ModConfigSpec`) ou en datapack, jamais en constantes dispersées.
- Performance : pas de calcul lourd à chaque tick ; travailler par cycles (toutes les N ticks). Données globales (progression orbitale) en `SavedData`.
- Textes visibles : clés de traduction (`en_us` obligatoire, `fr_fr` bienvenu), jamais de texte en dur.

## Architecture (v1)
- `asteroid/` : astéroïdes = registre datapack `stellarharvest:asteroid` ; `AsteroidResolver` résout `#tag`/id → item (astéroïde masqué si absent).
- `orbit/` : `OrbitalData` (SavedData, par propriétaire) → `Fleet` ; `FleetMath` contient **toutes** les formules d'équilibrage ; `Owners` = point d'entrée unique pour la future mise à jour équipes.
- `block/` + `block/entity/` : lanceur (charge FE puis lance), receveur (cycle 1 s : production → attente énergie → tampon `OrbitalBuffer` stocké dans la `Fleet` → export ; le bloc ne garde que son énergie), terminal (écran via paquets, pas de menu), baie de ciblage (`TargetingArrayBlockEntity` = sous-classe du lanceur qui consomme les balises → +capacité de robots par astéroïde).
- `network/` : paquets terminal ; `client/` : écrans (dessinés sans texture) et handlers client-only.

## Vérification avant de dire « fini »
1. `./gradlew build` passe.
2. `./gradlew runGameTestServer` : tous les tests passent. Ajouter un GameTest pour toute nouvelle mécanique.
3. Pour du contenu visuel : `runClient` se lance sans erreur de modèle/texture dans le log.

## Workflow
- L'utilisateur parle français : répondre en français ; code, identifiants et commentaires en anglais.
- Committer seulement à la demande. Messages de commit en anglais.
- Toute décision de design validée par l'utilisateur → la reporter dans `docs/DESIGN.md`.
- Ne pas reprendre nom, textures ni code de Dyson Sphere Project (mécanique inspirée uniquement).
