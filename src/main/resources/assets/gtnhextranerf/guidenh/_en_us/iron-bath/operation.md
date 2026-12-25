---
item_ids:
  - gregtech:gt.blockmachines 32411-32425
navigation:
  title: Power, tapping and automation
  parent: index.md
  icon: gregtech:gt.blockmachines:32411
  position: 30
---

# Power, tapping and automation

## Scaling production

The furnace takes <Color color="#89DCEB">1 to 8 energy hatches</Color>, so you can increase production by raising the voltage or adding more amps at the same tier.

Higher-tier energy hatches give normal [EBF overclocks](gregtech:multiblocks/electric_blast_furnace.md): <Color color="#A6E3A1">2x melting speed</Color> for <Color color="#F9E2AF">4x power</Color>. More amps at the same tier add **parallel**: you melt more items for the same EU per item.

To find your coil bonuses, add <Color color="#FAB387">100 K</Color> per voltage tier above LV to the coil's heat rating, then compare the result with the <Color color="#FAB387">1700 K</Color> melting requirement:

- Every full <Color color="#FAB387">900 K</Color> of excess heat cuts the remaining EU cost by <Color color="#A6E3A1">5%</Color>
- Every full <Color color="#FAB387">1800 K</Color> replaces one available normal overclock with a **perfect overclock**: <Color color="#A6E3A1">4x speed</Color> for <Color color="#F9E2AF">4x power</Color>

These bonuses do not depend on the bath's current temperature or its temperature ceiling.

&nbsp;

## Coil capacity

Cupronickel holds <Color color="#89DCEB">512 ingots</Color>. Each coil upgrade doubles capacity and raises the ceiling by <Color color="#FAB387">900 K</Color>.

| Coils | &nbsp;Total capacity, ingots | &nbsp;Metal limit, ingots | &nbsp;Temperature ceiling |
| --- | --- | --- | --- |
| Cupronickel | &nbsp;<Color color="#89DCEB">512</Color> | &nbsp;<Color color="#89DCEB">496</Color> | &nbsp;<Color color="#FAB387">2200 K</Color> |
| Kanthal | &nbsp;<Color color="#89DCEB">1024</Color> | &nbsp;<Color color="#89DCEB">992</Color> | &nbsp;<Color color="#FAB387">3100 K</Color> |
| Nichrome | &nbsp;<Color color="#89DCEB">2048</Color> | &nbsp;<Color color="#89DCEB">1984</Color> | &nbsp;<Color color="#FAB387">4000 K</Color> |
| TPV-Alloy | &nbsp;<Color color="#89DCEB">4096</Color> | &nbsp;<Color color="#89DCEB">3968</Color> | &nbsp;<Color color="#FAB387">4900 K</Color> |

### Slag reserve

Metal in the bath and heating queue can fill <Color color="#89DCEB">31/32 of the tank</Color>, leaving <Color color="#89DCEB">1/32</Color> for slag. Carbon can still be added at the metal limit. Drain slag to leave room for binding impurities.

### Calcite reserve

Cupronickel stores <Color color="#89DCEB">180 binding units</Color>, plus <Color color="#89DCEB">160</Color> per coil upgrade. The input bus supplies 20 units per Calcite Dust. If you switch to lower-tier coils, you keep the stored Calcite, but the bus won't add more until the reserve drops below the new limit.

&nbsp;

## Where the power goes

The **bath temperature** on the controller tells you how hot the metal is now, which matters for melting, freezing and carbon loss. Overclocks use the coil's heat rating even when the bath is cold.

As long as the bath is warmer than 300 K, the furnace first spends power to replace heat lost through the walls. Incoming items then share the available melting power equally, and any power left over heats the shell and its contents. Once the bath reaches its maximum temperature and there are no items left to melt, the furnace only draws enough power to cover heat loss.

Each item joins the bath as 144 mB of liquid at 1700 K, so feeding a hotter bath can make the thermometer drop even while the furnace is drawing power.

At **1700 K**, the temperature stays still while metal and slag melt or freeze. The tank tooltip shows how much is already liquid, so you can tell how much has melted without waiting for the temperature to rise.

### How much EU to melt one ingot

