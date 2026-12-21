# Phase II-C.4 — Distinct culinary bowls

Six herb dishes now register as independent SoupItem instances, each with individual nutrition and saturation. Each retains the vanilla bowl return behavior. Existing three-slot pot recipes now output the individual dishes, which automatically appear in the dynamic boiling tab of the Cookbook. The Creative Cooking tab includes all six.

Original palette-driven 16×16 pixel art reuses a consistent vanilla-style bowl outline while giving each stew different colors and toppings. The Gradle generateCookingArt task generates the PNG resources at build time.

| Dish | Hunger | Saturation modifier |
|---|---:|---:|
| Basil Garden Soup | 8 | 0.75 |
| Rosemary Beef Stew | 11 | 0.85 |
| Mint Forest Soup | 8 | 0.8 |
| Spicy Fish Stew | 9 | 0.75 |
| Garlic Chicken Soup | 9 | 0.8 |
| Ginger Vegetable Broth | 7 | 0.8 |

## Validation

Run `python scripts/validate_cooking.py` and `./gradlew generateCookingArt processResources compileJava` locally. In-game verify all six recipe permutations, distinct icons, two bowl servings, bowl returns in survival and creative behavior, searchable cookbook rows, and item names. No local build or in-game testing was performed by ChatGPT in this session.
