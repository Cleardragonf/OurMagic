# Rune Forge — Phase II

Base: feature/1.3.32; Minecraft Forge 1.20.1.

## Construction

Craft the seven dedicated forge blocks or find them in the OurMagic creative tab.
Build a solid 5 x 5 Runic Forge Bricks foundation. Above it place:

```
P . C . P
. . . . .
B . F . E
. . . . .
P . A . P
```

North is up. P = Runic Forge Bricks, C = Arcane Crucible, B = Runic Casting Basin,
F = Rune Forge Core, E = Rune Engraver, A = Runic Assembly Altar.
Each P has a second brick above it and a Runic Stabilizer on top.
Total: 33 bricks, four stabilizers and one each of the five stations.
Dots are unconstrained. Right-click the core with an empty main hand.
Incomplete structures report missing blocks; complete structures play a four-second
particle preview, interrupted if the pattern breaks. No mana is spent.

The previous vanilla prototype is superseded. Ordinary lodestones are untouched.
All seven blocks have shaped recipes, item/block models, names, drops and pickaxe tags.
Models currently use vanilla texture assets and full cube geometry, not final custom artwork.

## Test checklist

Compile, launch client and dedicated server, check creative entries and recipes,
place and mine each block with a pickaxe, verify correct drops and no missing textures,
validate complete/incomplete structures, interrupt animation by removing a stabilizer,
and test multiple players/cores. Production inventories, melting, casting, assembly,
runes and mana costs are future work.