The base cost to turn one cold ingot into **144 mB** of molten metal is **24,000 EU** before coil bonuses, overclocks and losses. In heat units, it takes **28,000** to bring the ingot from 300 K to 1700 K and another **36,000** to melt it.

For example, start with a hot **2200 K** bath, Cupronickel coils, basic casings and no maintenance issues. With two LV energy hatches supplying **120 EU/t**, the walls take **30 EU/t**, leaving **90 EU/t** for a single incoming ingot. Basic casings lose 10% of that melting power, so the ingot takes about **15 seconds** to melt and the whole furnace draws about **35,600 EU** in that time. This example starts with the bath already hot and ends when the ingot joins it.

### Can one LV energy hatch melt an ingot?

With one ordinary LV energy hatch the furnace uses only **1 amp (30 EU/t of usable power)**. It can melt incoming metal while the bath is cooler, but near **2200 K** a basic Cupronickel furnace spends all **30 EU/t** on heat loss, so melting stops. With fully reinforced walls and no maintenance issues, heat loss at 2200 K falls to **15 EU/t**, leaving **15 EU/t** for melting even with one hatch.

For a starter furnace with basic walls, use **two LV energy hatches** supplied with **4 amps total**. That gives the furnace **120 EU/t**, as in the example above.

### Planning the power supply

The coils set the maximum temperature, and the furnace heats toward it whenever it has power to spare.

With basic casings and all maintenance fixed, covering heat loss at maximum temperature costs **30 EU/t** with Cupronickel, **60 EU/t** with Kanthal and **120 EU/t** with Nichrome. Each coil upgrade doubles that cost, while fully reinforced walls cut it in half. Extra energy hatches let the furnace heat up faster without making it more expensive to keep hot.

Below the maximum, the cost is **loss at maximum × (bath temperature − 300) / (maximum temperature − 300)**. For example, at **1250 K**, a Cupronickel bath with basic walls spends **15 EU/t** on heat loss, leaving **105 EU/t** of a **120 EU/t** supply to melt items or keep heating the bath toward **2200 K**.

Switching off stops intake, heating and tapping. For any heat loss the furnace cannot pay for, the bath loses **2x** that much stored heat. A full bath stores more heat, so its temperature drops more slowly than an empty bath at the same temperature.

### How much EU to reheat a bath

With all maintenance fixed, each EU spent heating the bath adds **2.4 heat units** with basic casings or about **2.53** with fully reinforced walls. These numbers include the power lost during heating and melting: **10%** with basic walls or **5%** with fully reinforced walls.

- To raise the temperature by **1 K**, count **91.43 heat units** for the shell plus **20** for every 144 mB of metal or slag.
- At **1700 K**, melting 144 mB of solid metal or slag takes another **36,000 heat units**.

