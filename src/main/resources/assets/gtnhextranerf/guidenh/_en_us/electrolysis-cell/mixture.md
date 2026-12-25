---
navigation:
  title: Choosing a mixture
  parent: index.md
  icon: gregtech:gt.metaitem.01:2699
  position: 10
---

# Choosing a mixture

Both dusts contain aluminium, but not equally:

- <Color color="#89DCEB">10 Alumina Dust</Color> makes <Color color="#A6E3A1">4 ingots</Color>
- <Color color="#89DCEB">10 Cryolite Dust</Color> makes <Color color="#A6E3A1">1 ingot</Color>

A mixed bath uses up both dusts, and a pure Cryolite bath uses only Cryolite. The mixture decides how much of each, and how much EU an ingot takes.

&nbsp;

## What an ingot costs

| Alumina in the bath | &nbsp;EU | &nbsp;Alumina | &nbsp;Cryolite |
| --- | --- | --- | --- |
| 25% | &nbsp;<Color color="#F9E2AF">102,400</Color> | &nbsp;1.33 | &nbsp;4.67 |
| 50% | &nbsp;<Color color="#F9E2AF">122,880</Color> | &nbsp;2.00 | &nbsp;2.00 |
| 60% | &nbsp;<Color color="#F9E2AF">132,383</Color> | &nbsp;2.16 | &nbsp;1.36 |
| 75% | &nbsp;<Color color="#F9E2AF">163,840</Color> | &nbsp;2.33 | &nbsp;0.67 |
| 80% | &nbsp;<Color color="#F9E2AF">182,845</Color> | &nbsp;2.38 | &nbsp;0.49 |
| 90% | &nbsp;<Color color="#F9E2AF">239,534</Color> | &nbsp;2.45 | &nbsp;0.21 |

These are the electrolysis costs at MV or below. [Heating is paid separately, and higher voltages cost more EU per ingot.](operation.md)

<FunctionGraph width="380" height="200" title="Electrolysis cost at MV" xRange="0..100" yRange="0..340" xLabel="Alumina in the bath (%)" yLabel="Thousand EU per ingot">
  <Plot expr="81.92*(1+x/100)" domain="0..50" color="#F9E2AF" label="EU per ingot"/>
  <Plot expr="81.92*(1+x/100+16*(x/100-0.5)^3)" domain="50..100" color="#F9E2AF"/>
</FunctionGraph>

&nbsp;

<FunctionGraph width="380" height="200" title="Dust used per ingot" xRange="0..100" yRange="0..10" xLabel="Alumina in the bath (%)" yLabel="Dusts per ingot">
  <Plot expr="(x/100+0.3*x/100*(1-x/100)*(2*x/100-1))/(0.1+0.3*(x/100+0.3*x/100*(1-x/100)*(2*x/100-1)))" domain="0..100" color="#CDD6F4" label="Alumina"/>
  <Plot expr="(1-(x/100+0.3*x/100*(1-x/100)*(2*x/100-1)))/(0.1+0.3*(x/100+0.3*x/100*(1-x/100)*(2*x/100-1)))" domain="0..100" color="#4FB3AE" label="Cryolite"/>
</FunctionGraph>

&nbsp;

- **Below 50%**: less EU per ingot, but very high Cryolite use
- **Above 50%**: less Cryolite per ingot, but more EU

&nbsp;

## The bath drifts towards 50%

The bath uses the more common dust slightly faster than its share. At 75% Alumina, about 78% of the consumed dust is Alumina. Without new dust, the mixture slowly moves towards 50%.

With a fixed feed ratio, the mixture settles where consumption matches the feed.

The bath takes everything from the bus that it has room for, Cryolite first.

&nbsp;

## The formulas

*x* is the share of Alumina in the molten mixture, from 0 to 1. Settled powder doesn't count.

**EU per ingot**, at MV or below:

<Latex formula="E = 81920 \cdot \left(1 + x + 16 \cdot \max(0,\ x - 0.5)^3\right)" />

**Share of Alumina in what the cell consumes:**

<Latex formula="q = x + 0.3 \cdot x \cdot (1 - x) \cdot (2x - 1)" />

The second part is the drift. It is zero in an even or pure bath and small everywhere else.

**Dust used per ingot:**

<Latex formula="\text{Alumina} = \frac{q}{0.1 + 0.3q} \qquad \text{Cryolite} = \frac{1 - q}{0.1 + 0.3q}" />
