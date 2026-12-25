---
navigation:
  title: Heat and power
  parent: index.md
  icon: gregtech:gt.blockmachines:42
  position: 20
---

# Heat and power

## Electrolysis power

The beam hatches use <Color color="#F9E2AF">all the power they can draw</Color>, whatever the mixture. Your output follows from that:

<Latex formula="\text{ingots per minute} = \frac{1200 \cdot \text{EU/t}}{\text{EU per ingot}}" />

Voltage and amperage scale differently:

- **More amps or more hatches** give proportionally more aluminium for the same EU per ingot
- **Each voltage tier above MV** doubles the EU per ingot. A hatch one tier higher supplies <Color color="#F9E2AF">4x the power</Color> and makes <Color color="#A6E3A1">2x the aluminium</Color>

All beam hatches must be the same tier. The beams have room for 18 hatches.

&nbsp;

## Heating

The floor hatches also use everything they can draw. There is no temperature limit. The bath settles where its heat loss equals your supply, so more power means a hotter bath.

With *N* dusts in the bath, staying at *T* kelvin takes:

<Latex formula="\text{EU/t} = \left(256 + \frac{N}{2}\right) \cdot 2^{\frac{T - 1200}{100}}" />

| Bath | &nbsp;1100 K | &nbsp;1200 K | &nbsp;1300 K |
| --- | --- | --- | --- |
| 128 dusts | &nbsp;<Color color="#F9E2AF">160 EU/t</Color> | &nbsp;<Color color="#F9E2AF">320 EU/t</Color> | &nbsp;<Color color="#F9E2AF">640 EU/t</Color> |
| 512 dusts | &nbsp;<Color color="#F9E2AF">256 EU/t</Color> | &nbsp;<Color color="#F9E2AF">512 EU/t</Color> | &nbsp;<Color color="#F9E2AF">1024 EU/t</Color> |
| 1024 dusts | &nbsp;<Color color="#F9E2AF">384 EU/t</Color> | &nbsp;<Color color="#F9E2AF">768 EU/t</Color> | &nbsp;<Color color="#F9E2AF">1536 EU/t</Color> |

Every 100 K doubles the power cost. A fuller bath costs more to keep hot, but its mixture changes more slowly.

Cold dust also has to be warmed up. Each dust takes 2 x (*T* - 300) EU, or <Color color="#F9E2AF">1,800 EU</Color> at 1200 K. If the bath has no heat to spare, the dust waits in the bus, so feeding alone never freezes a molten bath.

&nbsp;

## Dissolving Alumina

Alumina first settles on the bottom and only then dissolves. Undissolved powder does nothing but take up room. Each minute, this much dissolves:

<Latex formula="\text{dusts per minute} = \frac{C}{2} \cdot \frac{T - 1000}{200}" />

*C* is the Cryolite in the bath. With 128 Cryolite at 1200 K, that is <Color color="#89DCEB">64 dusts per minute</Color>.

The last <Color color="#89DCEB">32 dusts</Color> of space accept only Cryolite.

&nbsp;

## Tapping and downtime

Molten aluminium moves to the output hatch every tick. If the hatch fills up, metal collects in the cell and reaches the anodes at <Color color="#89DCEB">18,432 L</Color> (128 ingots).

Switching the machine off stops the feed, both power circuits and tapping, and the bath starts cooling. A half-full bath at 1200 K freezes in a little over a minute. It keeps its contents. Once it has cooled to 300 K, melting it again takes about 4 minutes at 1024 EU/t of heating.

The cell uses no dust while the beams are off.

Every unfixed maintenance issue makes both heating and electrolysis <Color color="#F38BA8">10%</Color> less efficient. The cell draws the same power and gets less done.
