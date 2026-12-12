# Camouflage Ward render refactor — 1.3.12

Camouflage is now a one-way visibility/information barrier rather than a collection of visible mimic blocks.

## Intended behavior

- Viewers **outside** an active, powered Camouflage territory cannot see world geometry or living entities inside it.
- The Ward Stone/Core itself is inside the territory and is therefore hidden too.
- The boundary itself has no visible block/facade model.
- Viewers **inside** that same territory do not receive its occlusion mask and can see out normally.
- Outside mobs cannot acquire living targets inside the territory (existing server-side behavior retained).
- Hidden blocks cannot be broken or right-clicked by an outside player through the cloak.

## Implementation

The server periodically syncs compact territory descriptors (shape, bounds, radius and Custom perimeter points). The client writes a colorless depth mask at `RenderLevelStageEvent.Stage.AFTER_SKY`, before normal solid world geometry. The mask writes depth only; it does not draw a colored or textured shell.

Older `ward_camouflage` placeholder blocks are restored from their saved original block states the next time the ward initializes. No new camouflage placeholder blocks are created.

The network protocol is bumped to 3 because a new play-to-client packet was added.
