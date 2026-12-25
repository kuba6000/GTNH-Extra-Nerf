---
ore_ids:
  - ingotWroughtIron
  - dustWroughtIron
  - ingotCastIron
  - dustCastIron
  - ingotPigIron
  - dustPigIron
  - ingotOvercarburizedIron
  - dustOvercarburizedIron
navigation:
  title: Carbon, Calcite and products
  parent: index.md
  icon: minecraft:coal
  position: 20
---

# Carbon, Calcite and products

The bath accepts the metals below as ingots or full dusts, including Magnetic Iron and Magnetic Steel, which count as Iron and Steel.

&nbsp;

## Reading C/Fe

The controller shows carbon relative to iron:

- <Color color="#89DCEB">144 mB of metal</Color> counts as one iron ingot equivalent
- <Color color="#CBA6F7">100 carbon units</Color> count as one carbon ingot equivalent

For example, 100 Iron Ingots and 1 Coke give <Color color="#CBA6F7">1% C/Fe</Color> before carbon loss. At Steel's reference composition, casting <Color color="#89DCEB">144 mB</Color> removes <Color color="#CBA6F7">1 carbon unit</Color>.

&nbsp;

## Composition bands

| Product | &nbsp;C/Fe shown by the controller | &nbsp;Carbon units carried by one output ingot |
| --- | --- | --- |
| Iron | &nbsp;<Color color="#CBA6F7">Exactly 0%</Color> | &nbsp;<Color color="#CBA6F7">0</Color> |
| Wrought Iron | &nbsp;<Color color="#CBA6F7">Above 0%, up to and including 0.2%</Color> | &nbsp;<Color color="#CBA6F7">0.2</Color> |
| Steel | &nbsp;<Color color="#CBA6F7">Above 0.2%, below 2%</Color> | &nbsp;<Color color="#CBA6F7">1</Color> |
| Cast Iron | &nbsp;<Color color="#CBA6F7">At least 2%, below 3.5%</Color> | &nbsp;<Color color="#CBA6F7">2.75</Color> |
| Pig Iron | &nbsp;<Color color="#CBA6F7">At least 3.5%, below 4.5%</Color> | &nbsp;<Color color="#CBA6F7">4</Color> |
| Overcarburized Iron | &nbsp;<Color color="#CBA6F7">At least 4.5%</Color> | &nbsp;<Color color="#CBA6F7">4.5</Color> |

Each ingot you tap takes its reference amount of carbon with it. If that differs from the bath's current mix, the metal left behind changes composition, with a smaller change per ingot in a larger bath.

&nbsp;

## Carbon additives

Use Coal and Charcoal items or full dusts, and registered Coke fuel items.

| Additive | &nbsp;Carbon units per item | &nbsp;Impurity units per item |
| --- | --- | --- |
| Coke | &nbsp;<Color color="#CBA6F7">100</Color> | &nbsp;<Color color="#F38BA8">1</Color> |
| Coal | &nbsp;<Color color="#CBA6F7">100</Color> | &nbsp;<Color color="#F38BA8">5</Color> |
| Charcoal | &nbsp;<Color color="#CBA6F7">80</Color> | &nbsp;<Color color="#F38BA8">10</Color> |
| Cactus Coke | &nbsp;<Color color="#CBA6F7">25</Color> | &nbsp;<Color color="#F38BA8">1</Color> |
| Sugar Coke | &nbsp;<Color color="#CBA6F7">25</Color> | &nbsp;<Color color="#F38BA8">1</Color> |

Carbon additives enter the bath directly from the input bus and don't require melting.

&nbsp;

## Material reference batches

Each ratio gives **metal ingots : additive items** for the smallest batch you can measure in whole items. If the full batch won't fit, feed it a little at a time.

| Product | &nbsp;Coal or Coke | &nbsp;Charcoal | &nbsp;Cactus or Sugar Coke |
| --- | --- | --- | --- |
| Wrought Iron | &nbsp;<Color color="#89DCEB">500 : 1</Color> | &nbsp;<Color color="#89DCEB">400 : 1</Color> | &nbsp;<Color color="#89DCEB">125 : 1</Color> |
| Steel | &nbsp;<Color color="#89DCEB">100 : 1</Color> | &nbsp;<Color color="#89DCEB">80 : 1</Color> | &nbsp;<Color color="#89DCEB">25 : 1</Color> |
| Cast Iron | &nbsp;<Color color="#89DCEB">400 : 11</Color> | &nbsp;<Color color="#89DCEB">320 : 11</Color> | &nbsp;<Color color="#89DCEB">100 : 11</Color> |
| Pig Iron | &nbsp;<Color color="#89DCEB">25 : 1</Color> | &nbsp;<Color color="#89DCEB">20 : 1</Color> | &nbsp;<Color color="#89DCEB">25 : 4</Color> |
| Overcarburized Iron | &nbsp;<Color color="#89DCEB">200 : 9</Color> | &nbsp;<Color color="#89DCEB">160 : 9</Color> | &nbsp;<Color color="#89DCEB">50 : 9</Color> |

NEI shows Calcite and slag amounts.

&nbsp;

## Calcite and slag

One Calcite Dust supplies <Color color="#89DCEB">20 binding units</Color>. At <Color color="#FAB387">1700 K or above</Color>, each unit binds one impurity and produces <Color color="#89DCEB">32 mB of slag</Color>.

Drain the [slag reserve](operation.md#slag-reserve) to leave room for binding.

| Additive | &nbsp;Calcite Dust consumed per item | &nbsp;Slag produced per item |
| --- | --- | --- |
| Coke | &nbsp;<Color color="#A6E3A1">0.05</Color> | &nbsp;<Color color="#89DCEB">32 mB</Color> |
| Coal | &nbsp;<Color color="#A6E3A1">0.25</Color> | &nbsp;<Color color="#89DCEB">160 mB</Color> |
| Charcoal | &nbsp;<Color color="#A6E3A1">0.5</Color> | &nbsp;<Color color="#89DCEB">320 mB</Color> |
| Cactus Coke | &nbsp;<Color color="#A6E3A1">0.05</Color> | &nbsp;<Color color="#89DCEB">32 mB</Color> |
| Sugar Coke | &nbsp;<Color color="#A6E3A1">0.05</Color> | &nbsp;<Color color="#89DCEB">32 mB</Color> |

You can feed a whole Calcite Dust even if you only need one binding unit, because the bath keeps the rest for later.

<strong>Metal tapping requires zero unbound impurities.</strong> Keep Calcite stocked and drain slag through a high tap. Cast <Color color="#89DCEB">144 mB</Color> into one Slag Dust in a Fluid Solidifier with circuit <Color color="#89DCEB">1</Color>.

&nbsp;

## Lowering the carbon content

Each <Color color="#89DCEB">32 mB of Oxygen</Color> removes <Color color="#CBA6F7">1 carbon unit</Color> when it contacts liquid metal. The flow limit increases by <Color color="#89DCEB">20 mB/s</Color> for every full <Color color="#F9E2AF">60 EU/t</Color> of melting power.

At <Color color="#F9E2AF">120 EU/t</Color>, the limit is <Color color="#89DCEB">40 mB/s</Color>, removing up to <Color color="#CBA6F7">1.25 carbon units per second</Color>. If you leave the oxygen supply on after the carbon runs out, oxygen keeps flowing at the same rate.
