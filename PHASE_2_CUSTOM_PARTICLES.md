# Phase 2 – Custom Particles + Elemental VFX Expansion

This pass builds on the elemental VFX pass and adds **true custom particle assets** for Forge 1.20.1.

## Added custom particle types
- `arcane_spark`
- `rune_glyph`
- `fire_ember`
- `water_glint`
- `wind_wisp`
- `earth_mote`
- `storm_arc`
- `life_bloom`
- `holy_mote`
- `dark_wisp`
- `frost_shard`
- `blood_drop`

## Added code
- `ModParticles` registry
- `MagicSpriteParticle` client particle implementation + presets
- Client particle provider registration in `ClientSetup`
- Mod particle registration in `OurMagic`

## Upgraded spell visuals
### Elemental / core
- Fire
- Fireball
- Bubble / Water breathing
- Push / Wind
- Fortify / Earth
- Lightning / Storm
- Missile / Arcane
- Rune / Arcane
- Freeze / Ice

### Expanded fantasy themes
- Heal -> Life/Holy accent pass
- Regenerate -> Life pass
- Sanctuary -> Holy ring / sanctuary field visuals
- Curse -> Dark beam impact visuals
- Hex -> Dark beam impact visuals
- Lifedrain -> Blood + dark siphon visuals

## Ward ambience
`WardStoneBlock` now emits ambient custom particles on the client.
The particle color/theme is chosen from the dominant stored magic energy type in the ward stone:
- Arcane -> arcane_spark
- Dark -> dark_wisp
- Fire -> fire_ember
- Water -> water_glint
- Earth -> earth_mote
- Life -> life_bloom
- Storm -> storm_arc

## Assets added
Location:
- `src/main/resources/assets/ourmagic/particles/`
- `src/main/resources/assets/ourmagic/textures/particle/`

## Intent
This pass is meant to make the mod feel more magical immediately while remaining practical:
- custom particles are lightweight and reusable
- spells now have stronger identity by element/theme
- ward structures feel alive even when idle

## Good next steps (optional Phase 3)
- add spell-circle decals / projected glyphs on the ground
- build dedicated cast animations per spell shape
- create wand focus-specific particle palettes
- add boss-tier cinematic particles for large rituals
- tie particle intensity to wand quality / upgrade level
