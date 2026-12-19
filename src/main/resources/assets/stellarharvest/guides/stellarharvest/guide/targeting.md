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

<GameScene zoom="4" interactive={true}>
  <Block id="stellarharvest:targeting_array" x="2" y="0" z="2" p:facing="south" />
  <Block id="stellarharvest:targeting_relay" x="0" y="0" z="2" p:facing="south" />
  <Block id="stellarharvest:targeting_relay" x="0" y="0" z="0" p:facing="south" />
  <Block id="stellarharvest:targeting_relay" x="2" y="0" z="0" p:facing="south" />
  <Block id="stellarharvest:targeting_relay" x="4" y="0" z="0" p:facing="south" />
  <Block id="stellarharvest:targeting_relay" x="4" y="0" z="2" p:facing="south" />
</GameScene>

## Relays

The array has **1 channel**. Each <ItemLink id="stellarharvest:targeting_relay" /> standing on one of its
**5 slots**, under the open sky, adds **one channel**: with all 5 relays, **6 channels**.

The slots form a horseshoe two blocks away from the array, on its level, open on the side of its screen: one on
each side, and three along the back (the two back corners and the middle). The scene above shows all five.

If a relay is removed, the channel it unlocked pauses (its energy is refunded) and its beacon can still be taken
out.

<RecipeFor id="stellarharvest:targeting_array" />
<RecipeFor id="stellarharvest:targeting_relay" />
