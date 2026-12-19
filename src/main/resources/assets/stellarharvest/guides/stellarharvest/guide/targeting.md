---
navigation:
  title: Targeting Array
  icon: stellarharvest:targeting_array
  position: 10
item_ids:
  - stellarharvest:targeting_array
  - stellarharvest:targeting_relay
  - stellarharvest:targeting_beacon
---

# Targeting Array

The <ItemLink id="stellarharvest:targeting_array" /> is a holographic table: put targeting beacons in its scan
channels and give it FE. Each finished scan consumes the beacon and finds **one asteroid** of a random class
(Fragment, Standard, Rich, Motherlode or Legendary): richer classes hold more drones and mine faster.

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

## Station and relays

Alone, the array has **1 channel**. To get more, build it into the front middle of a **station**: a 3×3, two
blocks high box of <ItemLink id="stellarharvest:machine_casing" /> with the array in the middle of its front face,
screen out. The array then becomes a full block and the hologram moves to the station's roof, much bigger. An
<ItemLink id="stellarharvest:energy_port" /> and an <ItemLink id="stellarharvest:item_port" /> may replace casings
of the lower layer, to feed FE and beacons from behind.

Around the station, each <ItemLink id="stellarharvest:targeting_relay" /> standing on one of its **5 slots**, on a
pole of **two** <ItemLink id="stellarharvest:dish_mast" />, under the open sky, adds **one channel**: with all 5
relays, **6 channels**. Counted relays turn into small dishes that all slew to the same point of the sky while
the array scans.

The slots form a horseshoe around the station, open on the side of the array's screen, all on the array's level:
one on each side next to the front, one at each back corner, and one behind the middle. The scene above shows the
whole station.

If a relay (or a block of the station) is removed, the channels it unlocked pause (their energy is refunded) and
their beacons can still be taken out.

<RecipeFor id="stellarharvest:targeting_array" />
<RecipeFor id="stellarharvest:targeting_relay" />
<RecipeFor id="stellarharvest:dish_mast" />
