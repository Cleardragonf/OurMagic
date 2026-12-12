# OurMagic 1.3.5 - Grouped Grimoire Browser

The Grimoire now keeps every exact stored SpellInstance roll but exposes four browser views:

- **All** - the original flat library.
- **Payloads** - groups by every payload contained in a spell. A combo spell appears in each relevant payload group, so selecting Missile finds all Missile-bearing spells regardless of shape or additional payloads.
- **Shapes** - groups by the spell shape such as Target, AOE, Self, Block, or Point.
- **Recipes** - groups by exact recipe key (payload combination + shape) while keeping separately rolled mana/cooldown/upgrades as individual rows.

The left pane selects a group, the middle pane selects an exact stored roll, and the right pane previews that roll's persisted stats. `Use Selected Spell` still persists the exact source-list index to the held Grimoire on the server.

Search filters rolls inside the currently selected group and matches display name, recipe key, payload, shape, mana, and cooldown.
