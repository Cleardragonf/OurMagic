# OurMagic 1.3.19 — Consolidated Deployment Change Notes

**Minecraft:** 1.20.1  
**Forge:** 47.4.1  
**Java:** 17  
**Mod version:** 1.3.19  
**Network protocol:** 4  

This document consolidates the changes completed during the current development pass, from the wand persistence fix through the 1.3.19 Camouflage Ward light-suppression fix. It is intended as the deployment/release note for this build.

## Deployment headline

This release substantially refactors permanent wards, Quantum Storage, multiblock discovery, Grimoire spell management, GUI scaling, summon ally protection, Air Bubble behavior, and Camouflage visibility. The latest Camouflage design supersedes the intermediate projection-shell experiments: **entities are hidden automatically, blocks are hidden only when explicitly selected with the Ward Tuner, and outside viewers also lose shadows, particles, Magic Flow trails, and client-side block light from hidden content.**

## Wand creation and persistence

- Fixed random wands rerolling after they had already been received.
- Random wand generation is now server-authoritative and stored in wand NBT.
- Raw wands introduced by vanilla `/give` or another mod initialize exactly once on the server.
- Tooltip/name rendering no longer causes client-side wand randomization.
- Added compatibility for both command forms:
  - `/ourmagic wand [target]`
  - `/ourmagic give wand [target]`
- Both command paths use the same wand-generation routine.

## Permanent Ward Core redesign

- Replaced duplicated per-ward protected volumes with one persistent territory owned by the Ward Core.
- Permanent Ward Diagrams are installed as modules on the core rather than behaving like temporary spell wards.
- Temporary wand-cast wards remain a separate system.
- Added Ward Core management UI for:
  - territory shape,
  - radius,
  - boundary outline,
  - module enable/disable,
  - module removal,
  - module levels,
  - Magic Flow state/capacity.
- Territory modes:
  - **Sphere** — simple radius around the core.
  - **Cube** — cubic radius around the core.
  - **Custom** — optional advanced X/Z polygon defined by linked Ward Perimeter Stones; core radius controls vertical reach.
- Perimeter Stones are optional unless Custom mode is selected.
- Additional touching Ward Stones expand module slots, Magic Flow capacity, and allowable territory range.
- Environmental wards no longer require meaningless Hostile/Player/Animal targeting choices.
- Permanent entity-triggered wards can continue functioning when the owner is offline.
- Legacy saved ward `Spaces`/`Cells` data is migrated into shared territory data.
- Territory geometry is cached and rebuilt only when topology/configuration changes instead of every server tick.
- Biome-changing wards respect actual Sphere/Custom geometry instead of the enclosing AABB.
- Breaking a Ward Core cleans up persistent territory/perimeter metadata.

## Multiblock and machine-network performance refactor

- Removed `MultiblockShapeHelper` from Ward Stone and Magic Battery topology detection.
- Ward Stones and Batteries now expose local one-block selection/collision shapes.
- Added cached connected-block network resolution for Ward Stone and Magic Battery networks.
- Ward Stone topology is cached up to its existing connected-stone limit.
- Magic Battery topology now consistently uses its 64-block logical limit.
- Battery energy consolidation and Ward Core Magic Flow consolidation occur once per topology revision instead of from repeated flood-fills.
- Merged multiblock renderers use cached topology instead of rediscovering the machine every render.
- Quantum Storage remains a range-based network and now caches nearby Drive Bay positions rather than repeatedly scanning the full 17×17×17 area.
- Drive Bay/core placement/removal invalidates only relevant cached storage topology.

## Linked Quantum Storage terminals

- Quantum Storage Cores can now be linked over large distances within the same dimension.
- The Magic Linker can select one Quantum Storage Core and link it to another remote core.
- Every linked core acts as a terminal into the same logical storage network.
- Search, insert, extract, capacity, and summaries aggregate Drive Bays around all member cores.
- Local Drive Bay radius remains 8 blocks per core; the system does not create a giant world-radius scan.
- Overlapping Drive Bays are deduplicated.
- Linked networks persist across server/world restarts.
- Networks support up to 32 cores as a safety limit.
- Network-management ownership is enforced; the owner or an operator controls adding/removing/merging terminals.
- Existing storage cores remain local until explicitly linked.

## Ward levels

- Added independent levels to scalable Ward Core modules.
- Removed the previous hard Lv.10 gameplay cap.
- Scalable ward levels can continue increasing as long as the Ward Core can satisfy the required Magic Flow capacity.
- Binary/non-scalable protections remain effectively Lv.1 so players are not charged more for no gameplay benefit.
- Magic Flow cost scales by:
  - `1 + 0.30 × (level - 1)`
