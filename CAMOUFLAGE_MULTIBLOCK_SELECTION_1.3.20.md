# Camouflage Multiblock Selection — 1.3.20

Camouflage manual block selection now treats connected OurMagic machines as a single logical target.

## Behavior

- Clicking any connected Ward Stone while the Ward Tuner is in CAMOUFLAGE SELECT mode hides/reveals the entire Ward Stone multiblock.
- Clicking any connected Magic Battery hides/reveals the entire Battery multiblock.
- The player does not need physical access to every member block.
- Clicking any member of a fully hidden multiblock reveals the whole multiblock.
- Legacy/partial selections are repaired naturally: if only some members are hidden, clicking any member hides all members together.
- A multiblock must be fully contained inside the Ward Core territory. If any member crosses the territory boundary, selection is rejected rather than leaving a partially visible machine.
- Ordinary non-multiblock blocks still toggle individually.

This also matches the merged multiblock renderers: camouflage selection and rendering now share the same logical machine boundary.
