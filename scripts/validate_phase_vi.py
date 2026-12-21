"""Offline Phase VI registration, art and recipe checks; not a Forge compile."""
from pathlib import Path
import json,re,collections
J=Path('src/main/java/com/ourmagic')
A=Path('src/main/resources/assets/ourmagic')
D=Path('src/main/resources/data/ourmagic')
def load(p): return json.loads(p.read_text())
items=set(re.findall(r'ITEMS\.register\("([^"]+)"',(J/'registry/ModItems.java').read_text()))
blocks=set(re.findall(r'BLOCKS\.register\("([^"]+)"',(J/'registry/ModBlocks.java').read_text()))
lang=load(A/'lang/en_us.json')
tab=(J/'registry/ModCreativeTabs.java').read_text()
entities=(J/'registry/ModBlockEntities.java').read_text()
art=load(Path('src/main/cooking-art/phase_vi.json'))
for key,sprite in art.items():
    name=key.split('/')[1]
    assert name in items and 'item.ourmagic.'+name in lang and 'ModItems.'+name.upper()+'.get()' in tab,name
    assert len(sprite['rows'])==16 and all(len(row)==16 and set(row)<=set(sprite['palette'])|{'.'} for row in sprite['rows']),name
    assert load(A/'models/item'/f'{name}.json')['textures']['layer0']=='ourmagic:'+key,name
furniture='knife_rack spice_rack utensil_holder hanging_pans flour_sack ingredient_barrel oak_kitchen_counter spruce_kitchen_counter kitchen_basin feast_platter runic_stove enchanted_oven self_stirring_pot froststone_pantry arcane_mixing_bowl everwarm_platter'.split()
for name in furniture:
    assert name in items and name in blocks and 'block.ourmagic.'+name in lang,name
    assert 'ModBlocks.'+name.upper()+'.get()' in entities,name
    assert 'ModItems.'+name.upper()+'.get()' in tab,name
    for p in [A/'blockstates'/f'{name}.json',A/'models/block'/f'{name}.json',A/'models/item'/f'{name}.json',D/'loot_tables/blocks'/f'{name}.json',D/'recipes/phase_vi'/f'{name}.json']:load(p)
def ids(obj):
    if isinstance(obj,dict):
        for k,v in obj.items():
            if k=='item' and isinstance(v,str) and v.startswith('ourmagic:'):assert v[9:] in items,v
            else:ids(v)
    if isinstance(obj,list):
        for v in obj:ids(v)
seen={}
recipes=[]
for p in (D/'recipes').rglob('*.json'):
    r=load(p); is_new=p.name.startswith('vi_') or p.parent.name=='phase_vi'
    if is_new:ids(r);recipes.append(p)
    t=r.get('type')
    if t=='minecraft:crafting_shaped':
        rows=tuple(tuple(json.dumps(r['key'].get(ch,{}),sort_keys=True) for ch in row) for row in r['pattern'])
        key=(t,min(rows,tuple(tuple(reversed(row)) for row in rows)))
    elif t in ('ourmagic:baking','ourmagic:frying'):
        key=(t,json.dumps(r.get('ingredient'),sort_keys=True))
    elif t in ('ourmagic:culinary_processing','ourmagic:pot_cooking'):
        key=(t,r.get('station'),tuple(sorted(json.dumps(i,sort_keys=True) for i in r['ingredients'])))
    else:continue
    if key in seen:
        prior=seen[key]
        assert not (is_new or prior.name.startswith('vi_') or prior.parent.name=='phase_vi'),(prior,p)
    seen[key]=p
assert len(recipes)>=40,len(recipes)
for name in ['baking_oven','enchanted_oven','smokehouse']:
    states=load(A/'blockstates'/f'{name}.json')['variants']
    assert len(states)==16
    for model in states.values():
        if model['model'].endswith('_open'):assert (A/'models/block'/f'{name}_open.json').exists()
print(f'Phase VI checks passed: {len(art)} original sprites, {len(furniture)} registered blocks, {len(recipes)} recipes')
