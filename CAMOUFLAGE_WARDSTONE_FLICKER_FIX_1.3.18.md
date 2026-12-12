# Camouflage Ward Stone Flicker Fix — 1.3.18

A manually hidden Ward Stone no longer alternates between visible and hidden when its block entity receives frequent server synchronization updates.

Ward Stones now remain present in the client world while they are selected for camouflage. The merged multiblock renderer filters camouflage-selected member positions before drawing, so frequent Ward Stone block-entity synchronization can no longer race a temporary client-side AIR replacement.

This also handles connected Ward Stone multiblocks correctly: hiding a non-master stone hides that exact member even though the master owns the merged render call. Other manually selected normal blocks continue using the local AIR representation.
