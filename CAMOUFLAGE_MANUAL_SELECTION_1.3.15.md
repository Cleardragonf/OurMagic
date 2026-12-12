# Camouflage Ward manual selection — 1.3.15

The projection/facade experiments from 1.3.10–1.3.14 have been retired.

## Final camouflage model

- The ward never places fake camouflage blocks in the server world.
- The ward never draws a colored/projected dome.
- All entities inside an active Camouflage territory are automatically hidden from viewers outside it.
- Blocks are opt-in. The Ward owner decides exactly which block positions are hidden from outside viewers.
- Viewers inside the territory see the selected blocks and entities normally.

## Selecting blocks

1. Bind a Ward Tuner to the Ward Core in normal PERIMETER mode.
2. Right-click in the air with the Ward Tuner to switch to `CAMOUFLAGE SELECT` mode.
3. Right-click any non-air block inside that Ward Core territory to toggle it hidden/revealed.
4. The Ward Stone itself can be selected, as can ordinary blocks and block entities.
5. Right-click in the air again to return the Ward Tuner to PERIMETER mode.

Selections are stored on the Ward Core territory and survive server restarts. If the territory is resized, selected positions that are no longer inside the territory are discarded.

## Rendering model

For outside clients, selected block positions are locally represented as air while the authoritative server blocks remain untouched. The server periodically sends the real block state (and block-entity update tag when present) so the client can restore the block when the viewer enters the ward or the selection is removed.

A colorless depth-only territory mask runs after opaque/cutout terrain to suppress later entity/translucent leakage without creating a visible sphere.

## Network

Camouflage packets now include selected block positions plus authoritative state snapshots. The OurMagic network protocol is bumped from 3 to 4, so client and server must both run 1.3.15.
