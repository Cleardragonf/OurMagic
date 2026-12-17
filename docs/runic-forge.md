# Arcane Crucible — expandable furnace (II-A)

Base: feature/1.3.32, Forge 1.20.1. The fixed forge platform is superseded.

Build a solid rectangular floor of Runic Forge Bricks, replacing at least one
floor block with an Arcane Heating Core. Minimum outside footprint 4x4, maximum
10x10. Build a complete perimeter wall above the floor, including corners;
interior 2–8 blocks wide/deep, 1–8 blocks tall. Leave the interior and top open.
Place exactly one Arcane Crucible controller in the lowest wall layer.
Walls accept forge bricks, runic glass, drains, heaters and stabilizers.
Example (north up, first wall layer):

```
B B B B B
B . . . B
C . . . D
B . . . B
B B B B B
```

B bricks/glass, C controller, D optional drain. Floor 5x5 with one heater.
Right-click controller with empty main hand to inspect. This example has
9 interior blocks and projected capacity 9000 mB. Add complete wall layers
or rebuild a wider floor to expand. No forced chunk loads.
Casting table, basin, faucet, reservoir and conduit are placeable external
components; they do not need to be part of the chamber.

All new components have provisional models, recipes, loot and creative entries.
The capacity is calculated, not yet actual storage. No fluid, ore processing,
heating energy consumption, transport or casting has been implemented in II-A.
No lava is used or required. Next: persistent controller and magic-energy
receiver, actual molten fluids and smelting, then drain/faucet/casting behavior.

Test minimum and maximum sizes, non-square footprint, incomplete walls, missing
floor/heater, extra controllers, blocked interior, unloaded chunks, and animation.

## II-B: magical heating
Link an Arcane accumulator, battery or relay to the Arcane Crucible controller using the existing Magic Linker (source first, controller second). Both Arcane and Fire ME are accepted, up to 50,000 each. Link a Fire Accumulator or a battery/relay carrying Fire ME as well. Sneak-right-click with an empty main hand to toggle heating; normal empty-hand right-click reports heat and stored energy. A complete chamber is required. The controller checks validity every second and disables heat if invalid. Every five ticks, heating consumes 1 + floor(stabilizers/4) Arcane ME and 40 + 2*volume + 20*heaters Fire ME (both required; neither is spent if either is insufficient) and increases heat by up to 40 degrees. Maximum temperature is min(3500, 800 + 200*heaters + 150*stabilizers). Without energy or when disabled, heat falls by six degrees per five ticks to ambient 20. Heat, energy and enabled state persist in NBT. These are provisional gameplay values. Actual fluids and ore processing remain unimplemented. Test link simulation, energy conservation, heat loss, save/reload and structure invalidation.

## II-C/D initial melting prototype
Registered Forge source and flowing fluid identities: copper, gold and iron. They use tinted vanilla animated lava sprites as placeholder artwork, not lava as fuel. No world fluid blocks, buckets, rendering inside the chamber or fluid capability yet. Controller persists a single input stack, progress and separate molten amounts. Right-click with supported raw ore, ore block or ingot to load a stack; sneak-right-click holding a supported input to retrieve queued items. Empty hand inspects; sneak-empty-hand toggles heat. Melting requires both energy types, valid chamber, available shared capacity and temperature (copper 500, gold 650, iron 800). Each item takes 40 powered ticks; raw ore/ore blocks yield 288 mB, ingots 144 mB. Input drops on controller break; stored liquid is lost on controller break in this prototype. No extraction yet; do not use valuable materials until casting is implemented. Existing liquid amounts survive smaller chamber rebuilds but further melting stops if capacity is exceeded. Values provisional. Test save/reload, full capacity, power loss, wrong ore, mixed liquid storage and controller removal.

## II-C visual rendering
The controller now synchronizes validated chamber bounds and molten amounts to clients on change. A block entity renderer draws stacked, full-bright, tinted animated fluid surfaces and side faces within the chamber, with height proportional to millibuckets. Rendering is virtual (no placed fluid blocks), clamps to chamber height, and disappears if structure validation fails. Metal layer order is copper, gold, iron for now. Texture assets are provisional. No fluid extraction or faucet animation yet. Testing deferred per project plan.

