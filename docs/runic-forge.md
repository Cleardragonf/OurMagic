# Rune Forge — Phase I prototype

Base: feature/1.3.32. Forge 1.20.1, Java 17.

## Build and inspect

Place a 5 x 5 solid polished deepslate floor. The layer above is:

```
P . C . P
. . . . .
S . L . E
. . . . .
P . A . P
```

North is the top. P = deepslate bricks, C = cauldron, S = smithing table,
L = lodestone, E = enchanting table, A = undamaged anvil.
At each P add another deepslate brick above it, then an amethyst block.
The dots are unconstrained for now.

Use an empty main hand and sneak-right-click the lodestone. An incomplete
structure lists up to eight missing positions and expected blocks. A complete
structure draws energy from four pillars into a rotating ring, ending in a green
burst. The effect stops if the structure becomes invalid. This is a read-only
inspection, not a persistent activation or production operation.

## Test checklist

- Complete structure validates and plays an approximately four-second effect.
- Remove a pillar cap or floor block; inspection reports the missing position.
- Break a required block during the animation; animation stops.
- Repeated clicks do not stack animations on the same core.
- Normal lodestone interactions, including compass use, are unchanged.
- Unloaded chunks are not forced to load.
- Dedicated server and multiplayer: verify particles and messages.

## Next phases

Dedicated forge blocks and assets; material and alloy registry; molten material
storage and casting; component assembly and persistent equipment data; rune
capacity and inscription; existing mana integration and Aegis shield; custom
renderers and guide book integration.

No crafting, mana consumption or equipment production is implemented yet.
Prototype blocks and layout are provisional.
