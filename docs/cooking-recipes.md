# Cooking recipe format (Forge 1.20.1)

Cutting recipes live in `data/<namespace>/recipes/`. Use `ourmagic:cutting` as the type, a standard Minecraft ingredient (item, tag or alternatives), and a result item with count. The board accepts one input and returns the configured output. Collect multi-item outputs before further processing. Recipes reload through `/reload`.

```json
{
  "type": "ourmagic:cutting",
  "ingredient": {
    "tag": "forge:vegetables/carrot"
  },
  "result": {
    "item": "ourmagic:carrot_slices",
    "count": 2
  }
}
```

Avoid overlapping ingredients unless their outputs are equivalent. This example is illustrative, not an installed recipe.
