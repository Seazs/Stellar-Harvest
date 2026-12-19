---
navigation:
  title: Capture Dish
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

# Capture Dish

Your drones send their cargo back in capsules; the receiver brakes them with a magnetic field, which is why every
item costs FE. Only one receiver per player is active (the last one placed, or sneak + use).

The <ItemLink id="stellarharvest:orbital_receiver" /> works on its own, but only takes in **tier 1 and 2**
resources. The capture dish takes in **every tier**, uses **half the FE per item** and exports through its item
ports.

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

## Building it

* **Base**: 3×3, two blocks high, of <ItemLink id="stellarharvest:machine_casing" />, with the
  <ItemLink id="stellarharvest:capture_dish_controller" /> in the middle of one side (either layer, screen
  facing out) and any number of <ItemLink id="stellarharvest:energy_port" /> and
  <ItemLink id="stellarharvest:item_port" /> on the outside.
* **Dish**: 5×5 <ItemLink id="stellarharvest:dish_panel" /> above the base, in steps: the center on top of the
  base, the next ring one block higher, the outer ring one more block higher.
* **Mast**: two <ItemLink id="stellarharvest:dish_mast" /> on the center panel, then the
  <ItemLink id="stellarharvest:dish_focus" />, which must see the sky.

Item ports push items into the inventories next to them, and pipes can pull from them. There is no filter: sort
with your logistics mod of choice.

<RecipeFor id="stellarharvest:capture_dish_controller" />
