# 1.3.32 — Elemental Ward Mana Recipes

- Replaced the universal Ward Core MF overhead with elemental mana recipes per ward module.
- Wards can now require one, two, or three mana types at the same time.
- Examples: Fire = Fire + Dark, Anti-Fire = Water, Lightning = Storm + Dark, Fortify = Earth + Life, Overload = Storm + Arcane + Dark.
- Removed the generic base/territory-volume ward power tax; each module now pays only for the mana recipe that belongs to its effect.
- Passive and activation costs scale independently by ward level for every required mana type.
- Ward installation/leveling validates the capacity and stored mana needed for the module's actual elemental recipe.
- Updated Ward Book, Ward HUD, Guide, converter wording, and ward messages to show elemental Mana rather than generic MF.
- RF routed through the Magic Flow Converter produces Arcane ward mana; typed Magic Energy retains its element.

# 1.3.31 — Block drops, full OurMagic Guide, GUI polish

- Every OurMagic machine and utility block now drops itself when broken (loot tables added for 20 blocks). Previously breaking a Ward Stone, Battery, Quarry, accumulator, Quantum Core, Portal etc. dropped nothing in survival. The technical blocks ward, ward_boundary and ward_camouflage intentionally have none. Drive Bays still return their drives.
- Added `minecraft:mineable/pickaxe` tag so these blocks mine faster with a pickaxe (temporary shield excluded).
- Rewrote the OurMagic Guide: 15 chapters, roughly 110 pages (was 6 chapters / 37 pages). New chapters: Welcome, Mana & Levels, Casting, Magic Energy, Ward Core, Ward Modules, Machines, World, Recipes (generated from the recipe JSON), Reagents (generated from SpellIngredients), Commands & Help.
- Guide text now auto-wraps and auto-paginates to the real font width, so text is never cut off at the bottom of a page (the old Ward Diagrams page was truncated).
- Guide chapter list on the left page is clickable. Bookmark tabs are compact so 15+ chapters fit. Left/Right and Page Up/Down arrow keys turn pages.
- Guide content moved to `GuideBookContent.java` (plain data) so it can be edited without touching rendering code.
- Fixed Spellcraft effect icon sampling: icons are drawn through a scaling blit and all effect icons are now 32x32 (7 were 16x16). Button backgrounds are scaled instead of wrapped.
- `blockstates/ward.json` now has a model for every variant instead of empty variants.
- Removed UTF-8 byte-order marks from 11 talisman item models.

# 1.3.30 — Light Ward flicker fix, asset refresh

- Fixed Light Ward flickering: viewer membership is now evaluated every tick instead of every 10th, so the client no longer receives alternating inactive/active states.
- Client local light now places the new block before removing the old one while moving.
- Fixed misspelled sanctuary talisman texture; talismans are now clean 32x32 transparent icons.
- New unique textures for 10 items and 5 blocks that previously borrowed vanilla or other-block art.
- Added a crafting recipe for the Temporary Shield (needed by the Shield spell).

# 1.3.29 — Light Ward local torch visual

- Removed the client-only Night Vision Light Ward visual introduced in 1.3.28.
- Light Ward now uses a client-only invisible vanilla LIGHT block at torch strength (14) that follows players while they are inside the ward.
- No gamma changes and no Night Vision means the sky is no longer globally brightened or pulsed.
- The synthetic light is never placed on the server, so players outside the Light Ward do not see its illumination halo.
- Only air cells are temporarily used, with guarded restoration so real block updates are never overwritten.

# 1.3.28 - Light Ward visual illumination fix

- Replaced the unreliable out-of-range gamma (`15.0`) Light Ward client effect with an inside-only hidden Night Vision visual.
- Light Ward brightness is now visibly apparent while the player is inside the territory.
- Outside viewers still receive no ward-generated world light or halo.
- The client preserves legitimate Night Vision effects and removes only the temporary ward-owned effect on exit.

# OurMagic 1.3.27

