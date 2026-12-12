# Ward Elemental Mana System — 1.3.32

Ward modules no longer pay a universal Magic Flow (MF) overhead. Each ward is powered by one or more elemental mana types based on the effect.

## Design rules
- Fire: heat, flame, combustion
- Water: cooling, extinguishing, freezing / water control
- Earth: barriers, anchoring, physical stability
- Life: healing, growth, protection of living things
- Storm: lightning, air, force, motion
- Dark: hostile/offensive magic, draining, curses, suppression
- Arcane: detection, teleportation, magical control, complex utility

## Example recipes
- Fire: 6 Fire + 4 Dark / activation
- Fireball: 8 Fire + 5 Dark / activation
- Anti-Fire: 4 Water / second
- Lightning: 15 Storm + 10 Dark / activation
- Anti-Projectile: 2 Storm + 2 Earth / second; 8 Storm + 6 Earth / block
- Fortify: 10 Earth + 8 Life / activation
- Heal: 14 Life / activation
- Lifedrain: 10 Dark + 8 Life / activation
- Anti-Teleport: 2 Arcane + 2 Earth / second; 10 Arcane + 8 Earth / blocked teleport
- Camouflage: 5 Arcane + 3 Dark / second
- Overload: 9 Storm + 6 Arcane + 5 Dark / activation

## Scaling
Ward levels still use the existing 30% cost increase per level above 1. The multiplier is applied independently to every mana component in the recipe.

## Converter behavior
RF conversion supplies Arcane ward mana. Typed Magic Energy routed into a converter/Ward Core keeps its elemental type, so elemental accumulators and the magic-energy network matter when designing a ward setup.
