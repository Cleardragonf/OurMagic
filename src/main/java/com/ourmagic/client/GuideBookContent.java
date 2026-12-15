package com.ourmagic.client;

import java.util.List;

/**
 * Text content for the OurMagic Guide. Plain data only so it can be edited without touching rendering code.
 * Line prefixes: "# " = sub-heading, "! " = tip, anything else is a bullet paragraph.
 * Recipe and reagent pages were generated from the mod's recipe JSON and SpellIngredients table.
 */
final class GuideBookContent {
    enum Visual {
        NONE,
        WAND_SHAPELESS,
        WAND_GRID,
        WAND_COMBINE,
        WAND_MODIFIER,
        MODIFIER_ITEMS,
        SPELLCRAFT_UI, SPELLCRAFT_RECIPE, SPELLCRAFT_OUTPUTS, SHAPE_MAP,
        GRIMOIRE_UI, WAND_UPGRADE_UI, PLAYER_UPGRADE_UI, WARD_CRAFTER_UI, RITUAL_MAP, UTILITY_MAP, CREATION_MAP, GUIDE_INDEX, MANA_MAP, XP_MAP, GUIDE_RECIPE, WARD_CRAFTER_RECIPE, ENCHANTING_TABLE_RECIPE, RECIPE, WARD_CORE_UI, WARLOCK_VIEW, WARLOCK_HUNT, SCRY_VIEW
    }

    record Page(String title, String summary, List<String> lines, Visual visual, String recipeId) {
        Page(String title,String summary,List<String> lines,Visual visual){this(title,summary,lines,visual, "");}
        Page(String title, String summary, List<String> lines) {
            this(title, summary, lines, Visual.NONE);
        }
    }

    record Chapter(String title, String summary, List<Page> pages) {
    }