## II-E initial fluid transport
Place a drain in a validated wall, connect a faucet directly or using connected Runic Conduits, and put a Molten Reservoir directly below the faucet. Sneak-click the drain with empty hand to cycle copper/gold/iron. Empty-hand right-click faucet toggles flow; redstone also opens it while powered. One unambiguous drain per conduit network; bounded 64-position discovery. Transfer up to 72 mB per five ticks, only above the selected metal's melting temperature. Reservoir holds one metal, 16,000 mB, persists in NBT and exposes Forge fluid capability. Full/incompatible receivers stop transfer. Colored particle stream is a provisional pouring effect, not a liquid mesh. Reservoir contents are lost if broken; no casting yet. Conduits are routing blocks, not tanks. Testing deferred.

## II-F: fine-grained casting
33 reusable molds cover swords, shields, pickaxes and armor. Each output stores Part and Material IDs independently. Place casting table below faucet, insert mold by right click, select metal at drain, open faucet. Table accepts only exact remaining volume and one fluid type; after 40 cooling ticks collect output with empty hand. Sneak-click empty table to retrieve mold. Basin without mold casts nine-ingot blocks (1296 mB). Both expose fill-only Forge capability, persist mold/output/liquid/cooling, and drop solid inventory on removal; unfinished liquid is lost. Mold recipes use provisional distinct patterns; icons are placeholder ingots. Armor assembly, soft materials, component durability, stats, individual rendering and custom alloys remain future work. Testing deferred.

## III: material stats and alloying
Seven metals share a central material stat record (durability, hardness, sharpness, protection, weight, conductivity, capacity, efficiency, stability, affinity). Component tooltips show these base stats; actual equipment attributes and component-specific weighting come with assembly. Append-only molten IDs preserve existing saves. Catalyst right-click on enabled hot controller performs one atomic batch, consumes required liquid volumes plus Fire ME at 2 per output mB and Arcane ME at output/24. Bronze: 432 copper + 144 iron + flint at 950; Mithril: 288 iron + 144 gold + quartz at 1250; Arcanite: 288 gold + 144 copper + amethyst shard at 1500; Emberium: 288 copper + 144 iron + blaze powder at 1800. All volumes mB. Bronze is a fictional gameplay alloy, not historical copper-tin bronze. Alloy recipes and stats provisional. Alloys support all 33 molds, transport, rendering and basin casting into nine-ingot non-placeable billets; billets split into ingots in crafting grid and both remelt. Alloying is immediate, not timed; unique artwork and further materials deferred. Testing deferred.

## IV-A assembly altar
Nine blueprints: blade, hilt, sword, shield, pickaxe, helmet, chestplate, leggings, boots. Sneak empty-hand click cycles blueprint when empty; when loaded it returns the last inserted component. Normal click with a component inserts one into the first matching named slot; empty hand lists missing slots or assembles and delivers completed item. All components are stored as nested item NBT, including distinct left/right materials. Blade and hilt are sword subassemblies. Leather is a provisional soft component. Altar persists parts and drops them on break. Equipment has derived durability; sword/pickaxe attack attributes, pickaxe mining tier and speed, armor protection/toughness and vanilla shield behavior. Rune capacity and conductivity are calculated but not yet consumed. Vanilla placeholder icons and armor textures; custom shield rendering, component replacement, individual wear, GUI, inscriptions and mana abilities pending. Testing deferred.

## IV-B soft materials and Runic Loom
18 soft materials: nine natural and nine infused. Five new raw hide items drop from adult wild mobs on player kills (65% base +10% per looting level, capped; tamed animals excluded). Existing rabbit hide/string/leather/phantom membrane are inputs. Right-click loom with raw material to process; hold processed fabric in main hand and catalyst in offhand for infusion. Current loom consumes items instantly and does not yet draw mana. Armor lining accepts all fabrics and legacy leather; padding and strap are optional additional slots, and grips/bindings accept fabrics. Existing equipment remains valid. Resistance sums across worn runic armor, capped at 75%; padding contributes 25% of material resistance and strap 10%. Vanilla damage classifications only (fire, freeze, lightning, drowning, fall/impact, magic, wither, melee/projectile); current spell system uses generic magic sources, so true per-element spell routing and wind/life/dimensional classifications remain pending. Weight is stored but not yet applied to movement. Placeholder textures, balancing values, loom GUI and timed magical infusion pending. Testing deferred.

## IV-C assembly GUI
Right-click altar to open responsive Arcane UI. Nine blueprint buttons, up to 15 named filtered one-item slots, optional padding/strap markers, player inventory and shift-click routing. Blueprint changes require empty workbench and cursor. Preview and durability/rune capacity shown when complete; assemble button sends vanilla menu button request, validated server side against actual components and distance. Output goes to player inventory or drops if full. Existing named-slot NBT remains compatible. No custom 3D preview or replacement/repair workflow yet. Testing deferred.

