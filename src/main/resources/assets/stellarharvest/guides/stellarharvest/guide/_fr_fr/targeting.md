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

<GameScene zoom="4" interactive={true}>
  <Block id="stellarharvest:targeting_array" x="2" y="0" z="2" p:facing="south" />
  <Block id="stellarharvest:targeting_relay" x="0" y="0" z="2" p:facing="south" />
  <Block id="stellarharvest:targeting_relay" x="0" y="0" z="0" p:facing="south" />
  <Block id="stellarharvest:targeting_relay" x="2" y="0" z="0" p:facing="south" />
  <Block id="stellarharvest:targeting_relay" x="4" y="0" z="0" p:facing="south" />
  <Block id="stellarharvest:targeting_relay" x="4" y="0" z="2" p:facing="south" />
</GameScene>

## Relais

La baie a **1 canal**. Chaque <ItemLink id="stellarharvest:targeting_relay" /> posé sur l'un de ses
**5 emplacements**, à ciel ouvert, ajoute **un canal** : avec les 5 relais, **6 canaux**.

Les emplacements forment un fer à cheval à deux blocs de la baie, à son niveau, ouvert du côté de son écran : un
de chaque côté, et trois à l'arrière (les deux coins arrière et le milieu). La scène ci-dessus montre les cinq.

Si un relais est retiré, le canal qu'il débloquait se met en pause (son énergie est rendue) et sa balise peut
toujours être reprise.

<RecipeFor id="stellarharvest:targeting_array" />
<RecipeFor id="stellarharvest:targeting_relay" />
