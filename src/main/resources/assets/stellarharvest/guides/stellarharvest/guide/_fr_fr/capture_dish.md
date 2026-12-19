---
navigation:
  title: Parabole de capture
  icon: stellarharvest:capture_dish_controller
  position: 30
item_ids:
  - stellarharvest:orbital_receiver
  - stellarharvest:capture_dish_controller
  - stellarharvest:machine_casing
  - stellarharvest:dish_panel
  - stellarharvest:dish_mast
  - stellarharvest:dish_focus
  - stellarharvest:energy_port
  - stellarharvest:item_port
---

# Parabole de capture

Vos drones renvoient leur cargaison dans des capsules ; le receveur les freine avec un champ magnétique, c'est
pourquoi chaque objet coûte des FE. Un seul receveur par joueur est actif (le dernier posé, ou accroupi + clic).

Le <ItemLink id="stellarharvest:orbital_receiver" /> fonctionne seul, mais ne reçoit que les ressources de
**tier 1 et 2**. La parabole de capture reçoit **tous les tiers**, consomme **moitié moins de FE par objet** et
exporte par ses ports d'objets.

<GameScene zoom="3" interactive={true}>
  <Block id="stellarharvest:machine_casing" x="1" y="0" z="1" />
  <Block id="stellarharvest:machine_casing" x="2" y="0" z="1" />
  <Block id="stellarharvest:machine_casing" x="3" y="0" z="1" />
  <Block id="stellarharvest:machine_casing" x="1" y="0" z="2" />
  <Block id="stellarharvest:machine_casing" x="2" y="0" z="2" />
  <Block id="stellarharvest:energy_port" x="3" y="0" z="2" />
  <Block id="stellarharvest:machine_casing" x="1" y="0" z="3" />
  <Block id="stellarharvest:item_port" x="2" y="0" z="3" />
  <Block id="stellarharvest:machine_casing" x="3" y="0" z="3" />
  <Block id="stellarharvest:machine_casing" x="1" y="1" z="1" />
  <Block id="stellarharvest:machine_casing" x="2" y="1" z="1" />
  <Block id="stellarharvest:machine_casing" x="3" y="1" z="1" />
  <Block id="stellarharvest:machine_casing" x="1" y="1" z="2" />
  <Block id="stellarharvest:machine_casing" x="2" y="1" z="2" />
  <Block id="stellarharvest:item_port" x="3" y="1" z="2" />
  <Block id="stellarharvest:machine_casing" x="1" y="1" z="3" />
  <Block id="stellarharvest:capture_dish_controller" x="2" y="1" z="3" p:facing="south" />
  <Block id="stellarharvest:machine_casing" x="3" y="1" z="3" />
  <Block id="stellarharvest:dish_panel" x="2" y="2" z="2" />
  <Block id="stellarharvest:dish_panel" x="1" y="3" z="1" />
  <Block id="stellarharvest:dish_panel" x="2" y="3" z="1" />
  <Block id="stellarharvest:dish_panel" x="3" y="3" z="1" />
  <Block id="stellarharvest:dish_panel" x="1" y="3" z="2" />
  <Block id="stellarharvest:dish_panel" x="3" y="3" z="2" />
  <Block id="stellarharvest:dish_panel" x="1" y="3" z="3" />
  <Block id="stellarharvest:dish_panel" x="2" y="3" z="3" />
  <Block id="stellarharvest:dish_panel" x="3" y="3" z="3" />
  <Block id="stellarharvest:dish_panel" x="0" y="4" z="0" />
  <Block id="stellarharvest:dish_panel" x="1" y="4" z="0" />
  <Block id="stellarharvest:dish_panel" x="2" y="4" z="0" />
  <Block id="stellarharvest:dish_panel" x="3" y="4" z="0" />
  <Block id="stellarharvest:dish_panel" x="4" y="4" z="0" />
  <Block id="stellarharvest:dish_panel" x="0" y="4" z="1" />
  <Block id="stellarharvest:dish_panel" x="4" y="4" z="1" />
  <Block id="stellarharvest:dish_panel" x="0" y="4" z="2" />
  <Block id="stellarharvest:dish_panel" x="4" y="4" z="2" />
  <Block id="stellarharvest:dish_panel" x="0" y="4" z="3" />
  <Block id="stellarharvest:dish_panel" x="4" y="4" z="3" />
  <Block id="stellarharvest:dish_panel" x="0" y="4" z="4" />
  <Block id="stellarharvest:dish_panel" x="1" y="4" z="4" />
  <Block id="stellarharvest:dish_panel" x="2" y="4" z="4" />
  <Block id="stellarharvest:dish_panel" x="3" y="4" z="4" />
  <Block id="stellarharvest:dish_panel" x="4" y="4" z="4" />
  <Block id="stellarharvest:dish_mast" x="2" y="3" z="2" />
  <Block id="stellarharvest:dish_mast" x="2" y="4" z="2" />
  <Block id="stellarharvest:dish_focus" x="2" y="5" z="2" />
</GameScene>

## Construction

* **Socle** : 3×3 sur deux de haut, en <ItemLink id="stellarharvest:machine_casing" />, avec le
  <ItemLink id="stellarharvest:capture_dish_controller" /> au milieu d'un côté (l'une ou l'autre couche, écran
  vers l'extérieur) et autant de <ItemLink id="stellarharvest:energy_port" /> et de
  <ItemLink id="stellarharvest:item_port" /> que voulu à l'extérieur.
* **Parabole** : 5×5 <ItemLink id="stellarharvest:dish_panel" /> au-dessus du socle, en gradins : le centre
  sur le socle, l'anneau suivant un bloc plus haut, l'anneau extérieur encore un bloc plus haut.
* **Mât** : deux <ItemLink id="stellarharvest:dish_mast" /> sur le panneau central, puis le
  <ItemLink id="stellarharvest:dish_focus" />, qui doit voir le ciel.

Les ports d'objets poussent les objets dans les inventaires voisins, et les tuyaux peuvent les extraire. Pas de
filtre : triez avec le mod de logistique de votre choix.

<RecipeFor id="stellarharvest:capture_dish_controller" />
