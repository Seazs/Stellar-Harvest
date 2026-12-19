---
navigation:
  title: Launch Pad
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

# Launch Pad

The single-block <ItemLink id="stellarharvest:orbital_launcher" /> launches drones up to **tier 2**. Higher
tiers need a launch pad, whose **service tower** sets the highest drone tier it can launch.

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

## Building it

* A **5×5 pad** in front of the <ItemLink id="stellarharvest:launch_pad_controller" />: the controller is the
  middle of one edge, its screen facing out.
* The **center** is a <ItemLink id="stellarharvest:launch_well" />.
* Every other cell is a <ItemLink id="stellarharvest:launch_plate" /> (plain or hazard-striped), or an
  <ItemLink id="stellarharvest:energy_port" /> / <ItemLink id="stellarharvest:item_port" /> on the edge.
* Optional: a **service tower** on any corner: segments of **one** material, topped by a
  <ItemLink id="stellarharvest:service_tower_cap" />.

Feed FE and drones through the controller or the ports. The structure is checked every second.

## Service tower

The max drone tier is the segments' material, and each tier needs one more floor
(tier = min(material, floors − 1)):

| Tower | Floors | Max drone tier |
| --- | --- | --- |
| none | - | 1 |
| Copper | 3 | 2 |
| Steel | 4 | 3 |
| Allthemodium | 5 | 4 |
| Vibranium | 6 | 5 |
| Unobtainium | 7 | 6 |

To upgrade, rebuild the tower higher with the next material.

<RecipeFor id="stellarharvest:launch_pad_controller" />
<RecipeFor id="stellarharvest:service_tower_copper" />
