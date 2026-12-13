# Design

## Vision
Inspiré de Dyson Sphere Project, mais on extrait des **minerais d'astéroïdes** au lieu d'énergie solaire.
Objectif d'équilibrage : une génération de ressources **capable de dépasser les meilleurs générateurs d'ATM10** une fois qu'on a envoyé assez de robots (investissement late-game massif).

## Décisions validées (2026-12-13)
1. **Un astéroïde par type de ressource.**
2. **Débloquer un astéroïde** : on fabrique une **balise de ciblage** avec le matériau qu'on veut automatiser, et on la lance. Une fois par ressource (et par équipe).
3. **Accélérer avec une flotte de robots** de minage envoyés en orbite : plus on en envoie, plus l'extraction est rapide.
4. **Affectation explicite de la flotte** (2026-12-13, remplace les poids) : pour chaque tier de robot, on choisit combien de robots travaillent sur chaque astéroïde débloqué (onglets par tier dans le terminal, boutons ±1/±10/±100, Auto, Vider). Les robots non affectés sont **libres** et ne minent rien. Un robot ne peut être affecté qu'à un astéroïde de tier ≤ au sien.
5. **Rendements décroissants sans plafond** : vitesse d'un astéroïde ≈ (puissance des robots affectés)^0,9 (exposant configurable, jusqu'à 2 pour récompenser les grosses flottes).
6. **Tiers de ressources** : chaque ressource a un tier (voir tableau).
7. **Tiers de robots** : un robot de tier N peut miner les ressources de tier ≤ N. Puissance ×3 à ×4 par tier ; un robot de tier élevé mine aussi plus vite les ressources de tier inférieur.
8. **Difficulté des crafts** (balises et robots) proportionnelle au tier.
9. **Trois blocs** :
   - **Lanceur** (FE) : lance balises et robots. Coût FE par lancement qui scale avec le tier ; **pas d'amélioration de lanceur nécessaire**, le coût FE suffit. v1 : bloc simple ; multibloc plus tard.
   - **Terminal de flotte** : petit bloc avec une interface dédiée pour voir et gérer la flotte (astéroïdes débloqués, robots par tier, répartition, débit).
   - **Receveur** (FE) : **un seul receveur pour toute la production** du propriétaire ; on transfère ensuite où on veut (pipes, AE2, RS…).