## Contained Light Ward
- Light Ward illumination is now strictly viewer-contained to the Ward territory.
- Removed generation of invisible level-15 `ourmagic:ward` light blocks for permanent Light Ward modules; vanilla block light could propagate beyond the Ward boundary.
- Players inside an online Light Ward continue receiving the existing client-side ward-light/full-bright state. Players outside receive no Light Ward illumination.
- Existing generated Ward light blocks are cleaned up once when a Light Ward initializes after upgrading/loading.
- Light + Air Bubble combinations preserve the Air Bubble boundary shell during the cleanup.
- Light Ward monster-spawn prevention, undead interaction, growth behavior, leveling and Magic Flow costs are unchanged.

# OurMagic 1.3.26

## Camouflage: Teleporter activation no longer flashes

- Teleportation Portal activation no longer calls the generic block-entity `sendBlockUpdated(...)` path.
- Activation now synchronizes only the transient beam tick/direction through `TeleportPortalBeamPacket`.
- This prevents a camouflage-hidden portal that is represented as client-side air from being restored for a frame whenever a player teleports.
- Visible portals still receive and render the normal activation ring/beam.
- Camouflaged portals remain continuously hidden during activation, including both source and destination endpoints.
- Existing camouflage particle suppression remains unchanged.
- Network protocol bumped from 4 to 5 because a new client packet was added.

## 1.3.25 - Camouflage regression rollback + stronger teleporter concealment

- Removed the 1.3.24 client-only fake ground-relight overlay from the Ward Stone renderer. That overlay was the source of the solid black rectangle seen beneath hidden Ward multiblocks.
- Restored the 1.3.23 ground-render behavior: the real terrain beneath the hidden Ward multiblock is used directly; no synthetic grass/dirt/stone surface is drawn over it.
- Kept the existing no-occlusion, skylight, and client light-suppression behavior for hidden Ward Stones.
- Teleport Portal ring/beam rendering now checks both whole-territory camouflage and exact manual hidden-block selection before rendering.
- Teleport particle bursts now treat both linked endpoints as one visual event: if either endpoint is hidden from a viewer, both endpoint bursts are withheld from that viewer.
- Generic camouflage particle suppression now also treats explicitly selected hidden blocks as concealed particle origins.
- Retains the Wand spell-list tooltip coordinate correction introduced in 1.3.24.

## 1.3.24 - Camouflage shadow/teleport concealment + Wand tooltip fix

- Camouflage-hidden Ward Stones now return full ambient shade brightness on the outside client so their logical collision footprint no longer contributes Minecraft ambient-occlusion darkness.
- The hidden Ward multiblock footprint is additionally re-rendered from the actual supporting terrain (grass/dirt/stone) using nearby uncovered ground lighting, covering server-side residual skylight shadow without changing any world block; upper stacked Ward Stones are excluded.
- Teleport Portal custom ring/beam rendering is suppressed whenever that portal block is camouflage-hidden from the current outside viewer.
- Teleport source/destination particle bursts are now sent per player and completely withheld from outside viewers when the relevant portal lies inside an active Camouflage Ward, preventing boundary-spread particle flicker.
- The existing global client particle suppression remains in place for other vanilla/OurMagic particles inside Camouflage territory.
- Fixed Wand GUI spell-list tooltip positioning: hover detection stays in responsive design coordinates, while tooltip drawing now occurs after the scaled pose is popped using raw screen mouse coordinates.

## 1.3.23 - Ward camouflage ground-footprint correction

- Removed the paper-thin fake supporting-block model introduced in 1.3.22. That duplicate model could render with incorrect block-entity lighting/ambient shading and appear as a dark or black rectangle over the real terrain.
- Camouflaged Ward Stones now rely on the real terrain underneath them. The existing `noOcclusion()` Ward Stone registration plus the client-only empty occlusion/light-block behavior allows Minecraft to render and light the genuine grass/dirt/stone surface rather than a synthetic replacement.
- Kept the explicit support-block render/light invalidation when camouflage toggles so already-built chunk sections are refreshed.
- Preserves the Spellcraft tooltip coordinate fix from 1.3.22.

## 1.3.22 - Camouflage Ward footprint + Spellcraft tooltip fix

