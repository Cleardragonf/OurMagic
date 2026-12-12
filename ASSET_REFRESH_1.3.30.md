# Asset refresh & recipes — 1.3.30

## Fixes
- `sanctuary_talisman` texture was misspelled (`sancturary_talisman.png`), so the item showed the missing-texture checkerboard. Renamed.
- All talisman textures were 208–242px opaque RGB images with a solid near-black backdrop. They are now clean 32x32 RGBA icons with transparent corners (same artwork).

## New art (replaces vanilla/borrowed textures)
- Items: guide_book, grimoire, ward_book, ward_tuner, ward_diagram, spell_focus, cracked/clear/resonant crystal drives, admin_wand.
- Blocks: arcane_quarry, crystal_drive_bay, quantum_storage_core, quarry_marker (previously reused other blocks' textures), temporary_shield (previously vanilla glass; translucent energy lattice).
- Block/item models updated to point at the new textures.

## Recipes
- Added `temporary_shield` (4 glass + 4 amethyst shards -> 4). It is a required spell ingredient for the Shield spell but had no way to be obtained in survival.
- Intentionally left without recipes: `admin_wand`, `creative_rf_generator`, `warlock_spawn_egg` (creative/admin only) and `ward_diagram` (NBT item generated from a prepared ward; a blank recipe result would be useless).
