---
navigation:
  title: Pas de tir
  icon: stellarharvest:launch_pad_controller
  position: 20
item_ids:
  - stellarharvest:orbital_launcher
  - stellarharvest:launch_pad_controller
  - stellarharvest:launch_plate
  - stellarharvest:launch_plate_hazard
  - stellarharvest:launch_well
  - stellarharvest:service_tower_copper
  - stellarharvest:service_tower_steel
  - stellarharvest:service_tower_allthemodium
  - stellarharvest:service_tower_vibranium
  - stellarharvest:service_tower_unobtainium
  - stellarharvest:service_tower_cap
---

# Pas de tir

Le <ItemLink id="stellarharvest:orbital_launcher" /> en un bloc lance les drones jusqu'au **tier 2**. Au-delà,
il faut un pas de tir, dont la **tour de service** fixe le tier maximal des drones lancés.

<GameScene zoom="3" interactive={true}>
  <Block id="stellarharvest:launch_plate_hazard" x="0" y="0" z="0" />
  <Block id="stellarharvest:launch_plate_hazard" x="1" y="0" z="0" />
  <Block id="stellarharvest:launch_plate_hazard" x="2" y="0" z="0" />
  <Block id="stellarharvest:launch_plate_hazard" x="3" y="0" z="0" />
  <Block id="stellarharvest:launch_plate_hazard" x="4" y="0" z="0" />
  <Block id="stellarharvest:launch_plate_hazard" x="0" y="0" z="1" />
  <Block id="stellarharvest:launch_plate" x="1" y="0" z="1" />
  <Block id="stellarharvest:launch_plate" x="2" y="0" z="1" />
  <Block id="stellarharvest:launch_plate" x="3" y="0" z="1" />
  <Block id="stellarharvest:energy_port" x="4" y="0" z="1" />
  <Block id="stellarharvest:launch_plate_hazard" x="0" y="0" z="2" />
  <Block id="stellarharvest:launch_plate" x="1" y="0" z="2" />
  <Block id="stellarharvest:launch_well" x="2" y="0" z="2" />
  <Block id="stellarharvest:launch_plate" x="3" y="0" z="2" />
  <Block id="stellarharvest:launch_plate_hazard" x="4" y="0" z="2" />
  <Block id="stellarharvest:launch_plate_hazard" x="0" y="0" z="3" />
  <Block id="stellarharvest:launch_plate" x="1" y="0" z="3" />
  <Block id="stellarharvest:launch_plate" x="2" y="0" z="3" />
  <Block id="stellarharvest:launch_plate" x="3" y="0" z="3" />
  <Block id="stellarharvest:item_port" x="4" y="0" z="3" />
  <Block id="stellarharvest:launch_plate_hazard" x="0" y="0" z="4" />
  <Block id="stellarharvest:launch_plate_hazard" x="1" y="0" z="4" />
  <Block id="stellarharvest:launch_pad_controller" x="2" y="0" z="4" p:facing="south" />
  <Block id="stellarharvest:launch_plate_hazard" x="3" y="0" z="4" />
  <Block id="stellarharvest:launch_plate_hazard" x="4" y="0" z="4" />
  <Block id="stellarharvest:service_tower_copper" x="0" y="1" z="0" />
  <Block id="stellarharvest:service_tower_copper" x="0" y="2" z="0" />
  <Block id="stellarharvest:service_tower_copper" x="0" y="3" z="0" />
  <Block id="stellarharvest:service_tower_cap" x="0" y="4" z="0" />
</GameScene>

## Construction

* Une **dalle 5×5** devant le <ItemLink id="stellarharvest:launch_pad_controller" /> : le contrôleur est au
  milieu d'un bord, son écran vers l'extérieur.
* Le **centre** est un <ItemLink id="stellarharvest:launch_well" />.
* Toutes les autres cases sont des <ItemLink id="stellarharvest:launch_plate" /> (simples ou balisées), ou des
  <ItemLink id="stellarharvest:energy_port" /> / <ItemLink id="stellarharvest:item_port" /> sur le bord.
* En option : une **tour de service** sur un coin : des segments d'**un seul** matériau, coiffés d'un
  <ItemLink id="stellarharvest:service_tower_cap" />.

Les FE et les drones entrent par le contrôleur ou par les ports. La structure est vérifiée chaque seconde.

## Tour de service

Le tier max des drones est celui du matériau des segments, et chaque tier demande un étage de plus
(tier = min(matériau, étages − 1)) :

| Tour | Étages | Tier max des drones |
| --- | --- | --- |
| aucune | - | 1 |
| Cuivre | 3 | 2 |
| Acier | 4 | 3 |
| Allthemodium | 5 | 4 |
| Vibranium | 6 | 5 |
| Unobtainium | 7 | 6 |

Pour monter de tier, reconstruisez la tour plus haute avec le matériau suivant.

<RecipeFor id="stellarharvest:launch_pad_controller" />
<RecipeFor id="stellarharvest:service_tower_copper" />
