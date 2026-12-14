# Utility Magic — first implementation

Base: feature/creation-spells. Uses its region limits/protection concepts, multi-block detection and standard cast path. The branches diverged; custom particle changes unique to feature/custom-spell-particles are not merged.

- Copy@target: two real block hits, inclusive cuboid; consumes one paper. Keeps block states and air, never copies inventory NBT. Rank based on Copy spell level (1/11/21/31/41) grants 3/5/10/25/50 uses.
- Paste@target: target an adjacent empty cell, minimum XYZ corner. Use the offhand schematic or the sole schematic in inventory (staff requires empty offhand). Requires plain material items; one per block except double slabs (two) and doors/beds (one per pair). Extra mana is one per eight solid blocks, rounded up; normal cast mana is additional. A successful paste consumes one use.
- Pack@target: cast at opposite corners, then at an empty magical chest outside the region. Chest offset is preserved. Stores allowlisted vanilla block entity NBT and nearby dropped items in overworld SavedData; item carries a UUID, not the payload. Craft chest with four amethyst shards, four ender pearls and a chest.
- Unpack@target: place the packed chest, cast at it. Destination is the original relative cuboid, including air, and must be empty. Consumes the stored UUID once; chest is reusable.
- Limit: 32 each axis, 4096 volume; no unloaded/protected regions, entities in destination, fluids, mod blocks, pistons, TNT, portals or unsupported block entities. No overwrite/rotation. Source selection expires after ten minutes; changing operation resets it.
- This is an initial implementation, not a crash-atomic world transaction. Do not use on important worlds before testing and backup. Verify Forge build, protection callbacks, container NBT, multi-blocks, server restart, breaking/placing chest, copied token replay, material/mana depletion, and failures. Full custom particles and preview are separate follow-up work.