10. **Haut débit** : tampon virtuel, calculs par cycle (pas à chaque tick).
    - Le tampon (items livrés + production en attente d'énergie) est **stocké en orbite, avec la flotte**, pas dans le bloc : casser le receveur ne perd rien, un nouveau receveur actif y redonne accès (2026-12-13).
    - Lanceur : retirer l'objet en cours de charge **rend l'énergie** au lanceur (surplus au-delà de la capacité gardé en réserve pour le prochain lancement).
11. **Robots permanents** une fois en orbite.
12. **Ressource produite = la forme utilisée dans la majorité des crafts** : lingots, gemmes, poudre de redstone, charbon, **lingot de netherite** directement, etc.

## Progression par équipe
Décisions :
- La flotte **reste à l'équipe** quand un joueur la quitte.
- Fusion d'équipes : on **additionne** les flottes.
- La production **continue** quand l'équipe est hors ligne, tant que le receveur est chargé (comme les autres générateurs : chunk chargé via FTB Chunks). Pas de rattrapage hors chargement.

Plan de livraison : **v1 par joueur**, données indexées par un « ID de propriétaire » abstrait → la **mise à jour équipes** (FTB Teams, optionnel) ne fera que changer la source de cet ID.

## Énergie
- **Lanceur** : coût **par lancement**, payé avant le départ (charge progressive). Coût = base × 4^tier (balise ou robot). Ex. tier 1 ≈ 50 k FE, tier 6 ≈ 50 M FE.
- **Receveur** : coût **par item reçu**, selon le tier de la ressource (ex. 50 FE × 2^(tier-1) par item). Grosse flotte ⇒ grosse centrale requise. Sans assez d'énergie, le débit est bridé (la production attend dans le tampon, plafonné).
- Toutes les valeurs en config serveur.

## Tiers
**6 tiers**, comme Mystical Agriculture dans ATM10 (Inferium → Supremium + Insanium d'Agradditions).

| Tier | Matériau du robot | Ressources (v1) |
|---|---|---|
| 1 | fer | charbon, fer, cuivre, étain, zinc, aluminium, quartz, redstone, lapis |
| 2 | or | or, plomb, nickel, argent, osmium, uranium |
| 3 | diamant | diamant, émeraude, certus, fluorite, platine, iridium |
| 4 | netherite | netherite |
| 5 | allthemodium | allthemodium, vibranium |
| 6 | unobtainium + étoile du Nether | unobtainium |

Liste et tiers définis par **datapack** (`data/<ns>/stellarharvest/asteroid/*.json`), modifiables par les packmakers.

## Compatibilité hors ATM10
- Chaque astéroïde référence sa ressource par **tag commun** (`#c:ingots/osmium`…). Si le tag est vide (mod absent), l'astéroïde est simplement **masqué**.
- Si plusieurs items sont dans le tag, priorité aux namespaces listés en config (minecraft, alltheores…).
- Robots tiers 5 et 6 : recette de repli (blocs de netherite + étoile du Nether) quand allthemodium/unobtainium n'existent pas.

## Recettes
- **Balise de ciblage** : **au moins 4 blocs de stockage de la ressource** visée (tag `c:storage_blocks/<ressource>`). Proposition : 4 blocs aux coins + 4 matériaux du tier sur les côtés + un **noyau de ciblage** (composant commun) au centre.
  - Un seul item « balise », la ressource ciblée est stockée dedans → une recette générique qui marche pour toute ressource ajoutée par datapack.
  - Ressource sans bloc de stockage : ingrédient de remplacement défini dans le datapack.
- **Robots** : le matériau principal dépend du tier (tableau ci-dessus) + composants communs (circuits, propulseur…). Recettes en JSON, modifiables (KubeJS).

## Multibloc du lanceur (plus tard)
- Un **contrôleur** + une structure fixe de blocs de carcasse, vérifiée par le contrôleur.
- Énergie et items entrent par des **ports**.
- Rendu « formé » et animation de lancement dans une mise à jour ultérieure.

## Valeurs par défaut v1 (config serveur `stellarharvest-server.toml`)
- Vitesse d'un astéroïde : 0,01 item/s × puissance^0,9 / 2^(tier ressource − 1), où puissance = Σ robots affectés × 4^(tier robot − 1).
  Nerf validé le 2026-12-13 (avant : 0,05 × puissance^0,8), puis léger buff ×2 le même jour (0,005 → 0,01) avec l'arrivée de la capacité par balise.
  Repères (fer, robots T1) : 64 (1 balise) → 0,42/s · 100 → 0,63/s · 1 000 → 5/s · 10 000 → 40/s.
  Ex. 100 robots T1 sur le fer ≈ 2 lingots/s ; 1000 robots T6 répartis → milliers d'items/s.
- Lancement : 50 k FE × 4^(tier − 1) (T6 ≈ 51 M FE). Receveur : 50 FE × 2^(tier − 1) par item.
- Receveur : un seul actif par joueur (le dernier posé, ou accroupi + clic) ; pousse jusqu'à 64 stacks/s dans les inventaires adjacents, et s'extrait par tuyau/AE2.

## Périmètre v1 — implémenté (2026-12-13)
- Lanceur, terminal de flotte, receveur : **blocs simples**.
- Balise de ciblage (item unique paramétré par ressource), noyau de ciblage.
- Robots tiers 1 à 6.
- Liste ressources/tiers par datapack, valeurs en config serveur.
- Progression par joueur (prête pour les équipes).
- Hors v1 : multibloc, équipes FTB Teams, animations, intégrations JEI/Jade.

## Questions ouvertes
- [ ] Matériau du robot tier 6 (doit être au moins aussi rare que vibranium/unobtainium ?).
- [ ] Composants communs des robots et du noyau de ciblage.

## Liste des astéroïdes (2026-12-13)
- Reprend les ressources cultivables de **Mystical Agriculture + Agradditions** (et les ajouts d'ATM10 : azure silver, crimson iron, black quartz, xychorium, kivi, darkstone…), ~140 astéroïdes ; ceux dont l'item n'existe pas dans l'instance sont masqués.
- Correspondance des tiers : MA 1-3 → 1, MA 4 → 2, MA 5 → 3, netherite et MA 6 → 4, Allthemodium/Vibranium → 5, Unobtainium → 6.
- Mobs : un astéroïde produit le drop principal du mob (zombie → chair putréfiée, squelette → os, enderman → perle…).
- Exclus : essences propres à MA (inferium, soulium, élémentaires, expérience) et cultures à sorties multiples ambiguës (nature, teinture, corail, fleur mystique, entro, sky steel, bois inexploré, œuf de dragon).
- Balise : recette avec 4 blocs de stockage ; si le tag de bloc est vide, recette de repli avec la ressource elle-même.
- Icône de balise : cadre commun + forme par famille (lingot, gemme, poussière, roche, mob, étoile) teintée de la couleur de la ressource (champs `shape` / `color` du JSON d'astéroïde).

## Balises et capacité (2026-12-13)
- 4e bloc **Baie de ciblage** (Targeting Array) : on y insère les balises (automatisable). Elle se charge en FE (coût de lancement du tier de l'astéroïde) puis **consomme** la balise ; retirer la balise avant la fin rend l'énergie.
- La première balise d'un astéroïde le débloque ; **chaque balise ajoute 64 robots de capacité** (tous tiers confondus, config `robotsPerBeacon`). La capacité est définitive.
- Le lanceur orbital n'accepte plus que les drones.
- Pour produire plus : plus de balises (capacité) **et** des robots de tier plus élevé (puissance par robot) → il faut faire monter les deux.
- Affectation plafonnée à la capacité ; les robots au-delà (changement de config, anciens mondes) sont désaffectés en commençant par les tiers les plus faibles. Anciens mondes : chaque astéroïde débloqué compte pour 1 balise.
- Textures retenues : balise « cellule » (boîtier gris, fenêtre colorée par ressource), drone « fusée » à tête de foreuse. Style visé : AE2 / Refined Storage.
