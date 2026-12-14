# Utility Magic — first implementation

Base: feature/creation-spells. Uses its region limits/protection concepts, multi-block detection and standard cast path. The branches diverged; custom particle changes unique to feature/custom-spell-particles are not merged.

- Copy@target: two real block hits, inclusive cuboid; consumes one paper. Keeps block states and air, never copies inventory NBT. Rank based on Copy spell level (1/11/21/31/41) grants 3/5/10/25/50 uses.
- Paste@target: target an adjacent empty cell, minimum XYZ corner. Use the offhand schematic or the sole schematic in inventory (staff requires empty offhand). Requires plain material items; one per block except double slabs (two) and doors/beds (one per pair). Extra mana is one per eight solid blocks, rounded up; normal cast mana is additional. A successful paste consumes one use.
- Pack@target: cast at opposite corners, then at an empty magical chest outside the region. Chest offset is preserved. Stores allowlisted vanilla block entity NBT and nearby dropped items in overworld SavedData; item carries a UUID, not the payload. Craft chest with four amethyst shards, four ender pearls and a chest.
- Unpack@target: place the packed chest, cast at it. Destination is the original relative cuboid, including air, and must be empty. Consumes the stored UUID once; chest is reusable.
- Limit: 32 each axis, 4096 volume; no unloaded/protected regions, entities in destination, fluids, mod blocks, pistons, TNT, portals or unsupported block entities. No overwrite/rotation. Source selection expires after ten minutes; changing operation resets it.
- This is an initial implementation, not a crash-atomic world transaction. Do not use on important worlds before testing and backup. Verify Forge build, protection callbacks, container NBT, multi-blocks, server restart, breaking/placing chest, copied token replay, material/mana depletion, and failures. Includes a client-only wireframe preview for selection, paste, and unpack. Pack/unpack now render moving, textured block-state models, staggered in waves with arcane trails. This is visual-only: real blocks and stored records transfer immediately on successful cast. Unpack models travel to already-restored cells; the animation does not delay or progressively place actual blocks.

## Manual verification checklist (not yet run)
1. Build with Java 17 and Forge 1.20.1: `./gradlew clean build` (Windows: `gradlew.bat clean build`).
2. Copy a small house with doors, beds, stairs, slabs and an occupied chest; inspect paper consumption, uses, facing and empty copied inventories.
3. Paste with one missing resource, low mana, an occupied destination air cell, and a protected cell: no blocks or charges should be lost. A successful paste should spend materials and one use.
4. Pack a house with a double chest, a furnace with pending smelting XP, and loose items. Verify source contents do not spill and chest retains its token on break.
5. Restart the server, move the chest and unpack; verify container contents, original offset and facing, and absence of extra dropped items or XP.
6. Clone a packed chest token in a disposable creative world; unpack the first and verify the second cannot redeem the structure.
7. Exercise failed pack/unpack and external block updates, including neighboring supports, before using in a survival world.

## Animated chest transfers
- All visible solid cells animate for selections of up to 192 solid blocks; larger selections show an evenly distributed sample of at most 192. Air is never animated.
- Packing lifts blocks, shrinks them and spirals them toward the top of the chest. Unpacking reverses that motion and grows them toward their original size and orientation.
- The client animation lasts about 2.8 seconds, with individual flights staggered across a 24-tick window. It does not create world entities, drop items, charge extra mana, or change structure custody.
- Nearby observers receive an S2C packet containing only block positions and state IDs, filtered for camouflage wards; the client also checks camouflage while rendering.
- Network protocol is now 6; install the matching build on both clients and the dedicated server.
- Verify small and large selections, both directions, two-player visibility, ward hiding, low particle settings, teleport/disconnect during animation and overlapping transfers.
