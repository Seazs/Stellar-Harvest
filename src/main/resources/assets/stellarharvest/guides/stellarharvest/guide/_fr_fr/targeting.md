---
navigation:
  title: Baie de ciblage
  icon: stellarharvest:targeting_array
  position: 10
item_ids:
  - stellarharvest:targeting_array
  - stellarharvest:targeting_relay
  - stellarharvest:targeting_beacon
---

# Baie de ciblage

La <ItemLink id="stellarharvest:targeting_array" /> est une table holographique : placez des balises de ciblage
dans ses canaux de scan et donnez-lui des FE. Chaque scan terminé consomme la balise et trouve **un astéroïde**
d'une classe aléatoire (Fragment, Standard, Riche, Filon mère ou Légendaire) : les classes riches accueillent
plus de drones et minent plus vite.

<GameScene zoom="3" interactive={true}>
  <Block id="stellarharvest:machine_casing" x="2" y="0" z="3" />
  <Block id="stellarharvest:energy_port" x="2" y="0" z="4" />
  <Block id="stellarharvest:machine_casing" x="2" y="0" z="5" />
  <Block id="stellarharvest:machine_casing" x="3" y="0" z="3" />
  <Block id="stellarharvest:machine_casing" x="3" y="0" z="4" />
  <Block id="stellarharvest:targeting_array" x="3" y="0" z="5" p:facing="south" />
  <Block id="stellarharvest:machine_casing" x="4" y="0" z="3" />
  <Block id="stellarharvest:item_port" x="4" y="0" z="4" />
  <Block id="stellarharvest:machine_casing" x="4" y="0" z="5" />
  <Block id="stellarharvest:machine_casing" x="2" y="1" z="3" />
  <Block id="stellarharvest:machine_casing" x="2" y="1" z="4" />
  <Block id="stellarharvest:machine_casing" x="2" y="1" z="5" />
  <Block id="stellarharvest:machine_casing" x="3" y="1" z="3" />
  <Block id="stellarharvest:machine_casing" x="3" y="1" z="4" />
  <Block id="stellarharvest:machine_casing" x="3" y="1" z="5" />
  <Block id="stellarharvest:machine_casing" x="4" y="1" z="3" />
  <Block id="stellarharvest:machine_casing" x="4" y="1" z="4" />
  <Block id="stellarharvest:machine_casing" x="4" y="1" z="5" />
  <Block id="stellarharvest:dish_mast" x="0" y="0" z="5" />
  <Block id="stellarharvest:dish_mast" x="0" y="1" z="5" />
  <Block id="stellarharvest:targeting_relay" x="0" y="2" z="5" p:facing="south" />
  <Block id="stellarharvest:dish_mast" x="0" y="0" z="1" />
  <Block id="stellarharvest:dish_mast" x="0" y="1" z="1" />
  <Block id="stellarharvest:targeting_relay" x="0" y="2" z="1" p:facing="south" />
  <Block id="stellarharvest:dish_mast" x="3" y="0" z="0" />
  <Block id="stellarharvest:dish_mast" x="3" y="1" z="0" />
  <Block id="stellarharvest:targeting_relay" x="3" y="2" z="0" p:facing="south" />
  <Block id="stellarharvest:dish_mast" x="6" y="0" z="1" />
  <Block id="stellarharvest:dish_mast" x="6" y="1" z="1" />
  <Block id="stellarharvest:targeting_relay" x="6" y="2" z="1" p:facing="south" />
  <Block id="stellarharvest:dish_mast" x="6" y="0" z="5" />
  <Block id="stellarharvest:dish_mast" x="6" y="1" z="5" />
  <Block id="stellarharvest:targeting_relay" x="6" y="2" z="5" p:facing="south" />
</GameScene>

## Station et relais

Seule, la baie a **1 canal**. Pour en avoir plus, intégrez-la au milieu de la face avant d'une **station** : un
bloc 3×3 haut de deux blocs en <ItemLink id="stellarharvest:machine_casing" />, la baie au milieu de sa face avant,
écran vers l'extérieur. La baie devient alors un bloc plein et l'hologramme passe sur le toit de la station, en
beaucoup plus grand. Un <ItemLink id="stellarharvest:energy_port" /> et un <ItemLink id="stellarharvest:item_port" />
peuvent remplacer des boîtiers de la couche du bas, pour amener FE et balises par l'arrière.

Autour de la station, chaque <ItemLink id="stellarharvest:targeting_relay" /> posé sur l'un de ses
**5 emplacements**, sur un poteau de **deux** <ItemLink id="stellarharvest:dish_mast" />, à ciel ouvert, ajoute
**un canal** : avec les 5 relais, **6 canaux**. Les relais comptés deviennent de petites paraboles qui pointent
toutes vers le même point du ciel pendant les scans.

Les emplacements forment un fer à cheval autour de la station, ouvert du côté de l'écran de la baie, tous au
niveau de la baie : un de chaque côté près de l'avant, un à chaque coin arrière, et un derrière le milieu. La
scène ci-dessus montre la station complète.

Si un relais (ou un bloc de la station) est retiré, les canaux qu'il débloquait se mettent en pause (leur énergie
est rendue) et leurs balises peuvent toujours être reprises.

<RecipeFor id="stellarharvest:targeting_array" />
<RecipeFor id="stellarharvest:targeting_relay" />
<RecipeFor id="stellarharvest:dish_mast" />