- General ward spell power uses diminishing returns:
  - `1 + 0.12 × sqrt(level - 1)`
- Environmental work/throughput scales logarithmically to avoid turning very high levels into proportional server scan load.
- Existing saved modules without a level load safely as Lv.1.
- Levels above 10 are no longer clamped on load.
- Ward Core UI supports level controls, including faster multi-level adjustment.

## Ward Book

- Added a dedicated craftable **Ward Book** separate from the general OurMagic Guide.
- The Ward Book catalogs the valid Ward Stone payloads and provides more detailed ward-specific help.
- Includes searchable ward entries plus Basics, Targeting, and Leveling guidance.
- Entries describe Environment vs Trigger behavior, targeting, Magic Flow type, passive/active costs, scaling, and effect summary.
- Cleaned stale Ward recipe declarations that could not form valid Ward recipes.
- The general OurMagic Guide now points players toward the dedicated Ward Book.

## Grimoire spell management

- Grimoires now preserve and select exact `SpellInstance` rolls rather than identifying a spell only by recipe key.
- Multiple variants of the same payload/shape can coexist when they have different mana cost, cooldown, level, name, upgrades, or other stored values.
- The Grimoire GUI can select the exact stored roll and persists that selection to the real server-side book.
- Mana cost, cooldown, level, and upgrades from that exact selected spell are used by the existing Grimoire source behavior.
- Added grouped Grimoire browsing modes:
  - **All**,
  - **Payloads**,
  - **Shapes**,
  - **Recipes**.
- Payload groups include combo spells under every payload they contain.
- Recipe groups keep separately rolled versions together without merging them.
- Search operates inside the selected group.
- The Grimoire remains a spell library/source in this release; the book itself was not converted into a direct casting weapon.

## Responsive GUI overhaul

- Reworked the Grimoire into a responsive layout using Minecraft's already-scaled `Screen.width`/`Screen.height`.
- Fixed Grimoire clipping and crowding at GUI Scale Auto and non-default GUI scales.
- Added adaptive pane widths, row counts, spacing, footer reservation, and pixel-width text truncation.
- Added compact detail mode when logical screen height is small.
- Added a shared responsive scaling layer for fixed-layout OurMagic interfaces.
- Applied to the OurMagic Guide, Ward Book, Ward Core, Wand, Spellcraft, Ward Crafter, Quantum Storage, Crystal Drive Bay, Arcane Quarry, Player Upgrades, Teleport Portal, Scry selector, Chant screen, and relevant HUDs.
- Mouse clicks, drags, scrolling, slot hovers, and custom hit-tests are translated through the responsive coordinate system.
- Fixed a duplicate `mouseClicked(...)` override introduced during the Chant screen responsive pass.

## Summon ally immunity

- Summoned entities now treat their owner and the owner's current allies as hard-protected targets.
- An ally can hit a summon without triggering retaliation.
- Vanilla `lastHurtByMob` revenge memory is cleared when it references a current ally.
- Target changes to owner/current allies are vetoed even when requested by another AI goal.
- Summon-owned melee/projectile friendly fire against owner/current allies is blocked.
- The protection is dynamic: if the alliance is removed, the player becomes a normal eligible target again.

## Stable Air Bubble Ward

- Reworked Air Bubble from continuous Anti-Water-style clearing into a stable maintained underwater enclosure.
- Uses the actual Sphere/Cube/Custom territory surface.
- Builds/seals the boundary first, then removes interior water/waterlogging once.
- Preserves existing solid terrain/buildings inside the ward.
- Stops participating in the rolling 256-block environmental scan after initialization.
- Normal passive Magic Flow sustains the enclosure without repeatedly charging active-use costs for vanilla water-source attempts.
- If power is lost, the module is removed/disabled, or territory changes, the generated enclosure is removed once and normal water physics can reclaim the area.

## Camouflage Ward — final deployed behavior

The final Camouflage model deliberately replaces the intermediate visible-shell, void-mask, and projected-dome experiments used during development.

### Territory/entity concealment

- The Camouflage boundary itself is not rendered as a visible wall or dome.
- Entities inside an active Camouflage territory are automatically hidden from outside viewers.
- Outside mob AI cannot acquire living targets protected inside an active Camouflage territory.
- Existing cross-boundary target/revenge state is cleared when appropriate.
- Outside entity rendering is suppressed without changing authoritative server entity state.
- Vanilla entity shadows are also suppressed so a hidden mob/player cannot be revealed by its blob shadow.

### Manual block concealment