    static final List<Chapter> CHAPTERS = List.of(
        new Chapter("Welcome", "Start here", List.of(
            new Page("Visual Guide", "Updated ritual edition", List.of(
                    "OurMagic brings spellcasting, wards and magical machines to your world.",
                    "Hover illustrations for help. Click the ribbon bookmark to choose a chapter."
            ), Visual.GUIDE_INDEX),
            new Page("Welcome", "What OurMagic is", List.of(
                    "You receive this guide automatically the first time you join a world. Craft another using the shapeless recipe below."
            ), Visual.GUIDE_RECIPE),
            new Page("Using This Book", "Navigation", List.of(
                    "Both pages can contain illustrations, crafting recipes and instructions. Read from left to right.",
                    "Click the right-edge ribbon to open the chapter menu. Select a chapter by name.",
                    "Use the < and > buttons to turn pages. Long topics continue automatically onto extra pages.",
                    "The creative tab named OurMagic lists every item and block in the mod.",
                    "Ward modules have their own detailed handbook: the Ward Book (shapeless: Book + Paper + Amethyst Shard + Obsidian)."
            )),
            new Page("Quick Start", "Your first minutes", List.of(
                    "# 1. Get a wand",
                    "Find Amethyst Shards by mining amethyst geodes.",
                    "@ Wand Recipe",
                    "# 2. Cast",
                    "Hold the wand and right-click. The HUD shows your spell, mana cost, cooldown and mana.",
                    "# 3. Learn",
                    "Right-click an enchanting table with your wand to open Spellcraft. You can craft any spell whose reagents you carry. Arcane Knowledge books and Grimoires let you craft spells without carrying every reagent first.",
                    "# 4. Grow",
                    "Every cast earns spell, wand and magic XP. Spend the points you earn at an anvil."
            )),
            new Page("Progression Map", "Suggested order", List.of(
                    "# Early game",
                    "Wand, first spells, Anchor and Seeker Talismans (Self and Target shapes), a few modifiers.",
                    "# Mid game",
                    "Spell combinations, a Grimoire, player upgrades, Magic Linker, accumulators, Magic Battery, Ward Stone and Ward Crafter.",
                    "# Late game",
                    "Large Ward Cores with levelled modules, Quantum Storage, Arcane Quarry, Teleportation Portals, Resonant Crystal Drives and high-level wands.",
                    "! Warlocks hunt players in the Overworld about once an hour. Be ready."
            ))
        )),
        new Chapter("Mana & Levels", "Your magic stats", List.of(
            new Page("Mana", "The cost of casting", List.of(
                    "You start with 50 MP and regain 5 MP/s. Hover each part of the HUD to learn what it does."
            ), Visual.MANA_MAP),
            new Page("Three Kinds of XP", "What levels what", List.of(
                    "Every successful cast earns 5 spell XP (more with Wisdom modifiers).",
                    "The same cast gives the wand the same XP, and gives you magic XP equal to about one tenth of it (at least 1).",
                    "# Spell level",
                    "Each spell on a wand levels separately, up to level 100. Reaching the next level needs 25 + 10 x current level XP. Every spell level gives 1 spell point.",
                    "# Wand level",
                    "The wand levels too, up to 100. The next level needs 80 + 20 x current level XP.",
                    "# Magic level",
                    "Your player level. 50 XP per level for levels 1-10, 100 for 11-20, 200 for 21-30 and so on. Every level gives 1 magic point."
            ), Visual.XP_MAP),
            new Page("What Levels Give", "Rewards", List.of(
                    "# Spell level",
                    "Spell damage rises by 1.5 percent per level and utility strength by 1 percent per level. Spell points buy spell upgrades.",
                    "# Wand level",
                    "Unlocks more modifier slots: 1 slot at levels 0-4, 2 at 5-9, 4 at 10-14, 7 at 15-19, 11 at 20-24, 16 at 25-29, and more beyond.",
                    "# Magic level",
                    "Magic points can be spent on Max Mana (+10 for 1 point) or Mana Regeneration (+1 per second for 2 points).",
                    "! Use your best spells often. Unused spells never level."
            ))
        )),
        new Chapter("Wands", "Your casting tool", List.of(
            new Page("First Steps", "What a wand is", List.of(
                    "A wand is your main casting tool. Hold it in either hand and right-click to cast its active spell.",
                    "Every normal wand has its own spell list, power value, cooldowns, level and six hot slots.",
                    "Crafted wands are random, so two wands made from the same items can differ.",
                    "A wand always keeps at least one spell.",
                    "Admin Wands exist for operators and creative testing."
            )),
            new Page("Basic Wand", "Exact ingredients", List.of(
                    "Craft a wand with exactly 2 sticks, 1 amethyst shard and 1 glowstone dust.",
                    "The recipe is shapeless. Put the four items anywhere in a 2x2 or 3x3 grid.",
                    "No extra items may be in the grid, or the recipe will not match."
            ), Visual.WAND_SHAPELESS),
            new Page("Example Layout", "One valid pattern", List.of(
                    "Top left: amethyst shard. Top right: glowstone dust.",
                    "Middle left: stick. Bottom left: stick.",
                    "This is only an example. Any arrangement works if the item counts are correct."
            ), Visual.WAND_GRID),
            new Page("What Rolls", "Why wands differ", List.of(
                    "A crafted wand rolls a starting spell and a power value, so some wands cast stronger than others.",
                    "A small number of crafted wands start with extra known spells.",
                    "Wand contents are decided once on the server and then stored on the item, so a wand never rerolls after you receive it.",
                    "Craft more wands when you want a different starting spell. Spare wands can be merged later.",
                    "Wizard villagers also sell random wands for diamonds."
            )),
            new Page("Combining", "Anvil wand merging", List.of(
                    "Open an anvil with an empty hand, then place both wands in its input slots.",
                    "The result keeps known spells from both wands when possible.",
                    "The anvil level cost is refunded, so merging wands is effectively free.",
                    "This is the easiest way to build one wand with many options."
            ), Visual.WAND_COMBINE),
            new Page("Modifiers", "Crafting upgrades", List.of(
                    "Use a crafting grid, not an anvil, to add a modifier. Example: a wand and Redstone add Haste I.",
                    "The wand keeps its spells and gains one level of that modifier.",
                    "A new modifier type needs a free modifier slot. Raising a modifier you already have needs no new slot.",
                    "Each modifier can reach level 25."
            ), Visual.WAND_MODIFIER),
            new Page("Modifier Items", "Hover for details", List.of(
                    "Hover each item to see its modifier.",
                    "The tooltip shows the per-level gain and the limit."
            ), Visual.MODIFIER_ITEMS),
            new Page("Modifier Effects", "What each one does", List.of(
                    "Haste (redstone): cooldowns 8 percent shorter per level, down to 0.35x.",
                    "Focus (quartz): mana cost 6 percent lower per level, down to 0.35x, and range +5 percent per level.",
                    "Potency (netherite ingot): damage +12 percent per level.",
                    "Hardness (diamond): duration of utility effects +10 percent per level.",
                    "Elasticity (slime ball): radius +10 percent per level.",
                    "Wisdom (lapis lazuli): spell XP +15 percent per level."
            )),
            new Page("Spell Sources", "Teaching a wand", List.of(
                    "Hold a wand in one hand and a Spell Paper or a Grimoire with a selected spell in the other, then right-click to teach that spell to the wand.",
                    "Hold a blank Paper in one hand and a wand in the other and right-click to pull the wand's active spell onto the paper. The wand must keep at least one spell.",
                    "Use Spellcraft to create new spell papers or add spells directly."
            ))
        )),
        new Chapter("Casting", "Using your spells", List.of(
            new Page("Basic Casting", "Right-click", List.of(
                    "Hold a wand and right-click to cast the active spell.",
                    "Casting spends mana and starts that spell's cooldown.",
                    "Sneak (Shift) + right-click cycles to the next spell.",
                    "You cannot cast while Silenced. Anti-Magic wards suppress magic inside their territory."
            )),
            new Page("Hot Spells", "Fast selection", List.of(
                    "Each wand has six hot slots for the spells you use most.",
                    "Press 1-6 while holding a wand (either hand) to select the spell assigned to that slot. Your hotbar selection does not change.",
                    "Hold Shift to free the mouse cursor over the wand HUD. Click a spell in the list to pick it, then click a numbered slot to assign it. Clicking a slot with nothing picked selects that slot's spell.",
                    "Drag the spell list or its scrollbar to scroll. Release Shift to return to normal camera control."
            )),
            new Page("Focus Cast", "Careful aiming", List.of(
                    "Hold Alt, then hold right-click with a wand to begin a Focus cast.",
                    "Look in the direction the HUD asks for. Each correct look advances the progress bar. A wrong direction cancels the focus.",
                    "Completing a full bar doubles your power multiplier, up to 100x. Release right-click to cast with the stored multiplier.",
                    "The bar length equals the spell's level, so higher-level spells need more gestures.",
                    "Focus boosts the stat that suits the effect: damage, range, radius, duration or utility."
            )),
            new Page("Chant Cast", "Charged words", List.of(
                    "Press Alt + C while holding a wand to open the Chant window.",
                    "Type the words shown. Completing a set of words raises your chant level, up to 5.",
                    "Your next chant-compatible cast within about 45 seconds gets extra power: x(1 + 1.5 per chant level).",
                    "It also costs less mana: x(1 - 0.15 per chant level), never below 15 percent of normal.",
                    "Chants are consumed by the cast. Esc cancels. Switching away from the wand cancels."
            )),
            new Page("Spell Safety", "Allies and summons", List.of(
                    "Allied players are protected from your hostile spells. Manage allies with `/ourmagic ally` (see Commands).",
                    "Your summons never target you or your current allies, and friendly fire from summon-owned projectiles is blocked.",
                    "Ally status is checked live: removing an ally makes them a normal target again."
            ))
        )),
        new Chapter("Learning", "Finding spells", List.of(
            new Page("Sources", "Where recipes come from", List.of(
                    "Carry the reagents for a spell and Spellcraft lets you craft it.",
                    "Arcane Knowledge books and charged Grimoires teach spell recipes while they are in your inventory.",
                    "Wizard villagers sell books, wands and talismans for diamonds.",
                    "Wands, Spell Papers and Grimoires carry finished spells you can reuse.",
                    "Casting an effect for the first time earns spell advancements in the OurMagic advancement tabs: Combat, Movement, Summons, Support and Wards."
            )),
            new Page("Arcane Knowledge", "Recipe books", List.of(
                    "A Book of Arcane Knowledge is a book that lists spells. Keep it in your inventory: while you carry it, Spellcraft treats those spells (and their effects) as known. It is not used up.",
                    "Monsters can drop one when killed: about 5 percent for most mobs and 50 percent for magic users such as witches, evokers and illusioners.",
                    "Normal drops hold 1 spell (sometimes 2 or 3). Books from Wizard villagers are stronger and hold 2-4.",
                    "Knowing the effects lets you combine them into new spells, as long as you also have the shape talisman."
            )),
            new Page("Wizard Villager", "Trading for magic", List.of(
                    "Wizard villagers use an Enchanting Table as their job block.",
                    "# Trades (all paid in diamonds)",
                    "Level 1: Spell Focus (2), strong Arcane Knowledge book (3).",
                    "Level 2: Anchor Talisman (4), Seeker Talisman (4).",
                    "Level 3: Random Wand (8), Grimoire (10).",
                    "Level 4: Lightning Talisman (12), Stormcall Talisman (14).",
                    "Level 5: Conflux Talisman (18), Sanctuary Talisman (18)."
            )),
            new Page("Spell Paper", "Portable recipes", List.of(
                    "Spell Paper carries one crafted spell.",
                    "Use it with a wand in the other hand to teach the spell, or store it in a Grimoire.",
                    "Paper is helpful when you are not ready to commit a spell to your main wand.",
                    "Spells pulled out of a wand become paper with their level and upgrades intact."
            )),
            new Page("Crafting a Ward Crafter", "Shaped crafting recipe", List.of(
                    "Use a crafting table. Arrange the ingredients exactly as shown.",
                    "Hover any ingredient or the result to see its item name."
            ), Visual.WARD_CRAFTER_RECIPE),
            new Page("Ward Crafter", "Interface at a glance", List.of(
                    "Choose payloads and a compatible target.",
                    "Environmental effects apply to the territory.",
                    "Check requirements, then make a diagram."
            ), Visual.WARD_CRAFTER_UI),
            new Page("Ward Diagrams", "Ward-only recipes", List.of(
                    "Ward recipes are crafted into Ward Diagrams at a Ward Crafter. They are not taught to wands and not stored in Grimoires.",
                    "Right-click a Ward Core while holding a Diagram to install it as a permanent module. The Diagram is consumed when installation succeeds.",
                    "See the Ward chapters for territories, levels and Camouflage."
            ))
        )),
        new Chapter("Spellcraft", "Building spells", List.of(
            new Page("Crafting an Enchanting Table", "Your spell crafting station", List.of(
                    "Spellcraft uses the vanilla enchanting table, not a separate Spell Crafter block.",
                    "Craft the enchanting table as shown, place it, then right-click it while holding your wand."
            ), Visual.ENCHANTING_TABLE_RECIPE),
            new Page("Opening", "Where to craft", List.of(
                    "Right-click an enchanting table with a wand.",
                    "1. Effects  2. Shape  3. Preview",
                    "4. Output buttons  5. Inventory",
                    "! Hover the numbered regions to explore."
            ), Visual.SPELLCRAFT_UI),
            new Page("Build a Spell", "Example: Heal + Self", List.of(
                    "Pick Heal, then Self if available.",
                    "Check the preview and reagent counts.",
                    "Green = enough; red = missing.",
                    "! Effects depend on knowledge and ingredients."
            ), Visual.SPELLCRAFT_RECIPE),
            new Page("Effects", "What the spell does", List.of(
                    "Effects are payloads such as Arrow, Lightning, Heal, Fortify or Shield.",
                    "A spell can hold several effects when your recipe knowledge and wand allow it.",
                    "Combined effects share one shape, so pick effects that make sense together.",
                    "Complex spells cost more reagents and often more mana.",
                    "Many effects such as Anti-Water, Air Bubble, Light, Dark, Camouflage and Lockdown are designed for permanent Ward Core modules. See the Ward Book."
            )),
            new Page("Defensive Effects", "Protective magic", List.of(
                    "Fortify, Fireguard, Fallguard, Blastguard, Agility, Mana Shield and Life Ward are defensive effects.",
                    "Some grant vanilla buffs. Mana Shield and Life Ward use OurMagic's own status logic.",
                    "Fallguard blocks fall damage. Blastguard blocks explosion damage.",
                    "Shield places Temporary Shield blocks and needs one as a reagent."
            )),
            new Page("Shapes", "How the spell travels", List.of(
                    "# Single targets",
                    "Self: you. Target: the creature you look at, or the point, up to 30 blocks. Point: the spot you look at, up to 30 blocks. Block: the block next to where you look, up to 18 blocks.",
                    "# Areas",
                    "Target AOE: up to 8 creatures within 4 blocks of the spot you look at (30 blocks). AOE: up to 8 creatures within 4 blocks of you.",
                    "# Allies and special",
                    "Ally AOE: players within 4 blocks of you. Ally Target AOE: players within 4 blocks of the ally you look at (18 blocks). Items AOE: dropped items within 10 blocks. Water Target AOE: water at the target (18 blocks).",
                    "Only shapes compatible with your effects are offered."
            ), Visual.SHAPE_MAP),
            new Page("Shape Talismans", "Keys for shapes", List.of(
                    "Each shape needs talismans in your inventory.",
                    "Self: 1 Anchor. Target: 1 Seeker. Point: 1 Waypoint. Block: 1 Mason.",
                    "Target AOE: 2 Stormcall. AOE: 2 Conflux. Ally AOE: 2 Sanctuary. Ally Target AOE: 2 Beacon. Items AOE: 2 Magnet. Water Target AOE: 2 Tide.",
                    "Ward target filters need 2 Pulse Talismans.",
                    "Lightning also needs a Lightning Talisman as its reagent.",
                    "! Keep spare talismans nearby. Wizard villagers sell several."
            )),
            new Page("Talisman Recipes", "See the Recipes chapter", List.of(
                    "Every talisman is a plus-shaped recipe with an Amethyst Shard in the middle. The exact outer ingredients for all twelve are listed in the Recipes chapter.",
                    "Talismans are checked in your inventory and used up when you craft the spell, just like reagents.",
                    "! Wizard villagers sell Anchor, Seeker, Lightning, Stormcall, Conflux and Sanctuary Talismans."
            )),
            new Page("Outputs", "Where the result goes", List.of(
                    "Add to Wand teaches the held wand.",
                    "Make Spell Paper creates a portable recipe.",
                    "Add to Grimoire stores the spell in a Grimoire. This costs 25 Grimoire magic charge.",
                    "Ward modules are not made here. Use a Ward Crafter to make Ward Diagrams.",
                    "If a button is disabled, you are missing reagents or the combination is invalid. Hover item icons for exact counts."
            ), Visual.SPELLCRAFT_OUTPUTS)
        )),
        new Chapter("Upgrades", "Growing stronger", List.of(
            new Page("Spell Upgrades", "Main-hand wand at an anvil", List.of(
                    "Right-click an anvil with a wand in your main hand to open the wand screen.",
                    "Pick a spell and spend its spell points on upgrades. Each upgrade costs 1 point.",
                    "Possible upgrades depend on the spell: damage, healing, range, radius, duration, targeting, explosion power and radius, chaining, multistrike, and summon health, defense, armor, attack and speed.",
                    "Targeting lets a spell change to another allowed shape.",
                    "Each spell level earns one point, so level your favorites."
            ), Visual.WAND_UPGRADE_UI),
            new Page("Chaining & Multistrike", "Special upgrades", List.of(
                    "Chaining makes an effect jump to nearby creatures. Sub-upgrades tune the number of entities, jump radius and chain damage.",
                    "Multistrike repeats a cast. Sub-upgrades add extra casts.",
                    "Chaining jumps between nearby entities, and multistrike adds extra casts."
            )),
            new Page("Player Upgrades", "Offhand wand at an anvil", List.of(
                    "Hold a wand in your offhand and right-click an anvil to open Player Upgrades.",
                    "Spend magic points: Max Mana +10 for 1 point, Mana Regeneration +1 per second for 2 points.",
                    "These stay with your character, even if you swap wands.",
                    "Max Mana helps with expensive spells. Regeneration helps frequent casting."
            ), Visual.PLAYER_UPGRADE_UI),
            new Page("The Grimoire", "A spell library", List.of(
                    "Craft a Grimoire with 4 Lapis Lazuli, 2 Amethyst Shards, 2 Paper and 1 Book (see Recipes).",
                    "It stores exact spell rolls. Two Missile spells can coexist if their mana, cooldown, name, level or upgrades differ.",
                    "Right-click to open the library. Search, group by All, Payloads, Shapes or Recipes, then press Use Selected Spell to make that exact roll active.",
                    "Hold a wand in the other hand and right-click to copy the selected spell to the wand."
            ), Visual.GRIMOIRE_UI),
            new Page("Grimoire Charge", "Magic reserves", List.of(
                    "A Grimoire holds up to 1000 magic charge.",
                    "Using its knowledge in Spellcraft costs 25 charge.",
                    "Place the Grimoire on a Lectern and it recharges 5 charge per second.",
                    "Right-click the lectern with an empty hand to take it back."
            ))
        )),
        new Chapter("Creation Magic", "Build and excavate", List.of(
            new Page("Creation Spells", "Place / Dig / Fill", List.of(
                    "Creation spells use sustained casting to build or excavate a selected shape.",
                    "Use the Creation designer in Spellcraft to choose material, source, shape, dimensions and direction.",
                    "Inventory source uses carried materials; magic source conjures permitted blocks.",
                    "Default speed is one block per second. Preview the target geometry before casting."
            ), Visual.CREATION_MAP),
            new Page("Working Safely", "Materials and cancellation", List.of(
                    "Inventory excavation uses appropriate harvesting tools and can collect containers and bucket liquids.",
                    "Cast again or use `/ourmagic cancelcast` to stop a sustained spell.",
                    "Limits: 16 blocks per axis and 1024 cells per recipe. Permissions and material checks still apply."
            ))
        )),
        new Chapter("Utility Magic", "Copy and relocate", List.of(
            new Page("Copy and Paste", "Blueprints", List.of(
                    "COPY + Target: cast at corner A, then corner B, with paper in your inventory.",
                    "The schematic records the structure's block states. PASTE + Target uses inventory materials and spends a schematic use.",
                    "Hold the schematic in your offhand or carry one unambiguous schematic."
            ), Visual.UTILITY_MAP),
            new Page("Pack and Unpack", "Move a structure", List.of(
                    "PACK + Target: select corners A and B, then cast at an empty Magical Chest outside the selected region.",
                    "UNPACK + Target: aim at the packed chest and clear the indicated destination.",
                    "The animated blocks travel into or out of the chest. Limits: 32 per axis, 4096 cells.",
                    "Test valuable container relocation in a disposable world first."
            ))
        )),
        new Chapter("Ritual Magic", "Chalk, offerings and activation", List.of(
            new Page("Runic Chalk", "Draw on a dry floor", List.of(
                    "Craft bone meal + calcite + amethyst shard (shapeless).",
                    "Sneak + right-click the floor to cycle designs. Right-click to preview, then repeat to inscribe.",
                    "A fixed overhead camera shows the entire drawing path. Sneak to cancel; your previous view is restored. Water, rain and broken floor can ruin a circle.",
                    "Left-click an offering rune to deposit one item; sneak + left-click deposits the held stack. Right-click withdraws one; sneak + right-click withdraws a stack."
            )),
            new Page("Transmutation", "Reusable equivalent exchange", List.of(
                    "North slot: one plain output sample. Remaining three slots: up to 16384 matching items per input rune with sufficient total value.",
                    "Cast TRANSMUTE + Block at the center floor block. The sample remains; inputs become the output.",
                    "TV: copper/amethyst 16, iron 32, gold 64, emerald 256, diamond 512. Copper, iron, gold and diamond blocks count as nine units.",
                    "Output rounds down. Mana = spell cost + one MP per 64 TV (rounded up). If mana is insufficient, the ritual drains health down to half a heart. All input offerings are consumed even if power runs out. Only funded output materializes; excess dissipates. Maximum 16384 output items per cast."
            ), Visual.RITUAL_MAP),
            new Page("Summoning", "One successful use", List.of(
                    "North: one bone (skeleton), rotten flesh (zombie), leather (wolf), or iron block (iron golem).",
                    "East: amethyst shard. South: glowstone dust. West: paper. One of each.",
                    "Aim at the center and cast Summon Undead, Beast, Guardian or Random + Point, matching the essence.",
                    "The creature lasts 30 seconds. The circle and offerings are consumed on success."
            ), Visual.RITUAL_MAP),
            new Page("Location Portal", "Reusable travel", List.of(
                    "First (north) slot: one lodestone-bound compass in the current dimension.",
                    "Next clockwise: ender pearl, then amethyst shard. Leave other slots empty.",
                    "Aim at the center and cast WARP + Self. Destination lodestone must be loaded with safe adjacent space.",
                    "The compass remains; the pearl and shard are consumed. This is direct travel, not a standing portal."
            )),
            new Page("Realm Gateway", "Three successful uses", List.of(
                    "First (north) slot: eye of ender. Next clockwise: diamond, then amethyst shard. Leave other slots empty.",
                    "Aim at the center and cast WARP + Self. Travels to the Arcane Realm, or back to the Overworld from that realm.",
                    "Arrivals use a safe position near the destination spawn. Bring chalk and return ingredients.",
                    "The realm uses flower forest terrain in this first version. Test in a new disposable world."
            )),
            new Page("Realm Creation", "Create a dimension", List.of(
                    "In the Overworld, inscribe a radius-8 Realm Creation circle.",
                    "North (slot 1): Nether Star. South (slot 5): Amethyst Shard. Drop an Eye of Ender into the center with Q (do not right-click the eye).",
                    "Cast Realm Creation + Target anywhere inside the circle. Cost: spell MP + 100. The circle weaves a new dimension, glows green and issues its address.",
                    "Creation never opens a portal. Take the address to a separate Realm Gateway. Realms persist without mana."
            )),
            new Page("Realm Biomes", "Slots 2, 7 and 8", List.of(
                    "Grass Block: plains; Sand: desert; Snow Block: snowy plains; Jungle Sapling: jungle; Mycelium: mushroom fields.",
                    "Oak Sapling: forest; Blue Ice: ice spikes; Acacia Sapling: savanna; Cherry Sapling: cherry grove; Cactus: badlands.",
                    "Spruce Sapling: taiga; Dark Oak Sapling: dark forest; Birch Sapling: birch forest; Mangrove Propagule: mangrove swamp; Lily Pad: swamp.",
                    "Bamboo: bamboo jungle; Sunflower: sunflower plains; Poppy: flower forest; Red Sand: eroded badlands; Goat Horn: meadow."
            )),
            new Page("Exotic Biomes", "Biome choices continued", List.of(
                    "Packed Ice: frozen ocean; Kelp: ocean; Tropical Fish: warm ocean; Prismarine: deep ocean.",
                    "Moss Block: lush caves; Dripstone Block: dripstone caves; Sculk: deep dark.",
                    "Netherrack: nether wastes; Crimson Fungus: crimson forest; Warped Fungus: warped forest; Soul Sand: soul sand valley; Basalt: basalt deltas; End Stone: end highlands.",
                    "Unusual biome and terrain combinations may lack safe landing sites."
            )),
            new Page("Realm Terrain", "Slot 3", List.of(
                    "Stone or Dirt: normal terrain; Deepslate: amplified; Feather: End-style islands; Obsidian: Nether-style terrain; Smooth Stone: flat terrain.",
                    "Empty defaults to normal terrain."
            )),
            new Page("Realm Environment", "Slot 4", List.of(
                    "Clock or empty: normal day/night cycle.",
                    "Sunflower: fixed noon; Coal: fixed midnight; Glowstone Dust: fixed noon with high ambient light; Soul Torch: fixed midnight with low ambient light.",
                    "These affect dimension lighting and sky time, not independent weather."
            )),
            new Page("Realm Features", "Slot 6", List.of(
                    "Empty or Bone Meal: natural features.",
                    "Compass: checkerboard mixed biomes (noise terrain only).",
                    "Flat terrain only: Emerald enables village structures in compatible biomes; Glass removes structures and decoration; Water Bucket enables lava lake features.",
                    "Incompatible offerings are rejected before creation.",
                    "Slots 7 and 8 optionally add two more biome offerings from the biome list. Noise terrain uses a checkerboard of the selected biomes; flat terrain requires a single biome."
            )),
            new Page("Realm Addresses", "Reopen any realm", List.of(
                    "Use a Realm Gateway circle. Put the address paper in the north slot, then a diamond and amethyst shard clockwise.",
                    "Cast Warp Target to open a visible 3x3 starfield portal in the center. Walk or jump onto the surface. The address is reusable; retrieve it when the gateway closes.",
                    "A regular gateway with an Eye of Ender instead of an address returns from a created realm to the Overworld."
            )),
            new Page("Sustained Ritual Portals", "Travel together", List.of(
                    "Aim Warp Target at the ritual center to open a glowing gateway instead of teleporting immediately.",
                    "The portal costs 1 MP per second after activation. Lead villagers, animals and other players onto the visible portal surface first.",
                    "The caster enters last; their successful crossing closes the gateway. Running out of mana also closes it.",
                    "Each opening consumes one ritual use, not one use per traveler. Warp Self still provides immediate personal travel."
            )),
            new Page("Ritual Commands", "Operator testing", List.of(
                    "`/give @s ourmagic:runic_chalk 1`",
                    "`/ourmagic spellwand transmute@block`",
                    "`/ourmagic spellwand summon_undead@point`",
                    "`/ourmagic spellwand summon_beast@point`",
                    "`/ourmagic spellwand summon_guardian@point`",
                    "`/ourmagic spellwand warp@self`",
                    "`/ourmagic spellwand warp@target`",
                    "`/ourmagic spellwand realm_creation@target`",
                    "! Ritual activation is an experimental feature; verify before using valuable materials."
            ))
        )),
        new Chapter("Magic Energy", "Power network", List.of(
            new Page("Overview", "Typed energy", List.of(
                    "Magic Energy (ME) comes in seven types: Arcane, Dark, Fire, Water, Earth, Life and Storm.",
                    "Accumulator crystals harvest energy from nearby blocks, store it and push it to receivers.",
                    "Batteries and Relays store and forward energy. Quarries, Ward Stones and the Magic Flow Converter consume it.",
                    "Link everything with the Magic Linker."
            )),
            new Page("Accumulators", "Harvesting energy", List.of(
                    "Seven accumulator blocks: Arcane, Dark, Fire, Water, Earth, Life and Storm.",
                    "Each cycle (once per second) it scans blocks within 3 blocks and collects up to 250 energy of its own type.",
                    "Capacity is 20,000. It pushes up to 120 per tick to adjacent receivers and linked targets, split among them.",
                    "An accumulator has up to 8 links total, each within 32 blocks."
            )),
            new Page("Arcane & Dark Sources", "Blocks that feed them", List.of(
                    "# Arcane",
                    "Amethyst Block / Budding Amethyst 18. Crying Obsidian / Enchanting Table 14. Bookshelf 5. Lapis Block 4.",
                    "# Dark",
                    "Sculk, Catalyst, Shrieker 16. Soul Sand, Soul Soil, Wither Rose 10. Obsidian / Crying Obsidian 5. Total darkness 1.",
                    "# Fire",
                    "Lava 16. Fire, Soul Fire, Magma Block 10. Campfires, Furnaces, Blast Furnaces 5."
            )),
            new Page("Other Sources", "More energy blocks", List.of(
                    "# Water",
                    "Water 10. Ice, Packed Ice, Blue Ice 8. Kelp, Seagrass, Sea Lantern 5.",
                    "# Earth",
                    "Iron / Copper / Gold / Diamond Ore 12. Deepslate, Deepslate Bricks, Tuff 5. Stone, Cobblestone, Granite, Diorite, Andesite 3.",
                    "# Life",
                    "Moss, Flowering Azalea, Spore Blossom 8. Wheat, Carrots, Potatoes, Beetroots 6. Grass, Farmland, Leaves 4.",
                    "# Storm",
                    "Lightning Rod 18. Copper Blocks 6. Redstone Block, Target 5."
            )),
            new Page("Magic Battery", "Bulk storage", List.of(
                    "Batteries that touch merge into one multiblock (up to 64 blocks).",
                    "Each block adds 500,000 capacity per energy type. All seven types are stored.",
                    "A battery pushes up to 240 per type per tick to its links (8 links, 32 blocks).",
                    "Batteries can also receive from accumulators and relays."
            )),
            new Page("Magic Relay", "Routing", List.of(
                    "A relay stores 100,000 per type and pushes up to 480 per type per tick.",
                    "It can link to 16 targets within 32 blocks, so it is a good junction between accumulators and consumers."
            )),
            new Page("Magic Linker", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "magic_linker"),
            new Page("Magic Linker", "Connecting machines", List.of(
                    "Click a source (accumulator, battery, relay or converter) to select it.",
                    "Click a receiver to toggle a link. Click it again to remove the link.",
                    "Sneak + click clears the selected source.",
                    "Sprint + click on an accumulator cycles its mode: Output, Input, Input/Output, Disabled.",
                    "While held, a HUD shows storage, output, mode and link counts for what you look at.",
                    "Links work only within the same dimension and 32 blocks."
            )),
            new Page("Magic Flow Converter", "Power from RF", List.of(
                    "The converter turns Forge Energy (RF) into Arcane ward mana at 4 RF per 1 mana, up to 2000 RF per tick. Typed Magic Energy keeps its own element when routed through the converter.",
                    "It also converts Arcane ME 1 to 1.",
                    "Link the converter to up to 8 Ward Stones within 32 blocks with the Magic Linker.",
                    "The Creative RF Generator provides unlimited RF for testing."
            )),
            new Page("Seeing the Flow", "Mana sight", List.of(
                    "Transfer particles show energy moving between machines. They are visible to operators, creative players and spectators.",
                    "Particle thickness grows with the amount transferred.",
                    "Camouflage hides selected machines from viewers outside the ward."
            ))
        )),
        new Chapter("Ward Core", "Permanent wards", List.of(
            new Page("Crafting a Ward Crafter", "Shaped crafting recipe", List.of(
                    "Use a crafting table. Arrange the ingredients exactly as shown.",
                    "Hover any ingredient or the result to see its item name."
            ), Visual.WARD_CRAFTER_RECIPE),
            new Page("Ward Stone", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "ward_stone"),
            new Page("Ward Stones", "The Ward Core", List.of(
                    "A Ward Stone is the Ward Core of the stones touching it. Up to 128 touching stones form one multiblock.",
                    "Craft with Amethyst Shards, Pulse Talismans and Crying Obsidian.",
                    "# One stone gives",
                    "4 module slots, radius 8, and 100,000 Magic Flow capacity per type.",
                    "# Each extra touching stone adds",
                    "+1 module slot, +2 maximum radius (cap 15) and +100,000 capacity per type."
            )),
            new Page("Ward Core Screen", "Managing a ward", List.of(
                    "Right-click the core with an empty hand. Hover each control in this illustration to learn its purpose."
            ), Visual.WARD_CORE_UI),
            new Page("Territory Shapes", "Where a ward works", List.of(
                    "Sphere: radius around the core.",
                    "Cube: cubic radius around the core.",
                    "Custom: an X/Z polygon from linked Ward Perimeter Stones. Radius sets the vertical reach.",
                    "Sphere and Cube need no perimeter stones.",
                    "Biome-changing modules obey the true shape, not its bounding box."
            )),
            new Page("Ward Tuner", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "ward_tuner"),
            new Page("Ward Perimeter Stone", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "ward_perimeter_stone"),
            new Page("Perimeter & Tuner", "Custom territories", List.of(
                    "Craft a Ward Tuner and Ward Perimeter Stones (one craft makes 16).",
                    "Right-click a Ward Core with the tuner to bind it. Then click Ward Perimeter Stones to link them into the polygon.",
                    "Click a linked stone again to unlink it.",
                    "Right-click air with the tuner to switch between PERIMETER and CAMOUFLAGE SELECT modes."
            )),
            new Page("Ward Crafter", "Making Diagrams", List.of(
                    "Craft the Ward Crafter using the recipe at the beginning of this chapter, place it, and open it.",
                    "Pick one or more effects. Trigger effects also ask for a target filter value such as a player or mob.",
                    "Press Make Ward Diagram. The reagents are taken from your inventory when it succeeds, like Spellcraft.",
                    "Environmental effects need no target."
            )),
            new Page("Installing Modules", "Using Diagrams", List.of(
                    "Hold the Diagram and right-click the Ward Core.",
                    "The Diagram is used up. Reinstalling the same module keeps its level.",
                    "A core can hold as many modules as it has slots.",
                    "Modules can be disabled, re-enabled or removed from the Ward Core screen."
            )),
            new Page("Ward Mana", "Powering a ward", List.of(
                    "Wards draw directly from elemental mana stored in the Ward Core: Arcane, Dark, Fire, Water, Earth, Life and Storm. There is no universal MF tax.",
                    "Each module has a mana recipe based on what it does. Simple wards may use one type; complex wards can require two or three types at once.",
                    "RF through a Magic Flow Converter becomes Arcane ward mana. Typed Magic Energy delivered through the network keeps its original element.",
                    "If required mana runs out, that module stops working. The Ward Book lists each module's exact passive and activation recipe."
            )),
            new Page("Module Levels", "Scaling", List.of(
                    "Scalable modules start at Lv.1 and have no gameplay cap. The + button works while the core has enough capacity for the increased elemental mana requirement.",
                    "Mana cost per level: x(1 + 0.30 per level above 1), applied to each required mana type.",
                    "Spell power: x(1 + 0.12 x square root of (level - 1)), so returns diminish gently.",
                    "Many effects scale a specific property: drain, weakening strength, healing, growth speed or alarm response.",
                    "Binary protections stay at Lv.1 because they have nothing to strengthen."
            )),
            new Page("Offline Owners", "Persistence", List.of(
                    "Permanent wards keep working while their owner is offline.",
                    "Ally and owner decisions use the owner saved in the ward.",
                    "Breaking a Ward Stone removes its territory and perimeter data.",
                    "Old saves migrate automatically. Ward data is stored once per core and cached, not recalculated every tick."
            ))
        )),
        new Chapter("Ward Modules", "Special wards", List.of(
            new Page("Environment vs Trigger", "Two categories", List.of(
                    "Environmental modules work on the whole territory with no target: growth, light, water control, camouflage and so on.",
                    "Trigger modules react to creatures: hostile, players, animals, a named player or an entity type.",
                    "The Ward Book catalog lists every valid module, its category, recommended targeting, required mana types, costs and scaling.",
                    "The catalog is generated from the live spell registry, so stale combos never appear."
            )),
            new Page("Ward Book", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "ward_book"),
            new Page("Ward Book", "Detailed handbook", List.of(
                    "Craft it shapeless from a Book, Paper, Amethyst Shard and Obsidian.",
                    "It has Basics, Targeting and Leveling pages and a searchable catalog of every ward module.",
                    "Use it whenever you plan a new ward."
            )),
            new Page("Camouflage", "Hiding a base", List.of(
                    "Camouflage hides everything inside an active, powered territory from viewers outside.",
                    "Creatures inside are automatically hidden, including their shadows and particles. Outside mobs cannot target them.",
                    "Blocks are hidden only when you choose them: bind a Ward Tuner, right-click air to enter CAMOUFLAGE SELECT, then click blocks inside the territory to toggle them.",
                    "Connected Ward Stone and Battery multiblocks hide or reveal as one machine. All members must be inside the territory."
            )),
            new Page("Camouflage Details", "What to expect", List.of(
                    "The server world is never changed. Hiding is a client-side view.",
                    "Hidden blocks cannot be broken or used by outsiders through the cloak.",
                    "Light, shadows and particles from hidden blocks are suppressed for outside viewers.",
                    "Viewers inside the territory see everything normally.",
                    "Selections outside a resized territory are removed automatically."
            )),
            new Page("Light & Air Bubble", "Environment modules", List.of(
                    "Light ward: players inside the territory get a client-only torch-strength light that follows them. No light is placed on the server, so nothing glows outside the ward. Monster-spawn suppression still applies inside.",
                    "Air Bubble: builds an invisible sealed shell once along the territory surface, then removes interior water once. Your solid blocks are never excavated.",
                    "If the module is removed, power fails or the territory changes, the shell is removed and water may refill."
            )),
            new Page("Temporary Wards", "Wand wards", List.of(
                    "Wards cast from a wand are temporary fields or traps. They are separate from permanent Ward Core modules.",
                    "Anti-Magic wards suppress casting inside. Use them carefully near your own base."
            ))
        )),
        new Chapter("Machines", "Quarry, storage, portals", List.of(
            new Page("Arcane Quarry", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "arcane_quarry"),
            new Page("Quarry Marker", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "quarry_marker"),
            new Page("Arcane Quarry", "Automatic mining", List.of(
                    "The quarry mines a box you mark and sends the drops to adjacent inventories.",
                    "One craft makes 2 Quarry Markers. Place both to mark opposite corners of the box, then place the quarry within 64 blocks of both.",
                    "Sneak + right-click the quarry to bind the box between the markers. Use the screen to Pause, Bind or Reset.",
                    "It mines a block every 12 ticks and spends 80 Magic Flow per block. Capacity is 100,000.",
                    "It takes energy from linked sources (up to 8 links)."
            )),
            new Page("Quarry Upgrades", "Seven upgrade slots", List.of(
                    "Place items in the upgrade slots:",
                    "Redstone: lowers cost by 8 per item (never below 10 per block).",
                    "Sugar: speeds mining by 2 ticks per item (never faster than every 2 ticks).",
                    "Bedrock and unbreakable blocks are skipped. Items that do not fit are dropped above the quarry."
            )),
            new Page("Quantum Storage Core", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "quantum_storage_core"),
            new Page("Crystal Drive Bay", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "crystal_drive_bay"),
            new Page("Quantum Storage", "Networked storage", List.of(
                    "Quantum Storage Core: a terminal for every Crystal Drive Bay within 8 blocks.",
                    "Crystal Drive Bay: holds Crystal Drives. Right-click to insert or remove drives. Breaking a bay returns its drives.",
                    "Insert, extract and search items from the core screen."
            )),
            new Page("Cracked Crystal Drive", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "cracked_crystal_drive"),
            new Page("Clear Crystal Drive", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "clear_crystal_drive"),
            new Page("Resonant Crystal Drive", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "resonant_crystal_drive"),
            new Page("Crystal Drives", "Capacity tiers", List.of(
                    "Cracked Crystal Drive: 4,096 items.",
                    "Clear Crystal Drive: 16,384 items (upgrade a Cracked drive).",
                    "Resonant Crystal Drive: 65,536 items (upgrade a Clear drive).",
                    "A drive can hold many item types up to its total capacity."
            )),
            new Page("Linking Terminals", "Remote access", List.of(
                    "Hold a Magic Linker and click one Quantum Storage Core, then another core in the same dimension.",
                    "All linked cores become terminals into the combined drive inventory around every member core.",
                    "Click a member of the selected network to unlink it. Sneak-click clears the selected source.",
                    "Up to 32 cores per network. The creator or an operator manages the network."
            )),
            new Page("Teleport Portal", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "teleport_portal"),
            new Page("Teleportation Portal", "Linked travel", List.of(
                    "Place two portals and link them: either with the Magic Linker (source portal, then target portal), or through the portal's management screen (right-click it).",
                    "Links are two-way and work within the same dimension. You can name portals in the screen.",
                    "Step onto a portal (within about 2 blocks) to teleport. There is a 3 second cooldown per creature.",
                    "Portals teleport mobs and items as well as players."
            ))
        )),
        new Chapter("World", "Creatures and events", List.of(
            new Page("Warlocks", "Hostile mages", List.of(
                    "Warlocks are hostile spellcasters with 32 health. They spawn naturally in the Overworld and attack players.",
                    "They cast real OurMagic spells: Missile, Arrow, Fireball, Blind, Bind, Hex and Stun at targets, plus Heal, Regenerate and Shield.",
                    "They dodge when threatened and shield themselves when badly hurt. Warlocks can heal wounded allies.",
                    "Warlock spawn eggs are in the creative tab."
            ), Visual.WARLOCK_VIEW),
            new Page("Warlock Hunts", "Hourly pressure", List.of(
                    "Overworld players on Easy, Normal or Hard can be hunted by warlocks.",
                    "Roughly every 10 minutes the game checks, and each check has a 35 percent chance, but a player is hunted at most about once per hour.",
                    "Hunts spawn warlocks 28-48 blocks away that immediately target you: 1 on Easy, 2 on Normal, 3 on Hard.",
                    "Creative and spectator players, sleepers and Peaceful difficulty are exempt."
            ), Visual.WARLOCK_HUNT),
            new Page("Scrying", "Distant sight", List.of(
                    "Scry spells can mark places or players and later look at them from afar.",
                    "You can keep up to 12 scry marks. A vision lasts about 12 seconds.",
                    "Cast Scry Target at a location or player to save a mark. Cast Scry Self to open the selection screen.",
                    "During a vision, 1 selects the previous mark, 2 the next, 3 renews and 4 exits.",
                    "Your body remains vulnerable. Disturbance or damage can end the vision."
            ), Visual.SCRY_VIEW),
            new Page("Allies", "Friend lists", List.of(
                    "Use `/ourmagic ally add <player>` to mark a player as your ally. This works for everyone.",
                    "Allies are protected from your hostile spells and your summons."
            ))
        )),
        new Chapter("Recipes", "Crafting reference", List.of(
            new Page("Wand", "Special recipe", List.of(
                    "Shapeless. The crafted wand rolls random spells and power."
            ), Visual.WAND_GRID),
            new Page("Wand Modifiers", "Special recipe", List.of("Combine a wand and a modifier item in a crafting grid."), Visual.WAND_MODIFIER),
            new Page("Anchor Talisman", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "anchor_talisman"),
            new Page("Arcane Accumulator", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "arcane_accumulator"),
            new Page("Arcane Quarry", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "arcane_quarry"),
            new Page("Beacon Talisman", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "beacon_talisman"),
            new Page("Clear Crystal Drive", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "clear_crystal_drive"),
            new Page("Conflux Talisman", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "conflux_talisman"),
            new Page("Cracked Crystal Drive", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "cracked_crystal_drive"),
            new Page("Crystal Drive Bay", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "crystal_drive_bay"),
            new Page("Dark Accumulator", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "dark_accumulator"),
            new Page("Earth Accumulator", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "earth_accumulator"),
            new Page("Fire Accumulator", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "fire_accumulator"),
            new Page("Grimoire", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "grimoire"),
            new Page("Guide Book", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "guide_book"),
            new Page("Life Accumulator", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "life_accumulator"),
            new Page("Lightning Talisman", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "lightning_talisman"),
            new Page("Magic Battery", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "magic_battery"),
            new Page("Magic Flow Converter", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "magic_flow_converter"),
            new Page("Magic Linker", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "magic_linker"),
            new Page("Magic Relay", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "magic_relay"),
            new Page("Magical Chest", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "magical_chest"),
            new Page("Magnet Talisman", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "magnet_talisman"),
            new Page("Mason Talisman", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "mason_talisman"),
            new Page("Pulse Talisman", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "pulse_talisman"),
            new Page("Quantum Storage Core", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "quantum_storage_core"),
            new Page("Quarry Marker", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "quarry_marker"),
            new Page("Resonant Crystal Drive", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "resonant_crystal_drive"),
            new Page("Runic Chalk", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "runic_chalk"),
            new Page("Sanctuary Talisman", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "sanctuary_talisman"),
            new Page("Seeker Talisman", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "seeker_talisman"),
            new Page("Spell Focus", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "spell_focus"),
            new Page("Storm Accumulator", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "storm_accumulator"),
            new Page("Stormcall Talisman", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "stormcall_talisman"),
            new Page("Teleport Portal", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "teleport_portal"),
            new Page("Temporary Shield", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "temporary_shield"),
            new Page("Tide Talisman", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "tide_talisman"),
            new Page("Ward Book", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "ward_book"),
            new Page("Ward Crafter", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "ward_crafter"),
            new Page("Ward Perimeter Stone", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "ward_perimeter_stone"),
            new Page("Ward Stone", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "ward_stone"),
            new Page("Ward Tuner", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "ward_tuner"),
            new Page("Water Accumulator", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "water_accumulator"),
            new Page("Waypoint Talisman", "Crafting recipe", List.of("Hover ingredients and output for details."), Visual.RECIPE, "waypoint_talisman"),
            new Page("Not Craftable", "Creative only", List.of(
                    "Ward Diagram: made at the Ward Crafter.",
                    "Admin Wand, Creative RF Generator and Warlock Spawn Egg: creative tab or commands only.",
                    "Spell Paper: made in Spellcraft, or by extracting a wand spell onto blank Paper.",
                    "Arcane Knowledge: monster drops and Wizard villager trades."
            ))
        )),
        new Chapter("Reagents", "Effect ingredients", List.of(
            new Page("Reading Reagents", "How costs work", List.of(
                    "These are the base reagents for each effect. Combined spells add their effects' reagents together.",
                    "A shape also needs its talisman (see Spellcraft).",
                    "The Spellcraft screen always shows the exact current list with green/red counts."
            )),
            new Page("Reagents A-A", "Per effect", List.of(
                    "Agility: 1 Swiftness Potion, 1 Rabbit Foot, 2 Feather.",
                    "Air: 3 Glass Bottle, 2 Feather.",
                    "Air Bubble: 2 Sponge, 4 Glass, 2 Prismarine Crystals.",
                    "Alarm: 1 Note Block, 2 Redstone.",
                    "Anchor: 2 Chain, 1 Lodestone.",
                    "Anti Decay: 2 Moss Block, 4 Bone Meal.",
                    "Anti Explosion: 2 Obsidian, 2 Gunpowder, 1 Amethyst Shard.",
                    "Anti Fire: 1 Fire Resistance Potion, 1 Blue Ice.",
                    "Anti Grief: 1 Reinforced Deepslate, 2 Chain."
            )),
            new Page("Reagents A-B", "Per effect", List.of(
                    "Anti Magic: 1 Echo Shard, 2 Amethyst Shard, 1 Crying Obsidian.",
                    "Anti Projectile: 1 Shield, 4 Arrow.",
                    "Anti Summon: 1 Soul Lantern, 4 Bone.",
                    "Anti Teleport: 2 Ender Pearl, 2 Chain.",
                    "Anti Water: 1 Sponge, 2 Prismarine Crystals.",
                    "Arrow: 3 Arrow, 1 Feather.",
                    "Bind: 1 Lead, 1 Ender Pearl, 1 Amethyst Shard.",
                    "Blast: 1 Fire Charge, 2 Gunpowder.",
                    "Blastguard: 2 Obsidian, 1 Shield, 2 Gunpowder."
            )),
            new Page("Reagents B-D", "Per effect", List.of(
                    "Blind: 1 Ink Sac, 1 Fermented Spider Eye.",
                    "Blink: 1 Ender Pearl, 2 Amethyst Shard.",
                    "Bubble: 2 Prismarine Crystals, 1 Water Potion.",
                    "Camouflage: 2 Moss Block, 2 Gray Dye, 2 Glass.",
                    "Charm: 2 Poppy, 1 Honey Bottle.",
                    "Cleanse: 1 Milk Bucket, 1 Honey Bottle.",
                    "Conjure: 1 Soul Lantern, 2 Amethyst Shard.",
                    "Curse: 1 Fermented Spider Eye, 1 Wither Rose.",
                    "Dark: 2 Black Dye, 1 Sculk."
            )),
            new Page("Reagents D-F", "Per effect", List.of(
                    "Disarm: 1 Tripwire Hook, 4 Iron Nugget.",
                    "Dispel: 1 Echo Shard, 1 Milk Bucket.",
                    "Echo: 1 Echo Shard, 1 Amethyst Shard.",
                    "Entry Filter: 1 Iron Door, 1 Ender Pearl.",
                    "Explode: 1 Tnt, 2 Gunpowder.",
                    "Fallguard: 4 Feather, 1 Phantom Membrane, 1 Slime Ball.",
                    "Fertility: 8 Bone Meal, 1 Moss Block.",
                    "Fire: 1 Blaze Powder, 1 Fire Charge.",
                    "Fire Place: 1 Flint, 1 Coal."
            )),
            new Page("Reagents F-H", "Per effect", List.of(
                    "Fireball: 1 Blaze Powder, 1 Fire Charge.",
                    "Fireguard: 1 Fire Resistance Potion, 1 Magma Cream.",
                    "Fortify: 1 Shield, 2 Iron Ingot, 1 Amethyst Shard.",
                    "Freeze: 2 Packed Ice, 4 Snowball.",
                    "Frost: 4 Snowball, 1 Packed Ice.",
                    "Gather: 1 Hopper, 2 Redstone.",
                    "Gravity: 1 Ender Pearl, 1 Lodestone.",
                    "Grow: 12 Bone Meal, 1 Golden Carrot.",
                    "Heal: 1 Healing Potion, 1 Glistering Melon Slice."
            )),
            new Page("Reagents H-L", "Per effect", List.of(
                    "Hex: 1 Spider Eye, 1 Glow Ink Sac.",
                    "Illusion: 2 Glass, 1 Phantom Membrane.",
                    "Item Guard: 1 Hopper, 1 Chest.",
                    "Levitate: 2 Feather, 1 Phantom Membrane.",
                    "Life Ward: 1 Totem Of Undying, 1 Ghast Tear, 1 Golden Apple.",
                    "Lifedrain: 1 Ghast Tear, 1 Fermented Spider Eye.",
                    "Light: 4 Glowstone Dust, 8 Torch.",
                    "Lightning: 1 Lightning Talisman.",
                    "Lockdown: 4 Iron Bars, 1 Ender Pearl, 2 Chain."
            )),
            new Page("Reagents M-R", "Per effect", List.of(
                    "Mana Drain: 2 Soul Sand, 2 Amethyst Shard.",
                    "Mana Shield: 1 Shield, 4 Lapis Lazuli, 2 Amethyst Shard.",
                    "Manaburn: 1 Soul Sand, 1 Blaze Powder.",
                    "Missile: 1 Amethyst Shard, 1 Gunpowder.",
                    "Nullify: 1 Milk Bucket, 1 Echo Shard, 1 Amethyst Shard.",
                    "Overload: 1 Redstone Block, 2 Glowstone Dust.",
                    "Phase: 2 Phantom Membrane, 1 Ender Pearl.",
                    "Push: 1 Piston, 1 Slime Ball.",
                    "Recall: 1 Lodestone, 2 Ender Pearl, 1 Echo Shard."
            )),
            new Page("Reagents R-S", "Per effect", List.of(
                    "Reflect: 4 Glass Pane, 1 Amethyst Shard.",
                    "Reflect Projectile: 1 Shield, 4 Glass Pane, 1 Amethyst Shard.",
                    "Regenerate: 1 Regeneration Potion, 1 Golden Apple.",
                    "Reveal: 1 Glow Ink Sac, 1 Spyglass.",
                    "Rune: 1 Chiseled Stone Bricks, 2 Redstone, 1 Amethyst Shard.",
                    "Sanctuary: 1 Totem Of Undying, 1 Golden Apple.",
                    "Scry: 1 Spyglass, 1 Glow Ink Sac.",
                    "Shield: 1 Temporary Shield, 1 Amethyst Shard.",
                    "Silence: 1 Sculk Sensor, 1 Ink Sac."
            )),
            new Page("Reagents S-S", "Per effect", List.of(
                    "Stasis: 2 Packed Ice, 1 Clock.",
                    "Storage Lock: 1 Chest, 2 Iron Ingot.",
                    "Stun: 1 Phantom Membrane, 1 Fermented Spider Eye, 1 Amethyst Shard.",
                    "Summon: 3 Amethyst Shard, 1 Soul Sand.",
                    "Summon Arcane: 2 Blaze Powder, 2 Redstone, 2 Amethyst Shard.",
                    "Summon Beast: 2 Bone, 2 Leather, 2 Sweet Berries.",
                    "Summon Guardian: 1 Iron Block, 2 Snow Block, 2 Amethyst Shard.",
                    "Summon Random: 3 Amethyst Shard, 1 Soul Sand.",
                    "Summon Swarm: 2 Spider Eye, 1 Gunpowder, 1 Amethyst Shard."
            )),
            new Page("Reagents S-W", "Per effect", List.of(
                    "Summon Undead: 4 Bone, 2 Rotten Flesh, 1 Soul Sand.",
                    "Temporal: 1 Clock, 1 Echo Shard.",
                    "Thaw: 1 Magma Block, 4 Torch.",
                    "Transmute: 2 Copper Ingot, 1 Moss Block.",
                    "Ward: 2 Amethyst Shard, 1 Shield.",
                    "Warp: 2 Ender Pearl, 1 Echo Shard, 2 Amethyst Shard.",
                    "Weakening: 1 Fermented Spider Eye, 2 Bone.",
                    "Weather: 1 Lightning Rod, 4 Glass."
            ))
        )),
        new Chapter("Commands & Help", "Admin and FAQ", List.of(
            new Page("Player Commands", "Everyone", List.of(
                    "`/ourmagic ally list | add <player> | remove <player> | clear` (also mark / unmark).",
                    "Most other commands need operator permission (level 2)."
            )),
            new Page("Admin Commands", "Operators", List.of(
                    "`/ourmagic wand [player]` and `/ourmagic give wand [player]`: give a random wand.",
                    "`/ourmagic adminwand`, `/ourmagic spellwand <spell>`, `/ourmagic arcane_book [strong]`.",
                    "`/ourmagic ward stone | converter | rf_generator | tuner | perimeter <count> | paper <spell> | diagram <spell>`.",
                    "`/ourmagic ward apply | clear | info | outline | biome | charge | link | unlink | count <pos ...>`."
            )),
            new Page("Troubleshooting", "Common questions", List.of(
                    "# A spell will not cast",
                    "Check mana, cooldown, silence, and whether an Anti-Magic ward covers you.",
                    "# Spellcraft button is grey",
                    "Hover the red reagent icons. Shapes also need talismans.",
                    "# My ward does nothing",
                    "Check Magic Flow, that the module is enabled, and that your target is inside the territory.",
                    "# Where are my machines' drops?",
                    "Machines drop themselves when mined. Drive Bays return drives."
            )),
            new Page("Tips", "Good habits", List.of(
                    "Link accumulators to a Battery, then the Battery to consumers.",
                    "Keep a spare wand for spell extraction experiments.",
                    "Back up the world before updating a server that uses wards.",
                    "Use the same OurMagic version on the server and every client."
            ))
        ))
    );

    private GuideBookContent() {
    }
}
