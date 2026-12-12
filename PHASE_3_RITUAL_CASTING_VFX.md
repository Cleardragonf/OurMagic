# Phase 3 – Ritual Casting, Ground Sigils, Wand Focus, Cinematic VFX

Phase 3 builds directly on the Phase 2 custom particle system.

## 1. Shared animated casting sigils
Every successful normal wand spell now receives a short three-frame caster sigil:
- outer elemental ring
- inner rune ring
- hexagram-like connecting geometry
- radial spokes on the opening frame

The sigil is built from real network-synchronized particles at ground level, so it is visible in multiplayer without creating persistent entities.

## 2. Wand focus flourish
Every successful cast gets a small camera-independent ring around the wand/cast origin using the spell's elemental theme.

Spell themes are inferred automatically from payload parts:
- Fire / Explosion -> Fire
- Bubble -> Water
- Frost -> Frost
- Push / Levitate / Fallguard / Agility -> Wind
- Fortify / Transmute / Gather -> Earth
- Lightning / Overload -> Storm
- Heal / Regenerate / Life Ward -> Life
- Sanctuary / Cleanse -> Holy
- Curse / Hex / Mana Burn / Blind -> Dark
- Lifedrain -> Blood
- Everything else -> Arcane

## 3. Cinematic spell treatments
### Fireball
- fiery launch circle around the projectile origin
- custom fire ember/rune accents

### Lightning
- storm particles converge above the target before the strike
- custom storm arcs + existing strike visuals combine into a larger event

### Explosion
- rapidly expanding fire + arcane shock rings centered on detonation
- flash accent remains tied to the actual explosion

### Summoning
- five-frame ritual circle at the summon location
- rune geometry + vertical magical pillars around the ritual

### Sanctuary
- continues using the Phase 2 Holy/Rune field and benefits from the global caster ritual prelude

## 4. Reusable implementation
New class:
- `com.ourmagic.magic.spell.runtime.SpellCastVfx`

The common cast hook is in:
- `com.ourmagic.magic.spell.BaseSpell`

Special payload hooks were added to:
- `FireballPayload`
- `LightningPayload`
- `ExplosionPayload`
- `SummonPayload`

## Performance approach
- no permanent ritual entity per cast
- no per-player tick manager for ordinary cast sigils
- delayed effects are only a few scheduled frames
- custom particles remain lightweight sprite particles
- normal cast visuals fire once per successful spell, not once per chained/multistrike sub-hit

## Build verification note
A Gradle compile was attempted in the build environment, but the wrapper could not download Gradle because outbound access to `services.gradle.org` is unavailable in this environment. The project was therefore packaged after source/resource consistency checks rather than a completed Forge compile.
