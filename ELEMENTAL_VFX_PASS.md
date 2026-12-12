# Elemental VFX Pass

This pass upgrades spell visuals in **OurMagic Forge 1.20.1** using reusable server-driven particle compositions, without changing spell gameplay logic.

## Added
- `SpellVfx` helper in `com.ourmagic.magic.spell.runtime`
- Reusable visual treatments for:
  - Fire
  - Water
  - Wind
  - Earth
  - Storm / Lightning
  - Arcane

## Updated payloads
- `FirePayload`
- `FireballPayload`
- `BubblePayload`
- `PushPayload`
- `FortifyPayload`
- `LightningPayload`
- `FreezePayload`
- `HealPayload`
- `MissilePayload`
- `RunePayload`

## Design intent
- Keep all gameplay behavior intact.
- Improve readability and impact of spell casts.
- Reuse a shared VFX library so more spells can be upgraded quickly.
- Stay compatible with the mod's existing particle visibility/camouflage behavior by continuing to use server particle emission.

## Notes
This is a first-pass VFX implementation using particle composition and colored dust / block particles. It is designed as a safe integration step before introducing fully custom registered particle sprites and textures.
