# OurMagic 1.3.4 — Ward Book, Uncapped Ward Levels, and Grimoire Spell Rolls

## Ward levels

Scalable permanent Ward Core modules no longer have a gameplay maximum level. The Ward Core's `+` control may continue increasing a scalable module as long as the Core can satisfy the resulting Magic Flow capacity requirement. Binary effects that do not have a meaningful strength axis remain Lv.1.

Magic Flow cost continues to scale linearly:

`cost multiplier = 1 + 0.30 * (level - 1)`

General spell-power scaling uses diminishing returns:

`power multiplier = 1 + 0.12 * sqrt(level - 1)`

Environmental territory work uses logarithmic throughput scaling so high-level wards continue improving without multiplying the world scan directly by the ward level.

## Ward Book

The new `ourmagic:ward_book` is crafted shapelessly from:

- 1 Book
- 1 Paper
- 1 Amethyst Shard
- 1 Obsidian

Right-click it to open the Ward Book. The Catalog page is generated from the current Ward-compatible spell registry, so stale invalid combinations are not shown. It includes 65 currently valid Ward Stone payloads and shows category, recommended targeting, Magic Flow type, payload base costs, scaling status, and a behavior description.

The book also contains Basics, Targeting, and Leveling pages.

## Grimoire spell rolls

A Grimoire now treats the stored `SpellInstance` as the identity instead of only the recipe key. This means two `missile@target` spells can coexist when they differ in rolled/customized values such as mana cost, cooldown, display name, level, or upgrades.

The Grimoire GUI displays the rolled mana and cooldown on each row. Clicking a row previews it; pressing **Use Selected Spell** sends that exact stored list index to the server and persists it as the active Grimoire spell.

The selected `SpellInstance` is what existing Grimoire source behavior returns, so its exact mana, cooldown, level, and upgrade fields are preserved when it is used as a spell source.

Legacy Grimoires storing string-only spell keys continue to migrate to `SpellInstance` compounds as before.