- Ward Stone blocks are now registered with `noOcclusion()` because their visible geometry is entirely block-entity rendered; this prevents the logical full block from permanently culling the grass/dirt face beneath a camouflaged Ward Core.
- A hidden Ward multiblock now renders a paper-thin client-only copy of the real supporting block surface beneath each bottom-layer hidden member, eliminating residual black footprint tiles without changing server blocks or creating fake terrain under vertically stacked stones.
- Camouflage visibility changes now explicitly invalidate and relight the supporting block below each hidden Ward Stone as well as the Ward Stone itself, clearing stale chunk-mesh footprint faces.
- The support skin uses the actual block below (grass, dirt, stone, etc.) and only exists for outside camouflage viewers.
- Spellcraft hover detection continues to use responsive design coordinates, but tooltip drawing now uses raw logical-screen mouse coordinates after the responsive pose is popped, fixing tooltip offset/clamping at non-1:1 GUI scales.

## 1.3.21 - Camouflage Ward Stone ground blending

- Fixed the dark/black ground footprint that could remain underneath a manually hidden Ward Stone.
- Hidden Ward Stones now act as air for client-side skylight blocking and render occlusion while remaining real blocks for server state, collision, and block-entity synchronization.
- The actual grass/dirt/terrain below and beside a hidden Ward Stone is allowed to render naturally instead of drawing a fake dirt replacement.
- Changing camouflage visibility explicitly refreshes both the client light engine and affected chunk render data, without reintroducing the Ward Stone sync flicker fixed in 1.3.18.
- Multiblock Ward Cores inherit the behavior member-by-member when selected as one camouflage target.

## 1.3.20 - Camouflage multiblock selection

- Camouflage Select now treats connected Ward Stone and Magic Battery multiblocks as one logical machine.
- Clicking any member hides/reveals the entire connected multiblock, so inaccessible internal members no longer need to be clicked individually.
- Partial legacy selections are normalized by the next click: some-hidden becomes all-hidden; all-hidden becomes all-visible.
- Multiblock selection is rejected if any member lies outside the active Ward Core territory, preventing partial visibility leaks.

# OurMagic 1.3.19

> **Deployment note:** This release has a consolidated deployment summary in [`DEPLOYMENT_CHANGE_NOTES_1.3.19.md`](DEPLOYMENT_CHANGE_NOTES_1.3.19.md), covering all changes from the wand persistence fix through 1.3.19.

## Camouflage light suppression

- Camouflage-selected Ward Stones now suppress their client-side block-light emission for outside viewers.
- The Ward Stone remains present in the logical client world, preserving the 1.3.18 no-flicker fix; a transient, non-serialized block-entity flag makes its Forge location-sensitive light emission return 0 only for the cloaked client view.
- Client lighting is recalculated only when a Ward Stone enters or leaves camouflage, avoiding per-tick lighting churn.
- Other selected blocks that are represented as client-side air now explicitly trigger a local light-engine recheck on hide/reveal so their propagated block light disappears/restores promptly.
- Server/world lighting is unchanged. Players inside the camouflage still see the normal light.

## 1.3.17 - Camouflage particle suppression

- Camouflage now suppresses particles inside the protected territory for outside viewers during the actual particle render pass.
- The particle filter is render-only: particle lifetime/state remains intact and particles become visible normally to a viewer who enters the ward.
- Applies to vanilla and modded particle render types rather than maintaining a blacklist of particle IDs.
- Magic Flow transfer visualization is withheld entirely from outside viewers when either endpoint belongs to an active Camouflage territory, preventing trails from revealing a hidden Ward Core.
- Keeps entity/shadow suppression and manual hidden-block selection from 1.3.16/1.3.15.

# 1.3.15

## 1.3.16 - Camouflage entity-shadow suppression

- Fixed cloaked entities leaving vanilla blob shadows visible to viewers outside an active Camouflage Ward.
- During the client entity render window, entities inside a Camouflage territory are temporarily marked invisible only on the rendering client; their exact previous invisibility flag is restored after the entity pass.
- This applies to all rendered entity classes, not just living mobs/players, so entity shadows cannot reveal hidden inhabitants or items.
- Added interrupted-render safety cleanup so temporary client visibility flags cannot become stuck after a world/render transition.


