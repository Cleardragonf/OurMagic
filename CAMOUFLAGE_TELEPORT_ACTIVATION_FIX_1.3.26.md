# Camouflage Teleport Activation Fix — 1.3.26

## Problem
A manually camouflaged Teleportation Portal could flash visible for a frame whenever it activated. The visual particle/beam renderer was already guarded, but `triggerBeam()` called the generic block-entity update path. That sent a normal block update and temporarily restored the real portal block on an outside client where camouflage had replaced it with air.

## Fix
Portal activation now:

1. updates `beamTick` and `beamDirection` on the server,
2. marks the block entity dirty for persistence,
3. sends only `TeleportPortalBeamPacket` to clients tracking the portal chunk.

The packet updates only the client block entity's transient beam fields. It does **not** send or restore a block state.

### Result
- Visible portal: activation animation still works.
- Camouflaged portal: no block-state refresh, so it remains continuously hidden.
- Both source and destination use the same beam-only sync path.
- Particle suppression from earlier camouflage passes remains active.

## Compatibility
The SimpleChannel protocol is now `5`; client and server must use the same build.
