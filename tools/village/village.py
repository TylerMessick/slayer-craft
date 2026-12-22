#!/usr/bin/env python3
"""Writes the villages the game generates: roads, buildings in five biome versions, people, and the pools that join them.
Every village has a bell square; one road from it leads to the dojo, the opposite one to a shrine or pagoda, a third passes the swordsmith."""
import copy, json, os, re, shutil, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from kit import S, Compound, List, Int, String
from nbtlib import Double, Byte
import buildings as B
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/data/')
D = R + 'slayercraft/'
def w(p, d): os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(d, open(p, 'w'), indent=1)

# (pattern, replacement) on block names; the first match wins
TREE = lambda t: [('cherry_log', t + '_log'), ('cherry_leaves', t + '_leaves'), ('pink_petals', None), ('potted_cherry_sapling', 'potted_%s_sapling' % t)]
BIOME = dict(
    plains=[],
    taiga=[('deepslate_tile_(stairs|slab)', r'dark_oak_\1'), ('deepslate_tiles', 'dark_oak_planks'), ('deepslate_brick_(stairs|slab)', r'spruce_\1'), ('(?<!d)deepslate_bricks', 'spruce_planks'), ('^stone_bricks', 'mossy_stone_bricks'), *TREE('spruce')],
    snowy=[('deepslate_tile_(stairs|slab)', r'deepslate_brick_\1'), ('deepslate_tiles', 'deepslate_bricks'), *TREE('spruce')],
    savanna=[('^spruce_', 'acacia_'), ('calcite', 'smooth_sandstone'), ('deepslate_tile_(stairs|slab)', r'mud_brick_\1'), ('deepslate_tiles', 'mud_bricks'), *TREE('acacia')],
    desert=[('grass_block', 'sand'), ('^dirt$', 'sandstone'), ('dirt_path', 'smooth_sandstone'), ('calcite', 'white_terracotta'), ('deepslate_tile_(stairs|slab)', r'mud_brick_\1'), ('deepslate_tiles', 'mud_bricks'), ('^spruce_', 'jungle_'),
            ('^stone_brick_(stairs|slab|wall)', r'sandstone_\1'), ('chiseled_stone_bricks', 'chiseled_sandstone'), ('(mossy_)?stone_bricks', 'cut_sandstone'), ('(mossy_)?cobblestone$', 'sandstone'), ('flowering_azalea|azalea', 'dead_bush'), *TREE('acacia')])
def restyle(s, biome):
    t = S(); t.n = copy.deepcopy(s.n)
    for q, (n, p) in s.b.items():
        ns, k = n.split(':')
        if ns == 'minecraft':
            for a, b in BIOME[biome]:
                if re.search(a, k):
                    k = None if b is None else re.sub(a, b, k); break
        if k is None: continue
        p = dict(p)
        if k in ('dead_bush', 'sand', 'sandstone', 'smooth_sandstone', 'cut_sandstone'): p = {}
        if k == 'dead_bush' and not t.b.get((q[0], q[1] - 1, q[2]), ('x',))[0].endswith('sand'): continue
        t.b[q] = (ns + ':' + k, p)
    for q, v in t.n.items():
        for k in v:
            if isinstance(v[k], str) and v[k].startswith('slayercraft:village/') and not v[k].endswith(('/people', '/golem')): v[k] = v[k].replace('village/', 'village/%s/' % biome)
            if k == 'final_state' and biome == 'desert' and v[k].endswith('dirt_path'): v[k] = 'minecraft:smooth_sandstone'
    return t

ST = 'slayercraft:street'
def lamp(s, x, z): s.put(x, 1, z, 'stone_brick_wall'); s.put(x, 2, z, 'ochre_froglight', axis='y'); s.slab(x, 3, z, 'stone_brick')
def road(L, slots=(), end='slayercraft:village/streets', seed=1, special=None, first=0, target=ST):
    """Runs along z. Side slots hold houses; special names the pool of the first slot on the right."""
    s = S(seed=seed); s.path(1, 0, 5, L - 1)
    for z in range(L):
        for x in (0, 6): s.put(x, 0, z, s.r.choice(['grass_block', 'grass_block', 'gravel']))
    for z in range(3, L, 9): lamp(s, 0 if z % 2 else 6, z) if z not in slots else None
    s.jigsaw(3, 1, 0, 'north_up', name=ST, target=ST, pool='slayercraft:village/streets'); s.jigsaw(3, 1, L - 1, 'south_up', name=ST if target == ST else 'minecraft:empty', target=target, pool=end, first=first)
    for i, z in enumerate(slots):
        s.jigsaw(0, 1, z, 'west_up', target='slayercraft:entrance', pool='slayercraft:village/houses'); s.jigsaw(6, 1, z, 'east_up', target='slayercraft:entrance', pool=special if special and i == 0 else 'slayercraft:village/houses', first=first if special and i == 0 else 0)
    return s
def cross():
    s = S(seed=9); s.path(0, 0, 6, 6)
    for x, z in ((0, 0), (6, 6)): lamp(s, x, z)
    for x, z, f in ((3, 0, 'north_up'), (3, 6, 'south_up'), (0, 3, 'west_up'), (6, 3, 'east_up')): s.jigsaw(x, 1, z, f, name=ST, target=ST, pool='slayercraft:village/streets')
    return s
