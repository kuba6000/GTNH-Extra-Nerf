---
item_ids:
  - gregtech:gt.blockmachines:32426
navigation:
  title: Aluminium Electrolysis Cell
  parent: ../index.md
  icon: gregtech:gt.blockmachines:32426
  position: 20
  keywords:
    - aluminium
    - cryolite
    - alumina
    - electrolysis
---

# Aluminium Electrolysis Cell

<ItemImage id="gregtech:gt.blockmachines:32426" />

The Aluminium Electrolysis Cell is a pot of molten Cryolite with Alumina dissolved in it. Electricity turns that bath into <Color color="#89DCEB">Molten Aluminium</Color>.

There is no fixed recipe. The bath stays in the machine, and its mixture decides what each ingot costs. More Cryolite lowers the EU cost, and more Alumina lowers Cryolite use.

The blast furnace recipe for Alumina and Cryolite takes <Color color="#F9E2AF">20 minutes</Color> for 4 ingots.

The structure is <Color color="#89DCEB">9 blocks wide, 5 high and 5 deep</Color>.

<GameScene width="420" height="320" interactive={true}>
  <ImportStructureLib controller="gregtech:gt.blockmachines:32426" />
</GameScene>

&nbsp;

## Parts and ports

| Part | &nbsp;Where it goes |
| --- | --- |
| Refractory casings | &nbsp;Floor and walls. Both Iron Bath casings work and heat the same |
| Cupronickel Coil Blocks | &nbsp;Two rows in the floor, below the anodes. They don't affect the temperature |
| Refined Graphite Blocks | &nbsp;The anodes, hanging into the bath |
| Solid Steel Machine Casings | &nbsp;The two beams that hold the anodes |
| Steel Frame Boxes | &nbsp;Beam supports |
| <Color color="#89DCEB">1+</Color> energy hatches for **heating** | &nbsp;Any refractory casing of the floor |
| <Color color="#89DCEB">1+</Color> energy hatches for **electrolysis** | &nbsp;Any block of the two beams |
| <Color color="#89DCEB">1+</Color> ordinary input bus, <Color color="#89DCEB">1+</Color> output hatch, <Color color="#89DCEB">1</Color> maintenance hatch | &nbsp;Beside the controller |

&nbsp;

> [!IMPORTANT]
> The position of an energy hatch decides what it does. A hatch in the floor only heats the bath, and a hatch in a top beam only electrolyses. They never share power, so the cell needs both.

&nbsp;

<RecipesFor id="gregtech:gt.blockmachines:32426" />

&nbsp;

## First start

1. Put <Color color="#89DCEB">128 Cryolite Dust</Color> in the input bus and power the floor hatch. An empty cell takes exactly that much and waits for it to melt at <Color color="#FAB387">1100 K</Color>.
2. Add Alumina Dust. It stays in the bus until the bath is molten, then enters as fast as the bath heating can warm it up.
3. Power the beam hatch. Aluminium flows into the output hatch by itself.

&nbsp;

| Heating power | &nbsp;Time to melt the first 128 Cryolite |
| --- | --- |
| <Color color="#F9E2AF">256 EU/t</Color> | &nbsp;about 18 minutes |
| <Color color="#F9E2AF">512 EU/t</Color> | &nbsp;about 7 minutes |
| <Color color="#F9E2AF">1024 EU/t</Color> | &nbsp;about 3 minutes |

Both dusts are used up as the cell runs. See [Choosing a mixture](mixture.md) for the consumption and [Heat and power](operation.md) for the energy.

&nbsp;

## Reading the controller

| Readout | &nbsp;Meaning |
| --- | --- |
| Temperature | &nbsp;The bath works from <Color color="#FAB387">1100 K</Color> up |
| Bath | &nbsp;Dusts in the mixture, out of <Color color="#89DCEB">1024</Color> |
| Metal | &nbsp;Untapped aluminium, out of <Color color="#89DCEB">18,432 L</Color> |
| Heating | &nbsp;Power drawn by the floor |
| Electrolysis | &nbsp;Power drawn by the beams |
| Percentage | &nbsp;Alumina in the molten mixture |

The percentage is rounded to the nearest <Color color="#89DCEB">5%</Color>. On the bar, white is Alumina, teal is Cryolite and the tick marks 50%.

A pale layer at the bottom of the picture is Alumina that has not dissolved yet. Hover over the picture for a rough amount. It doesn't count towards the percentage, as it doesn't take part in electrolysis until it dissolves.

&nbsp;

## Problems

| What you see | &nbsp;Meaning |
| --- | --- |
| **Needs cryolite** | &nbsp;Less than <Color color="#89DCEB">128 dusts</Color> of Cryolite and dissolved Alumina. Undissolved powder doesn't count |
| **Bath is frozen** | &nbsp;The bath is below <Color color="#FAB387">1100 K</Color> |
| **Short circuit!** | &nbsp;Molten metal has reached the anodes |
| Dust stays in the bus | &nbsp;The bath is full, frozen, needs Cryolite, or more cold dust would freeze it |
| The pale layer grows | &nbsp;Powder arrives faster than it dissolves |

A cell that needs Cryolite accepts nothing else. A frozen bath keeps its contents.

&nbsp;

> [!WARNING]
> A short circuit doesn't break anything, but the beams keep drawing full power and make no aluminium until some metal leaves the cell.
