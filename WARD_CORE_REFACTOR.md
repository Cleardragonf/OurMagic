# Ward Core Refactor (1.3.0)

Permanent wards now use a shared **Ward Core territory** instead of storing a separate copy of the protected block volume for every ward effect.

## Player flow

1. Place a Ward Stone. It is the Ward Core for its touching Ward Stone multiblock.
2. Right-click the core with an empty/non-diagram hand to open Ward Core management.
3. Choose a territory mode:
   - **Sphere**: simple radius around the core.
   - **Cube**: simple cubic radius around the core.
   - **Custom**: an optional advanced X/Z polygon defined by Ward Perimeter Stones linked with a Ward Tuner. The core radius controls the Custom territory's vertical reach.
4. Supply Magic Flow to the core.
5. Craft a Ward Diagram in the Ward Crafter and right-click the core while holding it to install/update its module.
6. Enable, disable or remove installed modules from the Ward Core screen.
7. Use **Outline** (or sneak-right-click the core) to visualize the current boundary.

## Core scaling

A one-stone core starts with:

- 4 ward module slots
- radius 8
- 100,000 Magic Flow capacity per Magic Flow type

Every additional touching Ward Stone adds:

- +1 module slot
- +2 maximum radius, capped at radius 15
- +100,000 Magic Flow capacity per type

## Ward types

- **Spell Wards** remain temporary wand-cast fields/traps.
- **Ward Core Modules** are persistent territory effects installed from Ward Diagrams.
- Environmental modules apply to the territory and no longer require a fake entity target selection.
- Trigger modules keep their target rules (hostile, non-allied, players, animals, named/entity-type targets, etc.).

## Persistence and migration

New saves serialize one territory definition per core plus installed modules. They no longer write the full protected block set into every module.

Old ward saves that contain `Spaces`/`Cells` are migrated into one shared legacy territory per core. That legacy territory is preserved across new saves until the player deliberately changes shape/radius or begins redefining the Custom perimeter, at which point it transitions to the new territory calculation.

## Runtime behavior

- Territory geometry is cached and recalculated only when it becomes dirty (shape/radius/perimeter/core-size changes), not every server tick.
- Entity-triggered permanent wards can continue functioning while the owner is offline. The server uses a ward-core fake caster for payload execution while ally/owner decisions still use the saved owner's UUID.
- Biome changes honor the actual Sphere/Cube/Custom territory cells instead of the territory's rectangular bounding box.