- Removed the colored/perspective Camouflage projection shell entirely.
- Camouflage now automatically hides entities inside the Ward territory from outside viewers while leaving the ward boundary itself visually absent.
- Added explicit block camouflage selection: Ward owners can switch the Ward Tuner into CAMOUFLAGE SELECT mode and click individual blocks inside the bound territory to hide/reveal them for outside viewers.
- Selected block positions persist with the Ward Core territory and are pruned when a resized territory no longer contains them.
- Selected blocks are hidden client-side only; the authoritative server world is never replaced or mutated by camouflage.
- Camouflage synchronization now carries selected block state and block-entity update snapshots so blocks can be restored for viewers inside the territory.
- Block break/right-click protection now applies only to explicitly hidden blocks, while entity/AI visibility protection still applies to the whole camouflage territory.
- Bumped the OurMagic network protocol to 4.

# 1.3.14

- Replaced axis-aligned Camouflage projection sampling with camera-perspective ray sampling.
- Camouflage now samples what actually lies behind the ward along the viewer's line of sight.
- Only camera-facing cloak surfaces are projected.
- Projection colours are sampled per vertex and smoothly interpolated instead of one flat swatch per voxel face.
- View-dependent projection caching refreshes after camera movement or a short time interval.
- Moved projection to the post-cutout render stage so real foreground terrain keeps correct depth precedence.

# 1.3.13

- Replaced the blank Camouflage depth-hole appearance with a client-side terrain/sky projection skin.
- Camouflage samples scenery through the territory from the far side so the hidden volume blends into its surroundings.
- The projection remains one-way and does not alter world blocks; interior Ward Stones, blocks, entities and items remain hidden from outside viewers.
- Projection geometry and samples are cached and refreshed every 40 client ticks rather than rebuilt each frame.

## 1.3.12
- Replaced the visible Camouflage mimic-block facade with a one-way client render occlusion system.
- Active Camouflage territories now sync compact geometry descriptors to clients; no new world blocks are placed to draw the cloak.
- Outside viewers receive an invisible depth-only mask before normal terrain rendering, hiding interior blocks, block entities, players, mobs, dropped items, and ordinary particles behind the ward boundary.
- The Ward Stone/Core itself is hidden when it is inside the protected territory.
- Viewers inside a Camouflage territory do not receive that territory's mask and can see outward normally.
- Old ward_camouflage placeholder blocks are restored from their saved original states during migration.
- Outside players can no longer break/right-click hidden blocks through the cloak, and hidden block selection outlines are suppressed client-side.
- Bumped the network protocol to 3 for Camouflage territory synchronization.

## 1.3.11
- Fixed a 1.3.10 WorldWards merge regression that accidentally removed ApplyResult, ComputedArea, SavedData save/load, territory outline, biome, boundary, and growth helpers, causing cascading compile failures.
- Restored the missing ward helper/persistence section while retaining the stable Camouflage implementation.
- Camouflage boundary detection now follows the actual ward geometry instead of only AABB faces.
- Stable Camouflage initialization state is persisted so powered cloaks do not unnecessarily rebuild after a server restart.

# Changelog

## 1.3.10

- Fixed the responsive Chant screen compile failure caused by duplicate `mouseClicked(...)` overrides.
- Reworked Camouflage wards into a stable cloaking shell instead of continuously rebuilding/blending terrain every tick.
- Camouflage now covers the actual Sphere/Cube/Custom territory border and only rebuilds when the ward infrastructure is invalidated.
- Transparent/open border cells receive an exterior camouflage shell where needed so outside viewers cannot see interior blocks/entities through gaps.
- Camouflage placeholders remember and restore the exact block/fluid state they temporarily displaced.
- Outside mobs are prevented from acquiring living targets protected inside an active Camouflage ward, and existing cross-boundary targets are cleared when the cloak comes online.
- Client living-entity render passes are canceled when their camera sight line crosses a camouflage facade, preventing players/mobs, name rendering, and glow-style living outlines from leaking through the cloak.
- Removed the old terrain-rise/noise blending behavior that made camouflage fluctuate and mutate blocks beyond the ward border.

## 1.3.9

