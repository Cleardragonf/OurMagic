# OurMagic 1.3.3 - Linked Quantum Storage and Ward Levels

## Remote Quantum Storage terminals

Quantum Storage Cores can now belong to one persistent same-dimension storage network. Each core remains a normal local terminal, but when linked it aggregates the Crystal Drive Bays discovered around every member core. This gives players remote terminals without expanding the eight-block local bay scan across the world.

### Player workflow

1. Hold a **Magic Linker**.
2. Right-click Quantum Storage Core A to select it.
3. Travel to Quantum Storage Core B anywhere else in the same dimension and right-click it.
4. Open either core. Both terminals now insert into, extract from, search, and summarize the same combined drive inventory.
5. Keep Core A selected and click more cores to extend the network.
6. Clicking a core that is already in the selected network unlinks that target. Sneak-right-click with the Magic Linker to clear its source.

Networks persist in SavedData and are capped at **32 cores**. Drive bays are still discovered locally within eight blocks of each member core and cached. If local core ranges overlap, a bay is counted only once. Existing unlinked cores continue to work exactly as before.

The first player to create a linked network becomes its network-management owner. After that, only that owner or a server operator can add/remove terminals or merge that network. Storage access itself follows the existing Quantum Storage access rules.

## Ward module levels

Permanent Ward Core modules now persist an independent level. Scalable modules start at **Lv.1** and can be adjusted beyond Lv.10 with no gameplay cap using the `-  Lv.N  +` controls in the Ward Core screen. Reapplying/reinstalling the same module preserves its current level. Old saves that do not contain a level load at Lv.1.

### Magic Flow scaling

Both passive and per-trigger costs use:

`cost multiplier = 1.0 + (level - 1) * 0.30`

Lv.10 costs about **3.7x** the Lv.1 Magic Flow cost, and cost continues increasing at the same +30%-of-base-per-level rate beyond Lv.10. Increasing a level is blocked if the Ward Core does not have enough capacity for the new passive requirement.

### Effect scaling

Active spell modules (for example Missile, Arrow, Lightning, Lifedrain, and similar trigger wards) cast through a ward-specific power curve:

`ward power = 1.0 + (level - 1) * 0.12`

They also receive the matching spell level, so payloads that already scale with spell level continue to benefit from the existing spell system. Missile therefore continues gaining real spell power beyond Lv.10 rather than stopping at a display-only ceiling.

Environmental and status wards scale only properties that make sense for their effect: processing throughput, growth speed, alarm responsiveness, debuff strength, mana drain, sanctuary healing, temporal/stasis strength, and similar behavior. Binary protections such as effects that simply allow/block an event stay at Lv.1 when there is no useful strength dimension.

## Compatibility

- Existing Quantum Storage Cores begin unlinked and keep their normal local storage behavior.
- Existing permanent ward modules load as Lv.1.
- Existing Ward Core territories and the 1.3.2 topology caches remain compatible.
- Linked storage is currently same-dimension by design; it does not create cross-dimensional chunk/network references.
