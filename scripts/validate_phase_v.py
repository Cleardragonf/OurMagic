"""Offline consistency checks for the Phase V source and resources. Not a Forge compile."""
import json, re
from pathlib import Path
root=Path("src/main/resources")
data=root/"data/ourmagic"
assets=root/"assets/ourmagic"
java=Path("src/main/java/com/ourmagic")
registry=(java/"registry/ModItems.java").read_text()
ids=re.findall(r'ITEMS\.register\("([^"]+)"', registry)
assert len(ids)==len(set(ids)), "Duplicate item registrations"
names=set(ids)
blocks=(java/"registry/ModBlocks.java").read_text()
blockids=set(re.findall(r'BLOCKS\.register\("([^"]+)"',blocks))
lang=json.loads((assets/"lang/en_us.json").read_text())
art=json.loads(Path("src/main/cooking-art/pixels.json").read_text())
def check_id(value):
    if value.startswith("ourmagic:"): assert value.split(":",1)[1] in names, value
def ingredient(value):
    if isinstance(value,list):
        assert value
        for option in value: ingredient(option)
    elif "item" in value: check_id(value["item"])
    else: assert "tag" in value,value
stations={"mill","mortar","mixer","crock"}
seen=set()
for path in (data/"recipes/processing").glob("*.json"):
    r=json.loads(path.read_text())
    assert r["type"]=="ourmagic:culinary_processing" and r["station"] in stations,path
    seen.add(r["station"])
    assert 1<=len(r["ingredients"])<=3 and 1<=r["time"]<=72000,path
    for i in r["ingredients"]: ingredient(i)
    check_id(r["result"]["item"])
    assert 1<=r["result"].get("count",1)<=64
assert seen==stations,seen
for path in (data/"tags/items/experimental").glob("*.json"):
    for item in json.loads(path.read_text())["values"]: check_id(item)
for name in ("grain_mill","mortar_and_pestle","mixing_bowl","aging_crock"):
    assert name in names and name in blockids and "block.ourmagic."+name in lang,name
    for path in (assets/"blockstates"/(name+".json"),assets/"models/block"/(name+".json"),assets/"models/item"/(name+".json"),data/"loot_tables/blocks"/(name+".json"),data/"recipes"/(name+".json")): json.loads(path.read_text())
for name in ("flour","ground_spice","butter","fresh_curds","vegetable_oil","tomato_sauce","stock_base","marinated_beef","tenderized_beef","wooden_spoon","experimental_stew","moonspice","mana_infused_berries","arcane_broth","astral_stew","aged_cheese","pickled_cucumber","fermented_cabbage","berry_preserve_base","berry_jam","dried_apple","dried_berries"):
    assert name in names and "item.ourmagic."+name in lang,name
    model=json.loads((assets/"models/item"/(name+".json")).read_text())
    spec=art[model["textures"]["layer0"].split(":",1)[1]]
    assert len(spec["rows"])==16 and all(len(row)==16 and set(row)<=set(spec["palette"])|{"."} for row in spec["rows"]),name
for path in (data/"recipes/pot/arcane_broth.json",data/"recipes/pot/astral_stew.json"):
    r=json.loads(path.read_text())
    assert len(r["ingredients"])==3 and r["portions"]==1
    for i in r["ingredients"]: ingredient(i)
    check_id(r["result"]["item"])
print("Phase V resource and registration checks passed")
