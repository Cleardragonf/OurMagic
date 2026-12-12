# Light Ward Containment — 1.3.27

The permanent Light Ward no longer places vanilla-emitting light blocks through its territory. Vanilla block light ignores arbitrary Ward geometry and could illuminate blocks outside a Sphere/Cube/Custom territory.

## New behavior

- The server determines whether each player is inside an online Light Ward.
- Players inside receive the existing client Ward-light state and see the protected area brightly.
- Players outside receive no Light Ward illumination.
- Existing invisible `ourmagic:ward` light blocks from older saves are removed once when the module initializes.
- Air Bubble boundary blocks are preserved when Light and Air Bubble are installed together.
- Server-side monster-spawn suppression, hostile-undead handling, growth behavior, Ward levels and MF costs remain active within the territory.

This makes light obey the same information-boundary principle as Camouflage: the effect is perceptible to viewers inside the territory without producing a visible light halo outside it.