- Block camouflage is intentionally explicit instead of algorithmically guessing scenery.
- Bind a Ward Tuner to the Ward Core.
- Right-click air with the bound tuner to enter **CAMOUFLAGE SELECT** mode.
- Right-click an eligible block inside the ward territory to toggle that exact position hidden/visible for outside viewers.
- Selected hidden block positions persist with the Ward Core.
- Selections outside a resized/reconfigured territory are pruned.
- Real server blocks are not deleted or replaced by the final camouflage design.
- Outside break/right-click protection applies to manually hidden blocks.
- Selection outlines for hidden blocks are suppressed.

### Ward Stone flicker fix

- Ward Stones are `ENTITYBLOCK_ANIMATED`, so hiding them via temporary client-side AIR caused block-entity synchronization to reintroduce the model every update.
- Selected Ward Stones now remain logically present on the client and are filtered directly by the Ward Stone block-entity/multiblock renderer.
- This removes the repeated visible/hidden flicker while preserving client synchronization.
- Multiblock Ward Core rendering filters exact camouflage-selected stone positions even when a different stone is the render master.

### Particle and Magic Flow concealment

- Particles inside an active Camouflage territory are suppressed for outside viewers during the client particle render pass.
- This includes vanilla and OurMagic/modded particle render types.
- Magic Flow transfer visualization is withheld from outside viewers when a transfer endpoint belongs to an active Camouflage territory, preventing a trail from pointing directly to a hidden Ward Stone.
- Viewers inside the territory retain normal effects.

### Light concealment

- Camouflage-selected Ward Stones suppress their client-side block-light emission for outside viewers.
- The real server light/game state is unchanged.
- Ward Stone lighting is changed through a transient client-only block-entity camouflage flag, preserving the no-flicker render fix.
- Client lighting is recalculated only when camouflage-hidden light state changes, avoiding per-tick relight churn.
- Other selected luminous blocks trigger local light-engine rechecks when hidden/restored so stale propagated light does not continue to reveal them.

## Build and compatibility fixes

- Corrected the Forge Maven repository URL to `https://maven.minecraftforge.net/`.
- Fixed the Ward Core screen `rebuildWidgets()` access level so it correctly overrides Minecraft `Screen.rebuildWidgets()` as `protected`.
- Fixed the duplicate Chant screen `mouseClicked(...)` compile regression.
- Restored the `WorldWards` helper/persistence section after an intermediate Camouflage merge accidentally removed `ApplyResult`, `ComputedArea`, save/load, biome, outline, boundary, and growth helpers.
- Kept deprecation warnings for 1.20.1 APIs as warnings only; they are not treated as release-blocking compile errors.

## Data migration / backwards compatibility

- Existing random wand NBT remains authoritative and is not rerolled.
- Raw/uninitialized wands are initialized once server-side.
- Legacy permanent ward volume data migrates into shared Ward Core territory data.
- Existing ward modules without levels default to Lv.1; saved levels above 10 are retained.
- Existing Quantum Storage remains unlinked/local until a player intentionally links cores.
- Existing legacy Camouflage placeholder states from experimental versions are restored where migration data exists; the final release does not create visible projection/facade shells.
- Existing Grimoire spell libraries remain readable while exact spell-instance selection/grouping is added.

## Deployment requirements

1. Use the same **OurMagic 1.3.19** build on the dedicated server and every client.
2. The current network protocol is **4**; mismatched older clients/servers should not be mixed with this build.
3. Build with Java 17:
   - `./gradlew clean build` (Linux/macOS)
   - `.\gradlew clean build` (Windows PowerShell)
4. Confirm `BUILD SUCCESSFUL` before deployment.
5. The expected release artifact is produced under `build/libs/` with base archive name `OurMagic` and version `1.3.19` (normally `OurMagic-1.3.19.jar`).
6. Back up the world before first production startup because this release includes SavedData migration/expansion for Ward Core and linked Quantum Storage systems.
7. After deployment, validate at minimum:
   - random wand purchase/give persists after inventory sync and relog,
   - Ward Core UI/module levels/territory persistence,
   - linked Quantum Storage insert/extract from a remote core,
   - Grimoire exact-roll selection/grouping,
   - summons do not retaliate against allies,
   - GUI Scale Auto and at least one manual scale,
   - Air Bubble remains stable underwater without repeated fluid churn,
   - Camouflage hides selected blocks/entities/shadows/particles/light for an outside viewer and restores normal visibility from inside.

## Release status

This package contains the source changes through **1.3.19**. A local Forge build should be treated as the final release gate; this environment cannot perform the Gradle distribution download needed for a complete Forge build.