- Reworked Air Bubble wards into stable maintained air pockets instead of continuous Anti-Water-style clearing.
- Air Bubble now builds its fluid-tight boundary once using the actual Sphere/Cube/Custom territory surface rather than only the territory bounding-box faces.
- The bubble seals first, then removes interior water/waterlogging once, preventing vanilla fluid updates from racing the ward every tick.
- Solid terrain/buildings inside the territory are preserved; Air Bubble only displaces water.
- While passive Magic Flow remains available, the generated shell persists without repeatedly rewriting the territory.
- Losing power, disabling/removing the module, or changing the territory removes the generated shell and allows normal water physics to reclaim the space.
- Preventing new vanilla water source formation inside an online Air Bubble is now part of the passive ward behavior and no longer charges an active MF use per fluid-source event.
- Added a no-op cleanup fast path so an already-collapsed Air Bubble is not rescanned every powerless tick.

## 1.3.8

- Added a shared responsive GUI scaling layer for fixed-design OurMagic screens.
- OurMagic Guide and Ward Book now retain their complete page layouts across Minecraft GUI Scale settings, including Auto, without opening off-screen.
- Ward Core, Wand, Spellcraft, Ward Crafter, Quantum Storage, Crystal Drive Bay, Arcane Quarry, Player Upgrades, Teleport Portal, Scry selection, and Chant interfaces now scale in design space while preserving correct mouse/slot/widget interaction.
- Container GUIs re-center their inventory slots and controls in the scaled virtual coordinate system instead of allowing negative `leftPos`/`topPos` values at high GUI scales.
- Mouse clicks, drags, scrolling, slot hover tests, scrollbars, and custom list hit-tests are translated back into design coordinates before interaction.
- Guide Book scaling now reserves extra width for its chapter bookmarks so the tabs remain on-screen.
- Magic Linker HUD now uses the same physical-size scaling strategy already used by the Wand and Scry HUDs.
- OurMagic Advancements remains a full-screen interface, but its header/detail panels now compact themselves on narrow or short logical screens.
- Grimoire retains its 1.3.7 adaptive reflow behavior and is intentionally not forced into fixed-design scaling.

## 1.3.7

- Reworked the Grimoire screen into a responsive layout that uses Minecraft's GUI-scaled screen dimensions instead of a fixed 640x304 panel.
- Fixed Grimoire clipping/off-screen placement on Auto and larger GUI Scale settings.
- Added adaptive column widths and adaptive visible row count.
- Added pixel-width text truncation so group names, roll names, headings, and details cannot overlap adjacent data.
- Added real spacing between search, group headings, and list rows.
- Moved recipe-part count into the spell details stats, reserving the footer exclusively for the active/select button.
- Spell detail upgrades now render only when vertical room exists at the selected GUI scale.
- Mouse wheel scrolling is now scoped to the group or spell pane under the cursor.

## Ward Book + Uncapped Wards + Grimoire Selector 1.3.4

### Added
- Added the **Ward Book**, a dedicated searchable handbook for permanent Ward Core modules.
  - Catalog is sourced from the live Ward-compatible registry and currently contains 65 valid Ward Stone payloads.
  - Shows Environment vs Trigger category, recommended target rule, Magic Flow type, payload-specific base passive/active MF costs, description, and leveling behavior.
  - Includes dedicated Basics, Targeting, and Leveling reference pages.
  - Craft with a book, paper, amethyst shard, and obsidian.
- Added server-persisted Grimoire selection from the Grimoire GUI.
  - Click a stored spell roll to preview it, then choose **Use Selected Spell** to make that exact roll active.
  - The selected row is persisted on the actual held Grimoire through a server packet.
  - Grimoire rows show each roll's mana cost and cooldown so same-recipe variants are distinguishable.
- Grimoires can now hold multiple rolls of the same spell recipe when their exact SpellInstance data differs (name, mana, cooldown, level, upgrades, etc.).

### Changed
- Removed the gameplay Lv.10 ceiling from scalable Ward Core modules.
  - Scalable wards are effectively uncapped and can continue leveling while the Ward Core can meet the increasing Magic Flow requirements.
  - MF cost remains linear at +30% of base per level.
  - General ward spell power now uses diminishing returns: `1 + 0.12 * sqrt(level - 1)`.
  - Environmental work throughput continues scaling logarithmically to prevent high ward levels from multiplying server scan work linearly.
  - Binary/non-scalable protections remain Lv.1.
