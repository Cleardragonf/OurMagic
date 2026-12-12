# Camouflage light suppression — 1.3.19

Camouflage must hide illumination leaks as well as geometry, entities, shadows, and particles.

## Ward Stone

Ward Stones are special because 1.3.18 stopped replacing them with client-side air; doing so had caused their animated block-entity renderer to flicker whenever server block-entity data synchronized. Keeping the real client block, however, also kept its configured light emission.

1.3.19 adds a transient client-only `clientCamouflageHidden` flag to `WardStoneBlockEntity`. `WardStoneBlock#getLightEmission(...)` returns zero when that flag is active. The flag is never serialized and is never set on the server, so authoritative lighting/gameplay is unchanged.

`ClientCamouflageState` toggles the flag only when the outside-viewer camouflage state changes and calls the client light engine's `checkBlock` once per transition.

## Other hidden blocks

Normal manually-selected blocks are still represented as client-side air for an outside viewer. The hide/reveal path now explicitly asks the client light engine to re-evaluate the position after the local block-state change so emitted light is removed/restored immediately instead of waiting for another lighting update.
