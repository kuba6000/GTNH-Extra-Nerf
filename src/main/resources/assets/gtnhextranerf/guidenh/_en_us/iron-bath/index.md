---
item_ids:
  - gregtech:gt.blockmachines:32410
  - gtnhextranerf:iron_bath_casing:0
  - gtnhextranerf:iron_bath_casing:1
navigation:
  title: Electric Iron Bath
  parent: ../index.md
  icon: gregtech:gt.blockmachines:32410
  position: 10
  keywords:
    - steel
    - iron bath
    - furnace
    - carbon
---

# Electric Iron Bath

<ItemImage id="gregtech:gt.blockmachines:32410" />

The LV Electric Iron Bath is the main early industrial source of Steel once you're ready to move on from the slower Primitive Blast Furnace. It holds a pool of metal beneath a layer of slag, and the amount of carbon in the metal determines what you can tap: Iron, Wrought Iron, Steel, Cast Iron, Pig Iron or Overcarburized Iron.

The structure is <Color color="#89DCEB">13 blocks wide, 12 high and 7 deep</Color>. When placing the controller beside the raised feed conveyor, leave room for maintenance and pipework.

<GameScene width="420" height="320" interactive={true}>
  <ImportStructureLib controller="gregtech:gt.blockmachines:32410" />
</GameScene>

Use the preview or StructureLib hints to inspect the shape. All coils must match.

&nbsp;

## Parts and ports

| Part | &nbsp;Location or purpose |
| --- | --- |
| Electric Iron Bath controller | &nbsp;Side platform beside the conveyor |
| <Color color="#89DCEB">50</Color> matching heating coils | &nbsp;Chimney base and exposed coil bands |
| <Color color="#89DCEB">1+</Color> input bus | &nbsp;Side platform, for metal, carbon additives and Calcite |
| <Color color="#89DCEB">1+</Color> fluid input hatch | &nbsp;Side platform, for Oxygen |
| <Color color="#89DCEB">1</Color> maintenance hatch | &nbsp;Side platform |
| <Color color="#89DCEB">1</Color> to <Color color="#89DCEB">8</Color> energy hatches | &nbsp;Chimney base |
| <Color color="#89DCEB">1</Color> or more Bath Tapping Hatches | &nbsp;Narrow chimney walls beside the coils |
| Bath Measurement Hatch | &nbsp;Optional LuV port in place of any refractory casing on the chimney |

Any Steel Machine Casing on the controller platform can be replaced with an input bus, fluid input hatch or maintenance hatch.

Start with Cupronickel coils and Steel-Bound Refractory Casings. Wrought Iron-Reinforced Casings reduce heat loss by <Color color="#A6E3A1">50%</Color> for the whole shell, or <Color color="#A6E3A1">25%</Color> for half.

<RecipesFor id="gregtech:gt.blockmachines:32410" />

&nbsp;

## Example: making Steel

NEI gives you starting ratios for each metal, but carbon burns away while the bath is hot, so you may need to adjust the mixture as you go. To make your first batch of Steel:

1. Build with Cupronickel coils, repair maintenance, and install low metal and high slag taps
2. For this setup, connect **two** LV energy hatches for <Color color="#F9E2AF">120 EU/t</Color> and set taps to <Color color="#BAC2DE">**Stopped**</Color>
3. Add <Color color="#89DCEB">100 Iron Ingots or Iron Dusts</Color> and <Color color="#89DCEB">1 Calcite Dust</Color>, then wait for the metal to melt fully
4. Add <Color color="#89DCEB">1 Coke</Color> to carburize the bath
5. When the highlighted product band reads Steel, enable the low tap and send molten Steel to a Fluid Solidifier with an Ingot Mold

As the bath runs, use the controller or an output sample to check the mixture. If the carbon content is too low, add carbon, or feed oxygen if it's too high.

Wrought Iron is used in Stainless Steel mixtures and reinforced bath casings, Cast Iron in Electrical Steel mixtures, and Pig Iron in Dark Steel mixtures.

For alloy ratios, see [Carbon, Calcite and products](chemistry.md). To size a power supply or set up an outlet, see [where the power goes](operation.md#where-the-power-goes) and [batch sizes and redstone modes](operation.md#amount-and-redstone-controls).
