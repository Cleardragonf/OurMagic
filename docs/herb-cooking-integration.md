# Cooking Phase II-C.3 — Herb integration

Six culinary herbs discovered through wild patches and grown on farmland now have cooking-pot uses. Existing soup and stew items are intentionally reused for this integration pass; distinct food items, tooltips and artwork are future work.

| Herb | Pot recipe | Other ingredients | Output | Cook ticks | Portions |
| --- | --- | --- | --- | ---: | ---: |
| Basil | basil_garden_soup | Carrot, potato | Vegetable soup | 220 | 2 |
| Rosemary | rosemary_beef_stew | Raw beef, potato | Beef stew | 260 | 2 |
| Mint | mint_forest_soup | Brown mushroom, potato | Forest mushroom soup | 200 | 2 |
| Chili pepper | chili_fish_stew | Raw cod, carrot | Fish stew | 240 | 2 |
| Garlic | garlic_chicken_soup | Raw chicken, carrot | Chicken soup | 240 | 2 |
| Ginger | ginger_vegetable_broth | Beetroot, potato | Vegetable soup | 200 | 2 |

These recipes use the existing `ourmagic:pot_cooking` serializer (exactly three ingredients); no station or network changes are necessary.

## Manual test checklist

1. Discover wild herb patches in freshly generated terrain; harvest and collect seeds.
2. Plant each seed in farmland and verify eight crop stages.
3. Harvest mature basil, rosemary, mint and chili by the existing regrowth interaction; verify garlic and ginger require breaking and replanting.
4. Place a lit cooking pot, add each listed ingredient trio in varying orders, and ensure the recipe processes and produces two servings.
5. Serve into the vanilla-based bowl, verify returning empty bowls and no ingredient duplication.
6. Check the cookbook recipe listing and asset appearances in-game.

**Validation status:** resources committed; Gradle build, datapack reload, runtime cooking and visual tests have **not** been executed in this session. Earlier herb patches and world generation are also unverified.
