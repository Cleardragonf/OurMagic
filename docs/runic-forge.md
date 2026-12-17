# Arcane Crucible — expandable furnace (II-A)

Base: feature/1.3.32, Forge 1.20.1. The fixed forge platform is superseded.

Build a solid rectangular floor of Runic Forge Bricks, replacing at least one
floor block with an Arcane Heating Core. Minimum outside footprint 4x4, maximum
10x10. Build a complete perimeter wall above the floor, including corners;
interior 2–8 blocks wide/deep, 1–8 blocks tall. Leave the interior and top open.
Place exactly one Arcane Crucible controller in the lowest wall layer.
Walls accept forge bricks, runic glass, drains, heaters and stabilizers.
Example (north up, first wall layer):

```
B B B B B
B . . . B
C . . . D
B . . . B
B B B B B
```

B bricks/glass, C controller, D optional drain. Floor 5x5 with one heater.
Right-click controller with empty main hand to inspect. This example has
9 interior blocks and projected capacity 9000 mB. Add complete wall layers
or rebuild a wider floor to expand. No forced chunk loads.
Casting table, basin, faucet, reservoir and conduit are placeable external
components; they do not need to be part of the chamber.

All new components have provisional models, recipes, loot and creative entries.
The capacity is calculated, not yet actual storage. No fluid, ore processing,
heating energy consumption, transport or casting has been implemented in II-A.
No lava is used or required. Next: persistent controller and magic-energy
receiver, actual molten fluids and smelting, then drain/faucet/casting behavior.

Test minimum and maximum sizes, non-square footprint, incomplete walls, missing
floor/heater, extra controllers, blocked interior, unloaded chunks, and animation.
