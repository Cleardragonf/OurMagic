# Light Ward local-torch visual fix — 1.3.29

The 1.3.28 Night Vision approach was removed because Night Vision modifies the global client lightmap, including sky brightness, and could visibly pulse/flicker outdoors.

## New visual model

While the local player is inside an online Light Ward, the client injects one invisible vanilla `LIGHT` block at torch strength (light level 14) into a nearby air cell. The light follows the player as they move and is removed/restored when they leave the ward.

This is deliberately client-only:

- no server block is placed;
- the player's gamma/brightness setting is never changed;
- Night Vision is never added;
- the sky/lightmap is not globally brightened;
- outside observers never receive the local light source, so the ward does not advertise itself with an external halo;
- monster-spawn prevention and other Light Ward gameplay rules remain server-authoritative.

Only air cells are used, and restoration is guarded so a real block update can never be overwritten by cleanup of the synthetic light.
