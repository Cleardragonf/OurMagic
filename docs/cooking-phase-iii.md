# Cooking Phase III — Advanced Cuisine and Magical Dining

Status: approved implementation plan; gameplay features described below are NOT yet implemented.
Branch: `Cooking` (continues Phase I and II; no merge to `feature/1.3.32`).
Target: Minecraft Forge 1.20.1 / Java 17.

## Design goals
- Keep ordinary meals useful; magical meals are a thoughtful upgrade, not a requirement for survival.
- Build on existing pot, skillet, cutting board, cookbook, herb processing, pantry and orchard resources rather than duplicating them.
- Preserve vanilla-like interaction, especially vanilla soup-bowl silhouette and return-to-bowl mechanics.
- Make every new effect server-authoritative, persistent when necessary, multiplayer-safe, and data-driven.
- No GitHub Actions creation or modification as part of Phase III.

## III-A — Advanced preparation and multi-stage recipes
- Support explicit intermediate ingredients made by cutting, frying, drying and simmering.
- Expand recipes into named categories (soups/stews, pan meals, baked dishes, herbal dishes, desserts) rather than expanding pot inventory capacity just to support complex recipes.
- Add a recipe discovery/progression guide in the existing cookbook, showing required station, preparatory steps and ingredient alternatives.
- Prefer JSON recipes and vanilla ingredient/tag format; keep recipe consumption and return-container logic deterministic.
- Initial showcase chain: prepare vegetables on the cutting board -> fry a topping in the skillet -> combine into a hearty stew in the cooking pot -> serve in the existing vanilla-based soup bowl.
- Acceptance: prepared components cannot duplicate, vanish on reload or consume unexpected extra portions; existing recipes continue to work.

## III-B — Seasoning and herbs
- Reuse the Phase II herb drying and spice ingredients.
- Add optional seasoning per compatible recipe, with a clearly identified benefit (e.g. small saturation bonus or a short-duration situational buff).
- Do not allow unlimited additive stacking of seasoning bonuses. No seasoning should override poison/allergy-style safety effects of existing mod systems.
- Acceptance: seasoning is visible in the cookbook/tooltip and never changes the result for recipes that do not opt in.

## III-C — Magical cuisine
- Add *distinct* magical recipes using existing mana/elemental ingredient systems where possible; introduce new ingredients only where the source lacks equivalent items.
- Proposed recipe families: Ember Broth (temporary fire protection), Verdant Stew (brief regeneration), Tidal Chowder (temporary water-breathing), and Stormfruit Tart (short mobility benefit).
- Effects should be bounded and cooldown-aware; do not allow stacking the same meal buff indefinitely. Validate effects on dedicated servers.
- Make mystical effects secondary to hunger/saturation, and clearly communicate exact effect/duration in tooltips.
- Acceptance: effects apply on consumption server-side, expire normally and cannot be farmed by repeated instant consumption.

## III-D — Presentation and kitchen interaction
- Add an optional serving platter/table presentation on top of the existing food display mechanics, with modest size and no dynamic item explosions.
- Layer coherent ingredient, cooking and serving sounds/particles over the existing workstation animations.
- Keep ordinary pots, skillets, shelves and cabinets visually consistent with existing authored assets.
- Acceptance: correct facing, no z-fighting, no invisible held items, synchronized display between clients.

## III-E — Cookbook usability and progression
- Tabs for recipe category and station, search, ingredient substitutions, recipe prerequisites and cooked/not-yet-discovered states.
- Do not gate fundamental food behind magical progression. Discover advanced dishes through making intermediates and recipes.
- Acceptance: UI still opens on dedicated server connections; client search/filtering never changes authoritative recipe data.

## III-F — Balance and regression pass
- Tune hunger, saturation, effect duration, ingredient rarity and recipe time together.
- Confirm compatibility with vanilla food, base-block drops, pantries, fuel exhaustion and brewing/cooking systems.
- Confirm no spoilage or passive food decay unless it becomes a separately approved future feature.

## Implementation sequence
1. III-A1: inspect actual recipe interfaces, block entities and cookbook. Add one end-to-end multi-stage recipe using currently registered items; update all necessary recipes, assets and guide metadata.
2. III-A2: add additional advanced food families and cookbook grouping.
3. III-B: seasoning hooks and balanced herb effects.
4. III-C: magical cuisine and bounded consumption effects.
5. III-D/E: visuals, sounds, cookbook filters, discovery.
6. III-F: automated static/compile checks if available locally, then manual in-game test checklist.

## Required validation
- Gradle Java 17 compile + resource validation, reported separately from in-game tests.
- Fresh and migrated worlds: insert/cook/serve and save/reload in the middle of progress.
- Dedicated server with two clients: recipe result, animations, item placement and buff synchronization.
- Soup bowl: retain vanilla model silhouette and standard bowl return behavior.
- Negative tests: insufficient items, invalid tags, full inventory, interrupted heat, invalid station, repeated consumption and broken blocks.
- Inventory conservation: every preparatory and serving stage must account for consumed and returned items.

Do not mark stages implemented without source changes and corresponding validation evidence.
