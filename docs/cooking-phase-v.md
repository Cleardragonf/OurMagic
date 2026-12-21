# Phase V — Advanced Culinary Arts

Source implementation for Forge 1.20.1 / Java 17, on the Cooking branch. This is a player-focused expansion; it does not add new Chef AI tasks. Initial models and item sprites are intentionally simple; detailed animation and art polish belong to a later phase.

## V-A/B — Workstations and processing

Craft the grain mill, mortar and pestle, mixing bowl, aging crock and wooden spoon. Place a station on a surface. Right-click with each ingredient (one unit per slot, up to three slots). Empty hand starts a matching batch. Empty hand during processing displays progress; empty hand after completion collects each result or returned container. Sneak + empty hand before starting removes raw input. Breaking returns raw ingredients before completion, or finished items/containers afterward. Time advances while the station's chunk is loaded. Recipes are datapack JSON under `data/ourmagic/recipes/processing`; bounds are 1–3 ingredients and 1–72000 ticks.
- Wheat -> flour (2); three pumpkin seeds -> vegetable oil.
- Mortar grinds one dried ginger, chili or rosemary into ground spice, or tenderizes beef.
- Mixing bowl: milk bucket -> two butter (bucket returned); milk and lemon -> two fresh curds; tomato, salt and oil -> sauce; cooked chicken, onion and salt -> stock base; tenderized beef, oil and spice -> marinated beef.
- Two flour + butter -> bread dough at the preparation counter; traditional wheat dough remains available.

## V-C — Experimental cooking

Click an empty ordinary cooking pot with a wooden spoon to toggle experimental mode. This does not replace legacy recipes. Insert three **different** compatible ingredients: one protein plus at least one vegetable, or at least two vegetables without protein; at most one base/seasoning. The item tags are extensible by datapacks. For example, beef + carrot + potato, or marinated beef + carrot + dried rosemary. A stove/campfire provides heat; soul campfire advances twice as quickly. Removing heat pauses progress. Stir once with the spoon between 40 and 239 heat units. Empty hand checks status. Serve one portion with a vanilla bowl at 240–339 heat units for the ideal window. Serving at 120–239 is undercooked; 340+ is burnt. Both are ruined quality. Early/late dishes are recorded as failures. Stirring influences the quality roll; rank still comes from the exact combination. Heated inputs cannot be removed/refunded; breaking a heated experimental pot discards the batch. Unheated invalid batches can be corrected. Bowl returned after eating. No automatic food decay.

## V-D — Culinary Journal

Use the existing Culinary Compendium. Preparation includes processing and preparation counter recipes. Meals includes baking and smoking. Journal includes edible completed processing/baking/smoking recipes; cycle the journal filter to Experiments for actual discovered and failed combinations, ingredient details, rank, success/failure counts and best quality. Recipe IDs are derived from sorted ingredient IDs; order does not affect mastery. The server ledger persists across death/reload and is queried when opening the compendium. The first person who inserts experimental ingredients owns the batch's mastery; shared kitchen access is otherwise unchanged.

## V-E — Magical cuisine

Grind amethyst and ground spice into moonspice; mix with sweet berries to infuse them. Use the ordinary pot:
- Arcane Broth: infused berries + stock base + dried mint, one portion, base 16 mana.
- Astral Stew: infused berries + stock base + glow berries, one portion, base 24 mana + short night vision.
Quality alters mana and duration, capped at 36 mana. Ruined meals do not grant magic. Both use the existing global magical-meal cooldown (at least 60 seconds), clamp mana to max, and sync mana server-side. Ordinary meals remain useful and do not require magical ingredients.

## V-F — Preservation

Age curds + salt in crock (3600 ticks); pickle cucumber + salt + water bucket (1200 ticks and return bucket); ferment cabbage + salt (2400 ticks). Mix berries and sugar into preserve base, then bake with fuel into berry jam. Dry apple slices and sweet berries on existing herb rack for 600 ticks; herbs and smokehouse recipes still work. No passive spoilage; preservation is an optional recipe chain.

## Validation
Run locally:
```bash
python3 scripts/validate_cooking.py
python3 scripts/validate_phase_v.py
mkdir -p build/phase-v-test
javac --release 17 -d build/phase-v-test src/main/java/com/ourmagic/cooking/ExperimentalTiming.java scripts/PhaseVTimingTest.java
java -cp build/phase-v-test PhaseVTimingTest
./gradlew build --no-daemon
```

Manual tests: all recipes available from survival crafting; process each station with correct and incorrect inputs, full inventory and cancel/break/reload during progress; verify milk/water bucket conservation. Test all four heat stages, timing pause, spoon once, ingredient ordering and separate mastery; test two clients and return bowl. Check journal filtering, search, recipe navigation, death/dimension/reload persistence. Test normal pot and Chef operations unchanged. Test mana at empty/near-full/full, ruined quality, existing magical cooldown and second magical meal. Test crock progression through unload/reload, existing dry herbs, jam oven fuel, finished output retrieval and block breaking. Compile/package and gameplay tests are required before release. Automatic Cooking workflow is removed; run validation locally.
