# Phase VI — Culinary immersion
Target: Forge 1.20.1 / Java 17, Cooking branch. This is a player-led expansion; no new Chef AI tasks or mandatory magic.
## VI-A: workstation visuals
* Existing pot broth, bubbling, steam and skillet sizzling remain. Grain mill, mortar, mixing bowl and crock now sync and render their actual ingredients/output; ingredients orbit in active mill/mortar/mixer batches. The crock stays still.
* With a wooden spoon, right-click an oven or smokehouse to open/close the inspection door. The reserved input or finished item appears inside. The door does not change fuel consumption or pause baking.
* Verify inventory visuals refresh after insertion, completion, cancellation, chunk reload and for a second client. Smokehouse closed models remain vanilla smoker models.
## VI-B/C: kitchen furnishing and presentation
Craft new knife/spice racks, utensil holder, hanging pans, flour sack, ingredient barrel, oak/spruce kitchen counters, kitchen basin and feast platter (recipes under phase_vi). Storage follows pantry interactions: right-click to add one, sneak-right-click to add a stack; empty hand withdraws. Racks have four slots; cabinets twelve. A basin accepts water from a filled bucket and returns an empty bucket (one tank); an empty bucket retrieves water; breaking a filled basin loses the stored water.
The original serving platter retains one slot. Feast platter supports four separately tagged individual foods. Food may be removed with empty hand. Place a whole roast or feast loaf alone on a feast platter and use the kitchen knife once to carve it into four portions. A filled platter needs no extra bowls: soups are already individually served into vanilla bowls at the pot. The four carved servings retain source NBT, including quality and chef credit. Knife damage occurs only for a successful carve. Removing or breaking returns only the actual contents.
## VI-D: timing
The legacy skillet remains usable without optional interactions. During its 160 heated ticks, use a wooden spoon to flip once in ticks 56–104 inclusive and butter to baste once in ticks 32–128 inclusive. One butter is consumed for a valid baste; it offsets a mistimed flip or boosts a neutral result. Bonuses cap at one quality tier. Master and Grandmaster cooks ignore the optional mistiming penalty. Existing experimental stew timing, soul campfire heat, manual stirring and pot serving remain.
Dough proofing takes 600 loaded ticks in the crock; use a mixing bowl for other dough preparations. Marinade and tenderizing remain Phase V processing paths. This iteration does not implement individually adjustable oven temperatures, a kneading minigame, or a separate slow-cook timer.
## VI-E: recipes
Recipe journal uses existing registry-based recipe catalog paths. Prepare pancake batter (flour/egg/sugar) and omelet mix (egg/aged cheese/butter) in mixing bowl, then fry. Marinated beef can be fried into butter-basted steak; use optional butter during frying for technique. Bake sourdough from proofed dough, croissant from laminated dough, spiced roll from spiced dough (ground spice stands in for cinnamon), fruit tart and cheese bread; roast whole chicken and bake feast dough into feast loaf. Other recipes include buttered toast, breakfast skillet, fruit porridge, glazed pork, stuffed chicken, herb-crusted fish, ribs, apple juice, lemonade, tea, hot chocolate and moonspice infusion. Some cooked meat dishes are assembled from already cooked ingredients at the mixer. All drinks use vanilla bowls as containers; pot drinks take an empty bowl on serving, juice/lemonade consume a bowl in their mixing recipes. Moonspice infusion uses existing magical cooldown and mana cap.
## VI-F: mastery
An Expert or better in the exact recipe receives signature attribution on Excellent/Masterwork output. Chef UUID, name (when online) and recipe ID are stored on the resulting item; the tooltip displays the name or UUID. Check across death, reload, trading, platter carving and distinct recipes. This adds attribution and mistake tolerance, not custom player-authored dish names or recipe-specific advancements.
## VI-G: magic
Craft upgrades with amethyst plus existing station and craft Culinary Focus. Right-click runic stove or enchanted oven with focus: 8 mana buys 400 heat ticks; no mana if stored heat is above cap minus 400. Ordinary fuel still works. Self-stirring pot automatically stirs a valid heated experimental batch once for 4 mana when its original cook is online within eight blocks; if they cannot pay, manual stirring works. Arcane mixing bowl advances a new batch halfway for 4 mana when the cook is online and within eight blocks; all ordinary processing still works. Froststone pantry and everwarm platter preserve food/meal metadata using the existing storage behavior: there is no food decay or simulated temperature to modify. No additional magic level gate.
## Local verification
Run on full checkout with JDK 17:
```sh
python3 scripts/validate_cooking.py
python3 scripts/validate_phase_v.py
python3 scripts/validate_phase_vi.py
mkdir -p build/phase-vi-test
javac --release 17 -d build/phase-vi-test src/main/java/com/ourmagic/cooking/CookingTechnique.java scripts/PhaseVITechniqueTest.java
java -cp build/phase-vi-test PhaseVITechniqueTest
./gradlew build --no-daemon
```
The offline checks validate resource wiring and timing boundaries, not Minecraft behavior. In-game acceptance:
1. Fresh survival world: craft each new item; check creative tabs, textures, placement, shapes, and recipes. Inspect oven facing directions, opening/closing, lit/unlit, and food renderer. Test processor progress and reload.
2. Insert different-quality items in racks/platter. Full inventory must drop only real outputs. Break and reload all storage. Carve a whole roast twice: second attempt cannot produce extra servings; remove all four portions, confirm metadata and durability. Fill/drain basin, reload and test full/empty interactions.
3. Skillet: compare untouched, correctly flipped, early and late flip, basting and repeated input. Pause via removing heat, reload halfway, ensure no duplicate butter charge or mastery. Test all old cooking/experiment flows.
4. Make each new dish, confirm edible hunger bars, bowl return for drinks, no free bowl from breaking cookware. Test separate recipe mastery and signature attribution before/after expert threshold.
5. With two clients, test insufficient mana and full fuel, magic cooldown, offline/too-distant original cook and fallback to normal operations. Confirm vanilla fuel and existing Chef stations behave as before.
6. Run a dedicated server and client to detect classloading/rendering issues; inspect logs for missing models/recipes. Compile/package and gameplay acceptance are required before release.
## Remaining art and design polish
Current artwork is original palette-grid food sprites and vanilla-material model geometry. The processor renderer animates ingredients rather than a separately animated crank, mortar pestle or stirring arm. Oven doors use two block-model states, not a continuous hinge animation. Racks use standard pantry storage; wall attachment, more wood variants, multi-stack serving with loose bowls, pie/cheese carving, custom signature names, ingredient efficiency and additional heat-control systems need further iteration. 