For example, heating 100 molten ingots from 1800 K to 1900 K with basic casings takes about **87,100 EU**, plus the EU spent on heat loss while it warms up. The [overclocks and coil discounts](#scaling-production) apply only to new items from the input bus. If metal freezes in the bath, more power will melt it again faster, but the furnace gets the same heat per EU regardless of coil tier.

&nbsp;

## Natural carbon loss

Only liquid metal loses carbon, at the rate shown below for each molten ingot. A hotter bath burns carbon faster, but two baths at the same temperature lose the same amount per molten ingot, whatever their tier.

| Bath temperature | &nbsp;Carbon units lost per molten ingot per second |
| --- | --- |
| <Color color="#FAB387">1700 K</Color> | &nbsp;<Color color="#CBA6F7">0.001</Color> |
| <Color color="#FAB387">1800 K</Color> | &nbsp;<Color color="#CBA6F7">0.002</Color> |
| <Color color="#FAB387">2200 K</Color> | &nbsp;<Color color="#CBA6F7">0.004</Color> |
| <Color color="#FAB387">Above 2200 K</Color> | &nbsp;<Color color="#CBA6F7">0.004 times sqrt(temperature / 2200)</Color> |

Between the listed temperatures, the rate rises linearly.

&nbsp;

## Tapping

Each Bath Tapping Hatch covers one of five equal vertical bands, each 20% of the tank height. Metal sits below slag.

| Height above controller | &nbsp;Tank band |
| --- | --- |
| 3 blocks | &nbsp;<Color color="#89DCEB">0-20%</Color> |
| 4 blocks | &nbsp;<Color color="#89DCEB">20-40%</Color> |
| 5 blocks | &nbsp;<Color color="#89DCEB">40-60%</Color> |
| 6 blocks | &nbsp;<Color color="#89DCEB">60-80%</Color> |
| 7 blocks | &nbsp;<Color color="#89DCEB">80-100%</Color> |

If the band contains liquid slag, the hatch pours it first, even if the metal below still has impurities.

&nbsp;

## Amount and redstone controls

**Amount** sets the size of one **batch**, which the hatch pours in smaller **steps**. Only the hatch tier sets the limit per step, so lowering Amount gives you a smaller batch without slowing down each pour.

| Hatch tier | &nbsp;Maximum batch | &nbsp;Maximum per step |
| --- | --- | --- |
| LV | &nbsp;144 mB | &nbsp;15 mB |
| MV | &nbsp;576 mB | &nbsp;58 mB |
| HV | &nbsp;2304 mB | &nbsp;231 mB |

The batch limit grows by **4x per tier** until it reaches the cap, and each step can pour up to **10% of that limit**, rounded up to a whole mB. For example, an LV hatch pours a **32 mB** batch in three steps of **15 + 15 + 2 mB**, while a full **144 mB** batch takes nine steps of **15 mB** and a final **9 mB**.

The first step can start right away, but after each pour the hatch waits at least **5 ticks**, even between batches. Once those ticks have passed, it checks the outlet every tick while its mode allows pouring:

- **Fluid still in the hatch:** the batch waits until the last mB drains before it draws again. Each step draws what is at the hatch's height at that moment, so one batch can pour more than one fluid.
- **Nothing to pour at this height:** if no liquid reaches the band, the batch ends. If liquid metal is there but won't pour, check **Impurities** on the controller. Even one unbound impurity blocks metal output. An empty Calcite reserve is fine while the metal is clean, but clearing impurities takes [Calcite and room for slag](chemistry.md#calcite-and-slag). A batch also ends if the bath has too little carbon left to pour even 1 mB of the current alloy.

The four redstone modes control when a batch starts and stops:

- <Color color="#89DCEB">**On pulse**</Color> starts one batch when the signal turns on. That batch continues even if the signal drops, and the hatch ignores further pulses until it ends.
- <Color color="#F9E2AF">**Powered**</Color> keeps pouring while the signal is on. If the signal drops halfway through a batch, the hatch pauses and picks up where it left off when the signal returns.
- <Color color="#A6E3A1">**Always**</Color> pours without redstone and starts another batch when liquid returns to a dry band.
- <Color color="#BAC2DE">**Stopped**</Color> cancels the rest of the batch, but you can still drain any fluid already in the hatch.

A screwdriver cycles amounts through <Color color="#89DCEB">1, 16, 144 and the tier maximum</Color>. Sneaking with the screwdriver cycles modes instead, while the GUI lets you pick a mode or enter an exact amount.

&nbsp;

## Bath Measurement Hatch

<ItemImage id="gregtech:gt.blockmachines:32425" />

The LuV Bath Measurement Hatch can replace any refractory casing on the chimney. Once the bath is formed, connect an OpenComputers Adapter and call **read()** on the **iron_bath_measurement** component to get these readings:

| Reading | &nbsp;Unit or meaning |
| --- | --- |
| metalMb, slagMb | &nbsp;Total stored material, mB |
| liquidMetalMb, liquidSlagMb | &nbsp;Molten portion, mB |
| carbonUnits, impurityUnits, calciteUnits | &nbsp;Internal material and binding units |
| temperatureK | &nbsp;Bath temperature, kelvin |
| capacityMb | &nbsp;Total bath capacity, mB |
| pendingMetalMb | &nbsp;Metal in the heating queue, mB |
| meltingItems | &nbsp;Number of items in the heating queue |
| melting | &nbsp;True while the heating queue contains items |
| chargeGroups | &nbsp;Array of groups with item count and progress from 0 to 1 |
| product | &nbsp;Current metal product name |

A disconnected or unformed hatch returns nil and an error.