def square():
    s = B.build('bell_square')
    E = [('dojo', 0, -11, 'north_up', 30), ('sacred', 0, 11, 'south_up', 20), ('smith', 11, 0, 'east_up', 10), ('west', -11, 0, 'west_up', 0)]
    for n, x, z, f, pr in E:
        for k in range(-2, 3):
            for d in (10, 11): q = (x + k, 0, z // 11 * d) if z else (x // 11 * d, 0, z + k); s.put(*q, 'dirt_path')
        s.jigsaw(x, 1, z, f, name=ST, target=ST, pool='slayercraft:village/road_' + n, first=pr)
    s.jigsaw(-5, 1, 0, 'up_north', target='slayercraft:person', pool='slayercraft:village/golem'); return s

def person(name, id, **kw):
    s = S(); s.jigsaw(0, 0, 0, 'down_south', name='slayercraft:person')
    e = Compound({'blockPos': List[Int]([Int(0)] * 3), 'pos': List[Double]([Double(.5), Double(0), Double(.5)]), 'nbt': Compound({'id': String('minecraft:' + id), **kw})})
    s.save(D + 'structure/village/people/%s.nbt' % name, [e])
def pool(path, items, fallback='minecraft:empty', kind='rigid', proc='minecraft:empty', none=0):
    """none: weight of leaving the spot empty."""
    w(D + 'worldgen/template_pool/village/%s.json' % path, {'fallback': fallback, 'elements': [{'weight': k, 'element': {'element_type': 'minecraft:single_pool_element', 'location': 'slayercraft:village/' + n, 'processors': proc, 'projection': kind}} for n, k in items] + ([{'weight': none, 'element': {'element_type': 'minecraft:empty_pool_element'}}] if none else [])})

if __name__ == '__main__':
    shutil.rmtree(D + 'structure/village', ignore_errors=True); shutil.rmtree(D + 'worldgen/template_pool', ignore_errors=True)
    houses = {n: B.build(n) for n in B.ALL if n != 'bell_square'}; houses['bell_square'] = square()
    roads = dict(straight=road(22, (11,), seed=2), long=road(30, (8, 22), seed=3), cross=cross(), to_dojo=road(12, end='slayercraft:village/dojo', target='slayercraft:entrance', first=30, seed=4), to_shrine=road(12, end='slayercraft:village/sacred', target='slayercraft:entrance', first=20, seed=5),
                 past_smith=road(34, (18,), seed=6, special='slayercraft:village/smith', first=10), end=road(5, seed=7, end='minecraft:empty', target='minecraft:empty'))
    for n, s in houses.items(): json.dump([[*q, v[0].split(':')[1], v[1]] for q, v in s.b.items() if v[0] != 'minecraft:air' and 'jigsaw' not in v[0]], open('/tmp/v_%s.json' % n, 'w'))
    for b in BIOME:
        for n, s in {**houses, **roads}.items(): restyle(s, b).save(D + 'structure/village/%s/%s.nbt' % (b, n))
        P = lambda n: '%s/%s' % (b, n)
        pool(P('start'), [(P('bell_square'), 1)]); pool(P('houses'), [(P(n), v[3]) for n, v in B.ALL.items() if v[3]], 'slayercraft:village/%s/gardens' % b)
        pool(P('gardens'), [(P('cherry_garden'), 2)] + ([(P('bamboo_grove'), 1)] if b in ('plains', 'savanna') else []), none=4)
        pool(P('dojo'), [(P('dojo'), 1)]); pool(P('sacred'), [(P('shrine'), 3), (P('pagoda'), 2)]); pool(P('smith'), [(P('swordsmith'), 1)])
        ground = dict(kind='terrain_matching', proc='minecraft:empty' if b == 'desert' else 'minecraft:street_plains')
        pool(P('streets'), [(P('straight'), 5), (P('long'), 3), (P('cross'), 1)], 'slayercraft:village/%s/ends' % b, **ground); pool(P('ends'), [(P('end'), 1)], **ground)
        for r, n in (('dojo', 'to_dojo'), ('sacred', 'to_shrine'), ('smith', 'past_smith'), ('west', 'long')): pool(P('road_' + r), [(P(n), 1)], **ground)
        w(R + 'minecraft/worldgen/structure/village_%s.json' % b, {'type': 'minecraft:jigsaw', 'biomes': '#minecraft:has_structure/village_' + b, 'max_distance_from_center': 92, 'project_start_to_heightmap': 'WORLD_SURFACE_WG', 'size': 6,
          'spawn_overrides': {}, 'start_height': {'absolute': 0}, 'start_pool': 'slayercraft:village/%s/start' % b, 'step': 'surface_structures', 'terrain_adaptation': 'beard_thin', 'use_expansion_hack': False})
    person('villager', 'villager'); person('child', 'villager', Age=Int(-24000)); person('golem', 'iron_golem', PlayerCreated=Byte(0))
    pool('people', [('people/villager', 6), ('people/child', 1)]); pool('golem', [('people/golem', 1)])
    item = lambda n, a, b, k: {'type': 'minecraft:item', 'name': n, 'weight': k, 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b}}]}
    w(D + 'loot_table/chests/swordsmith.json', {'type': 'minecraft:chest', 'pools': [{'rolls': {'type': 'minecraft:uniform', 'min': 3, 'max': 6}, 'entries': [item('slayercraft:raw_scarlet_iron', 1, 3, 5), item('slayercraft:scarlet_ingot', 1, 1, 2), item('minecraft:iron_ingot', 1, 4, 6), item('minecraft:coal', 2, 6, 6), item('minecraft:string', 1, 4, 4), item('minecraft:bread', 1, 3, 4)]}]})
    print('villages ok', sum(len(f) for _, _, f in os.walk(D + 'structure/village')), 'pieces')