- Old saved ward levels above 10 are no longer clamped back to 10 when loaded.
- Removed two stale Ward combo declarations (`bubble`, `frost`) that could never form a valid Ward recipe because those payloads do not support target-shaped activation.
- Updated the OurMagic Guide to point players to the Ward Book and describe uncapped ward leveling and Grimoire spell-roll selection.

## Linked Quantum Storage + Ward Levels 1.3.3

### Added
- Added persistent same-dimension Quantum Storage Core networks.
  - Use the Magic Linker on one Quantum Storage Core, then another core at any distance in the same dimension.
  - Every linked core acts as a terminal into the combined Crystal Drive Bays around every core in the network.
  - Overlapping bay ranges are deduplicated, and local bay scans remain cached per core.
  - Networks can contain up to 32 cores and persist through world saves/restarts.
  - Existing networks can be extended or merged; selecting another core already in the same network unlinks that target.
  - Network management is restricted to the player who created the network (or server operators) after the network is created.
- Added per-module Ward Core levels.
  - Scalable ward modules can be adjusted from Lv.1 through Lv.10 directly in the Ward Core screen.
  - Ward level is persisted in world data and existing saved modules migrate safely to Lv.1.
  - Higher levels increase passive and active Magic Flow costs.
  - Active spell wards such as Missile receive increasing spell level/power, making offensive wards materially stronger.
  - Environmental/status wards scale relevant behavior such as growth processing, alarm response, weakening/stasis strength, mana drain, sanctuary healing, and other applicable effects.
  - Binary protections with no meaningful strength axis remain capped at Lv.1.

### Changed
- Quantum Storage screens and Magic Linker HUD now show linked core count in addition to bays, drives, and storage usage.
- The Magic Linker now recognizes Quantum Storage Cores as link sources even though the core is not a block entity.
- Ward Core module rows now expose level down/up controls and show the live scaled Magic Flow costs.

## Ward Core Refactor 1.3.0

### Added
- Added the Ward Core management screen for permanent territory wards.
  - Switch between Sphere, Cube, and Custom territory shapes.
  - Adjust radius within the range unlocked by the connected Ward Stone multiblock.
  - Visualize the territory outline.
  - Enable, disable, and remove installed Ward Diagram modules.
  - View Magic Flow storage/capacity, module slots, and perimeter-link status.
- Added optional Custom territories defined by explicitly linked Ward Perimeter Stones.
  - Custom boundaries use the linked X/Z polygon instead of the old min/max cuboid.
  - Radius controls the Custom territory's vertical reach.
- Added shared persistent Ward Core territory data.
  - Installed modules reference one cached territory instead of duplicating the full block set per ward.
  - Old `Spaces`/`Cells` ward saves migrate into one shared legacy territory and remain readable across saves.

### Changed
- Permanent Ward Diagrams are now treated as installable Ward Core modules.
- Temporary wand-cast wards remain a separate spell-ward system.
- A single Ward Stone starts with 4 module slots, radius 8, and 100,000 MF capacity per type.
- Each additional touching Ward Stone adds +1 module slot, +2 maximum radius (up to 15), and +100,000 MF capacity per type.
- Ward Perimeter Stones are optional unless the core is in Custom mode.
- Pure environmental ward recipes no longer require Hostile/Player/Animal target selection.
- Ward Crafter ward recipes now output Ward Diagrams only; permanent ward recipes are no longer stored in Grimoires.
- Permanent entity-triggered wards can continue executing while their owner is offline.
- Ward HUD/Tuner language now reports territories and modules rather than the old duplicated ward volumes.

### Fixed
- Fixed permanent ward geometry being recomputed every server tick by caching territory data until shape/radius/perimeter/core limits change.
- Fixed biome-changing ward operations affecting the rectangular bounding box outside Sphere/Custom territories.
- Fixed Ward Core removal leaving persistent territory/perimeter metadata behind.
- Fixed multiblock Magic Flow load/consolidation potentially truncating stored energy before the connected Ward Stone capacity was known.

## Current Branch

### Added
- Added a typed magic energy system with Arcane, Fire, Water, Earth, Life, and Storm energy.
- Added magic accumulator crystal blocks for each energy type.
  - Accumulators harvest energy from nearby thematic blocks.
  - Accumulators store their own energy type and output through adjacent receivers or linked receivers.
  - Output is split across all valid receivers from one shared per-tick budget.
