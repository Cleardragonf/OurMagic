import json
from pathlib import Path
root = Path("src/main/resources")
art = json.loads(Path("src/main/cooking-art/pixels.json").read_text())
for name, spec in art.items():
    assert len(spec["rows"]) == 16, name
    for row in spec["rows"]:
        assert len(row) == 16, name
        assert set(row) <= set(spec["palette"]) | {"."}, name
    for color in spec["palette"].values():
        assert len(color) == 6 and int(color, 16) >= 0, name
for folder in ("cooking", "cutting", "pot", "frying"):
    for path in (root / "data/ourmagic/recipes" / folder).glob("*.json"):
        recipe = json.loads(path.read_text())
        assert "type" in recipe and "result" in recipe, path
        if folder == "pot":
            assert len(recipe["ingredients"]) == 3, path
            assert recipe.get("cookingtime", 200) > 0, path
            assert 1 <= recipe.get("portions", 2) <= 16, path
for path in (root / "assets/ourmagic/models").rglob("*.json"):
    model = json.loads(path.read_text())
    for texture in model.get("textures", {}).values():
        if texture.startswith("ourmagic:"):
            name = texture.split(":", 1)[1]
            if name in art:
                assert len(art[name]["rows"]) == 16
print("Cooking resource checks passed")