## IV-D permanent fusion, repair and recycling
Fused items cannot be disassembled or have individual components replaced. Durability is tracked per whole item. Sneak-right-click the heated crucible with fused damageable equipment to fully repair: requires every original metal in molten storage and each original fabric type in main inventory, with each quantity ceil(original quantity * damage / max durability), minimum one per material. Original composition, tags, name and enchantments remain unchanged. Repair uses Fire ME 2 per mB and Arcane ME ceil(mB/24), minimum one. Normal right-click queues fused equipment or cast parts for destructive recycling; after 40 powered ticks, at hottest constituent melting point and with enough shared capacity, all original metal volumes return to storage and original soft materials drop separately above the controller. No intact parts, no alloy decomposition, no recovery of enchantments/runes. Recovery is independent of wear. Repair guards disable ordinary ingredient and same-item repair hooks and cancel anvil operations with a second item; vanilla grindstone/XP Mending interactions need verification later. No separate maintenance GUI yet. Testing deferred.

## IV-E dynamic color foundation (client side)
Registered Forge item color handlers for cast runic components, processed/infused fabrics, and all nine runic assembly items. Metal and soft-material colors are looked up from the existing authoritative nested component NBT; no cosmetic material copy is stored. Equipment icon color blends its metal components weighted by each mold's actual casting volume, including nested blade/hilt pieces; individual cast parts and fabrics use their own palette. Unassembled or invalid stacks remain neutral and existing save format is unchanged. This is an initial inventory/hand item-tint pass using existing placeholder model sprites, **not** distinct per-component pixel masks, a dedicated shield geometry renderer, or worn armor textures. Different metals within one item currently blend into one color rather than appearing in physically distinct regions. No repair/recycling rules changed. Next rendering pass: custom grayscale masks and separate material-tinted layers for each visible structural region, plus matching equipped armor and shield views. Client visual tests remain deferred.

## IV-F per-component baked item models
All nine assembly models now use explicit tinted cuboid faces with stable named-slot indices, instead of averaging metals. Nested sword blade and hilt paths retain their individual colors. Left/right tips, edges, plates and joints are mapped independently. Fabric grip, lining, padding and strap indices use their own palettes. Optional absent fabrics render as a neutral dark structural region for now. The models are provisional low-poly geometry with a neutral vanilla texture, not final custom pixel artwork. Shield item geometry includes rear grip and binding, but blocking pose and worn armor rendering are not changed in this pass. No new NBT or gameplay changes. Compilation and visual testing deferred.

## IV-G worn equipment and shield pose
Runic armor now supplies a client-only humanoid armor model through Forge's item extension, using a neutral texture and independently tinted geometry attached to the animated head, torso, arms and legs. All four armor blueprints read the same saved slot names as their item models; absent optional fabrics are omitted on worn geometry. Unassembled armor falls back to vanilla iron appearance. The shield now has a blocking item predicate and a separate baked model with distinct first-/third-person transforms for both hands; geometry and material indices are preserved. No NBT, repair, stats or recycling changes. Provisional geometry and transforms require later in-game tuning, including slim skins, child mobs, armor trims/glint and shield orientation. Compilation and gameplay testing deferred.

## IV-H material surface atlas
Added a deterministic 512x512 grayscale surface atlas with 25 independently indexed 64x64 tiles (7 metals, 18 natural/infused fabrics) plus a neutral tile. Worn armor selects each region's UV variant from its actual manufacturing slot, retaining the existing material tint and optional fabric omission. Surface patterns include brushed iron, hammered bronze, polished gold, crystalline alloys, fissured emberium, fur, hide and woven elemental patterns. These are provisional pixel patterns, not emissive or physically based materials. The neutral texture was also regenerated as a valid white PNG. Inventory/held equipment still uses the prior neutral surface pending a stack-aware baked model texture pass. No gameplay changes; build and visual testing deferred.

## IV-I stack-aware item surfaces
The existing armor atlas is split into 26 independently stitched sprites (25 material tiles and neutral) via the vanilla block atlas unstitch source. A client-only baked-model wrapper resolves the existing shield blocking override first, then remaps each tinted face's UVs to the sprite chosen from the original component slot. The original geometry, transforms, color tint, and vertex data are preserved; optional absent padding/strap faces are omitted on valid assemblies. All nine assembly items, cast components and fabrics use the same surface indices as worn armor. Cast components and fabrics now use provisional cuboid silhouettes rather than remapping transparent vanilla sprites onto opaque surfaces. No combination-specific models or new item NBT. Compilation, resource reload, shield poses, render passes, glint and visual testing deferred; emissive effects and individually shaped cast parts are still pending.