- Added a multiblock Magic Battery.
  - Stores all magic energy types.
  - Connected battery blocks consolidate into one shared storage.
  - Capacity scales per block.
- Added a Magic Linker item.
  - Click an accumulator to set it as a source.
  - Click a receiver to toggle a link.
  - Sneak-click an accumulator to cycle transfer mode.
- Added a Magic Linker HUD.
  - Shows accumulator storage, output, mode, and link count.
  - Shows Magic Battery multiblock size, capacity, and stored energy by type.
  - Shows Magic Flow Converter role and linked ward summary.
- Added mana-sight-only transfer particles.
  - Visible to admins, creative players, and spectators for now.
  - Particle thickness scales with transferred energy.
- Added a Grimoire spell viewer with search.
  - Right-click opens the spell index.
  - Sneak-right-click cycles the selected spell.
  - Shows spell details, payloads, shape, mana, cooldown, and recipe requirements.
- Added Warlock Hunt events.
  - Eligible players can be hunted by warlock groups.
  - Hunts spawn near the player and immediately target them.
  - Hunt size scales with difficulty.
  - Hunts are throttled to roughly hourly pressure.
- Added a custom warlock texture.

### Changed
- Magic Flow Converter now accepts Arcane magic energy in addition to RF.
  - Arcane ME converts into ward MF.
  - Existing RF to MF behavior remains.
- Spellcraft now supports selecting and crafting multi-payload spells up to the registry-supported limit.
- Arcane Knowledge books now act as real recipe knowledge sources.
  - Exact known recipes can unlock crafting.
  - Payload knowledge can contribute to combined spell recipes.
  - Arcane Knowledge is consumed when used.
- Grimoire knowledge now spends grimoire magic charge when used for spellcraft or when copying a grimoire spell into a wand.
- Arcane Knowledge books now reliably fill their intended spell count.
- Arcane Knowledge tooltips are compact by default and detailed while holding Shift.
  - Default view shows stored spell recipes.
  - Shift view shows full ingredient requirements.
- Warlock AI was expanded.
  - Warlocks can roll support spells such as heal and regenerate.
  - Support warlocks heal injured hostile mobs and other warlocks.
  - Warlocks exclude player-owned summons from ally healing.
  - Warlocks target players and player-owned summons.
  - Revenge targeting is restored.
  - Warlocks can roll shield and dodge incoming projectiles.

### Fixed
- Fixed Magic Linker interactions being swallowed by accumulator, battery, and converter block right-click handlers.
- Fixed Arcane Knowledge tooltip ingredient truncation for multi-payload spells.
- Fixed spellcraft not recognizing all payload knowledge from multi-spell Arcane Knowledge books.
- Fixed multi-payload spellcraft being blocked by wand spell level.
- Fixed accumulator output multiplying per linked target.
- Fixed grimoire charge not being consumed consistently when used as spellcraft knowledge.

### Assets and Data
- Added blockstates, block models, item models, recipes, and language entries for:
  - Arcane Accumulator
  - Fire Accumulator
  - Water Accumulator
  - Earth Accumulator
  - Life Accumulator
  - Storm Accumulator
  - Magic Battery
  - Magic Linker
- Added `assets/ourmagic/textures/entity/warlock.png`.

### Verification
- `.\gradlew.bat build` passes.

## 1.3.5
- Added grouped Grimoire browsing by Payload, Shape, exact Recipe, or All spells.
- Payload groups include combo spells under every payload they contain.
- Shape groups collect all stored rolls sharing a casting shape.
- Recipe groups keep distinct mana/cooldown/upgrades rolls together without deduplicating them.
- Added independent scrolling for group and roll panes and retained exact server-side spell selection.

## 1.3.6
- Summoned entities now treat the owner's current allies as hard-protected targets.
- Allied players can damage a summon without causing retaliation or revenge targeting.
- Summons clear vanilla `lastHurtByMob` revenge memory when the attacker is still an ally.
- Final target changes to owners/allies are vetoed regardless of which AI goal requested them.
- Summon-owned projectile friendly fire (including arrows/fireballs) is blocked against the owner and current allies.
- Removing an alliance immediately makes that player eligible as a normal target again.

