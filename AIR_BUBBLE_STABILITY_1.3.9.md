# Air Bubble Stability — 1.3.9

Air Bubble is now a persistent environmental enclosure rather than a perpetual water-removal scan.

## Activation

1. The Ward Core verifies the module has its normal passive Magic Flow available.
2. The ward computes the actual exposed surface of its shared territory. This works for Sphere, Cube, and Custom polygon territories.
3. Exposed water/air cells on that surface become invisible `ward_boundary` shell cells. Existing solid blocks are preserved and count as part of the physical seal.
4. After the shell is closed, water and waterlogged states inside the territory are removed once. Solid blocks are never excavated.
5. The module marks its runtime pocket as initialized and stops rewriting the area every server tick.

## Maintenance

The shell itself prevents external water from flowing back into the pocket. Vanilla infinite-source creation is denied while an online Air Bubble covers that position. The normal ward passive MF drain continues to determine whether the bubble remains online.

## Collapse / Rebuild

The generated shell is removed when the module is disabled/removed, the Ward Core can no longer pay the passive MF cost, the core is destroyed, or the territory is reconfigured. Water may then refill naturally. When power returns or the new territory activates, the bubble is built again once.
