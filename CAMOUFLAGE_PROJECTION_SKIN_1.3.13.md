# Camouflage Projection Skin - 1.3.13

Camouflage no longer exposes the hidden territory as a sky/void-colored hole.

For an outside viewer, the client builds a closed voxel surface around the real Ward territory. Each visible face samples *through* the hidden volume and uses scenery from the far side as its camouflage color. This makes the cloaked area read as a continuation of the surrounding terrain/forest/sky while the real Ward Stone, structures, storage, players, mobs, items, and block entities remain depth-occluded.

The projection is visual only. No real blocks are replaced or duplicated. Samples are cached and refreshed every 40 client ticks so terrain changes can be reflected without scanning every render frame.

A player inside the Camouflage territory receives no projection skin and can see the interior and the outside world normally.
