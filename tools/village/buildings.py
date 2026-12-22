"""The plains village: twelve buildings. Run to write the structure files the game loads."""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from kit import S, Mat
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/data/slayercraft/structure/village/plains/')

def small_house():
    s = S(seed=1); s.deck(-1, -2, 10, 8); s.room(0, 0, 9, 7, 2, 4, n='nds', so='wnw', e='nw', w='wn'); s.roof(-2, -3, 11, 9, 5, g=3)
    s.close(0, 0, 9, 7, 6); s.steps(4, -3); s.posts([(-1, -2), (10, -2), (3, -2), (6, -2)], 2, 3); s.hang(2, 4, -1); s.hang(7, 4, -1); s.hang(6, 5, 3)
    s.bed(1, 5, 2, 'white', 'south'); s.bed(3, 5, 2, 'light_gray', 'south'); s.put(8, 2, 6, 'barrel', facing='up'); s.put(8, 2, 5, 'composter'); s.put(5, 1, 3, 'campfire', lit=True, facing='north'); s.hang(4, 5, 4) if False else None
    s.toro(-3, -5); s.path(4, -7, 5, -4); s.lawn(-4, -7, 12, 11); s.put(11, 1, -4, 'azalea'); s.put(12, 1, -3, 'flowering_azalea'); return s

def farmhouse():                                                           # steep thatch, earthen floor side
    s = S(seed=2); s.deck(-1, -2, 13, 10); s.room(0, 0, 12, 8, 2, 4, n='wnds', so='nwwn', e='wnw', w='nww')
    s.roof(-2, -2, 14, 10, 6, g=2, tile='hay'); s.close(0, 0, 12, 8, 6); s.steps(7, -3, 2); s.posts([(-1, -2), (3, -2), (6, -2), (9, -2), (13, -2)], 2, 4)
    s.bed(1, 5, 2, 'white', 'south'); s.bed(3, 5, 2, 'white', 'south'); s.bed(5, 5, 2, 'brown', 'south'); s.put(9, 1, 4, 'campfire', lit=True, facing='north'); s.put(11, 2, 7, 'composter'); s.put(11, 2, 6, 'smoker', facing='west')
    s.hang(5, 4, -1); s.hang(10, 4, -1); s.path(7, -7, 8, -4); s.lawn(-4, -7, 17, 13)
    for z in range(0, 5): s.put(16, 1, z, 'hay_block', axis='x'); s.put(16, 2, z, 'hay_block', axis='x') if z in (1, 2, 3) else None
    s.put(-3, 1, 1, 'barrel', facing='up'); s.put(-3, 1, 2, 'barrel', facing='up'); s.put(-3, 2, 1, 'flower_pot'); return s

def townhouse():                                                           # two storeys, shop below, latticed front
    s = S(seed=3)
    class Town(Mat): tile = 'deepslate_brick'
    s.m = Town; s.deck(-1, -1, 10, 10); s.room(0, 0, 9, 9, 2, 4, n='ldl', so='wnw', e='wnw', w='wnw')
    s.roof(-2, -3, 11, 11 + 1, 5, g=99, maxk=3); s.fill(1, 6, 2, 8, 6, 8, 'spruce_planks'); s.room(0, 1, 9, 9, 7, 4, n='sls', so='nsn', e='wn', w='nw', floor=False)
    for x in range(-1, 11):                                                 # balcony rail
        s.put(x, 7, -1, 'dark_oak_fence') if 0 <= x <= 9 else None
    s.roof(-2, -1, 11, 11, 10, g=3); s.close(0, 1, 9, 9, 11); s.steps(4, -2, 2)
    s.put(8, 2, 8, 'cartography_table'); s.put(7, 2, 8, 'chest', facing='north'); s.tag(7, 2, 8, id='minecraft:chest', LootTable='minecraft:chests/village/village_cartographer'); s.put(1, 2, 8, 'loom', facing='north'); s.bed(2, 7, 7, 'red', 'south'); s.bed(5, 7, 7, 'red', 'south')
    for y in range(2, 7): s.put(1, y, 2 + (y - 2), 'spruce_stairs', facing='south', half='bottom'); s.cut(1, 6, 2 + (y - 2) + 1)
    for y in (4, 3): s.put(-1, y, -2, 'red_wool' if False else 'red_wall_banner', facing='north') if False else None
    s.hang(1, 4, -2); s.hang(8, 4, -2); s.path(4, -6, 5, -3); s.lawn(-3, -6, 12, 12); return s

def merchant():                                                            # main house, side wing, walled garden with a pond
    s = S(seed=4); s.deck(-1, 6, 16, 17); s.room(0, 7, 15, 16, 2, 5, n='nssdn', so='wnwnw', e='wnw', w='wnw'); s.roof(-3, 4, 18, 18, 6, g=4); s.close(0, 7, 15, 16, 7)
    s.deck(17, -2, 24, 12); s.room(18, -1, 23, 11, 2, 4, n='nw', so='ww', e='wnwn', w='sssn'); s.roof(17, -3, 25, 13, 5, g=3, axis='z'); s.close(18, -1, 23, 11, 6)
    s.garden_wall(-5, -8, 26, 20, gate=[(8, -8), (9, -8), (10, -8)]); s.steps(10, 5, 2)
    for x in (7, 11): s.posts([(x, -8)], 1, 4, 'dark_oak_log')
    s.roof(5, -10, 13, -6, 5, g=1, curl=True)
    s.path(8, -10, 10, 4); s.path(10, 2, 11, 4)
    for x in range(-2, 6):
        for z in range(-4, 3):
            if ((x - 1.5) / 3.6) ** 2 + ((z + .8) / 2.9) ** 2 < 1: s.put(x, 0, z, 'water', level=0)
            elif ((x - 1.5) / 4.6) ** 2 + ((z + .8) / 3.9) ** 2 < 1: s.put(x, 0, z, s.r.choice(['mossy_cobblestone', 'moss_block', 'stone', 'andesite']))
    for x in range(-2, 6): s.slab(x, 1, -1, 'mangrove')
    s.put(0, 1, 1, 'lily_pad'); s.put(3, 1, -3, 'lily_pad'); s.lawn(-5, -8, 26, 20); s.cherry(-2, -5, h=5, rad=3); s.toro(6, 1); s.toro(13, -4); s.toro(13, 3)
    s.posts([(-1, 6), (4, 6), (9, 6), (16, 6)], 2, 4); [s.hang(x, 4, 6) for x in (2, 7, 13)]
    s.bed(1, 13, 2, 'red', 'south'); s.bed(3, 13, 2, 'red', 'south'); s.put(14, 2, 15, 'cartography_table'); s.put(13, 2, 15, 'chest', facing='north'); s.tag(13, 2, 15, id='minecraft:chest', LootTable='minecraft:chests/village/village_plains_house'); s.put(12, 2, 15, 'bookshelf'); s.fill(6, 2, 11, 8, 2, 12, 'spruce_slab', type='top'); return s

def swordsmith():
    s = S(seed=5); s.deck(-1, -2, 14, 10, rim=0); s.fill(0, 1, -1, 13, 1, 9, ['cobblestone', 'stone_bricks', 'andesite', 'stone_bricks'])
    s.room(0, 0, 13, 9, 2, 5, n='oowww'[0:5], so='wwnww', e='wnw', w='wnw', floor=False); s.roof(-2, -3, 15, 11 + 0, 6, g=3); s.close(0, 0, 13, 9, 7)
    s.fill(8, 2, 0, 12, 5, 0, 'dark_oak_planks'); s.put(10, 3, 0, 'iron_bars'); s.put(11, 3, 0, 'iron_bars'); s.put(9, 3, 0, 'iron_bars')
    s.put(3, 2, 4, 'slayercraft:swordsmith_forge', facing='north'); s.put(5, 2, 3, 'anvil', facing='east'); s.put(1, 2, 8, 'smithing_table'); s.put(2, 2, 8, 'grindstone', face='floor', facing='north'); s.put(4, 2, 8, 'blast_furnace', facing='north', lit=True); s.put(5, 2, 8, 'blast_furnace', facing='north', lit=True); s.put(7, 2, 8, 'water_cauldron', level=3)
    for y in range(3, 15): s.put(4, y, 9 - 0, 'bricks') if y > 5 or True else None; s.put(5, y, 9, 'bricks')
    s.put(4, 15, 9, 'campfire', lit=True, facing='north'); s.put(5, 15, 9, 'brick_slab', type='bottom'); s.put(3, 14, 9, 'brick_stairs', facing='east', half='top'); s.put(6, 14, 9, 'brick_stairs', facing='west', half='top')
    s.steps(1, -3, 5); s.bed(11, 7, 2, 'gray', 'south'); s.put(12, 2, 2, 'chest', facing='west'); s.tag(12, 2, 2, id='minecraft:chest', LootTable='slayercraft:chests/swordsmith'); s.hang(3, 4, -1); s.hang(6, 4, -1); s.hang(9, 6, 4)
    s.path(2, -7, 4, -4); s.lawn(-4, -7, 18, 12); s.fill(16, 1, 2, 17, 1, 6, 'spruce_log', axis='x'); s.fill(16, 2, 3, 17, 2, 5, 'spruce_log', axis='x'); s.put(16, 1, -1, 'coal_block'); s.put(17, 1, -1, 'coal_block'); s.put(16, 1, 0, 'raw_iron_block'); return s

def torii(s, x0, x1, z, h=7):
    for x in (x0, x1):
        s.put(x, 1, z, 'polished_blackstone'); s.fill(x, 2, z, x, h, z, 'stripped_mangrove_log', axis='y')
    s.fill(x0 - 1, h - 1, z, x1 + 1, h - 1, z, 'mangrove_planks'); s.fill(x0 - 1, h + 1, z, x1 + 1, h + 1, z, 'stripped_mangrove_log', axis='x')
    for x in range(x0 - 2, x1 + 3): s.slab(x, h + 2, z, 'polished_blackstone')
    for x, f in ((x0 - 2, 'east'), (x1 + 2, 'west')): s.put(x, h + 1, z, 'mangrove_slab', type='top'); s.stair(x, h + 2, z, 'polished_blackstone', OPPX[f]); 
    s.put((x0 + x1) // 2, h, z, 'chiseled_polished_blackstone')
OPPX = dict(east='west', west='east')

def shrine():
    s = S(seed=6)
    class Red(Mat): post, beam, plank, foot = 'stripped_mangrove_log', 'stripped_mangrove_log', 'spruce', 'mangrove_planks'; tile = 'waxed_oxidized_cut_copper'
    s.m = Red; s.fill(-3, 0, 9, 13, 1, 23, ['stone_bricks', 'stone_bricks', 'mossy_stone_bricks', 'andesite']); s.fill(-2, 2, 10, 12, 2, 22, 'spruce_planks')
    for i, y in enumerate((1, 2)): s.steps(3, 8 + i, 5) if y == 1 else [s.stair(x, 2, 9, 'stone_brick', 'south') for x in range(3, 8)]
    s.room(0, 13, 10, 21, 3, 5, n='sos'[0:3] + 's', so='www', e='wn', w='nw', bay=3); [s.cut(x, y, 13) for x in (4, 5) for y in (3, 4, 5)]
    s.roof(-4, 8, 14, 25 + 1, 7, g=4); s.close(0, 13, 10, 21, 8); s.posts([(-1, 10), (3, 10), (7, 10), (11, 10)], 3, 4, 'stripped_mangrove_log')
    for x in (4, 5, 6): s.put(x, 3, 20, 'polished_blackstone'); s.put(x, 4, 20, 'candle', candles=3, lit=True)
    s.put(5, 4, 20, 'brewing_stand'); s.put(2, 3, 20, 'bookshelf'); s.bed(8, 18, 3, 'white', 'south'); s.put(5, 3, 11, 'barrel', facing='up'); s.put(5, 7, 10, 'bell', attachment='ceiling', facing='north'); s.hang(1, 5, 11); s.hang(9, 5, 11)
    torii(s, 1, 9, -4); torii(s, 2, 8, 3, 6); s.path(4, -8, 6, 7)
    for x in (2, 8):
        s.put(x, 1, 6, 'stone_bricks'); s.put(x, 2, 6, 'chiseled_stone_bricks'); s.stair(x, 3, 6, 'stone_brick', 'south')
    s.lawn(-7, -8, 17, 27); [s.toro(x, z) for x in (-1, 11) for z in (-1, 5)]; s.cherry(-4, 2, h=6, rad=3.6); s.cherry(14, 4, h=5, rad=3.2); return s

def scroll_house():                                                        # plaster storehouse on a dark tiled foot
    s = S(seed=7)
    class Kura(Mat): foot, post = 'deepslate_bricks', 'calcite'
    s.m = Kura; s.deck(-1, -1, 9, 9, rim=0); s.room(0, 0, 8, 8, 2, 8, n='w', so='w', e='w', w='w', bay=8, floor=True)
    for (x, y, z), (n, p) in list(s.b.items()):
        if n == 'minecraft:calcite' and p.get('axis'): s.put(x, y, z, 'calcite')
        if y in (2, 3) and (x in (0, 8) or z in (0, 8)) and 0 <= x <= 8 and 0 <= z <= 8: s.put(x, y, z, 'deepslate_bricks' if (x + z + y) % 2 else 'deepslate_tiles')
        if y == 9 and (x in (0, 8) or z in (0, 8)): s.put(x, y, z, 'stripped_dark_oak_log', axis='x' if z in (0, 8) else 'z')
    for y, h in ((2, 'lower'), (3, 'upper')): s.put(4, y, 0, 'dark_oak_door', facing='south', half=h, hinge='left', open=False)
    for x in (3, 5): s.fill(x, 2, 0, x, 4, 0, 'dark_oak_log', axis='y')
    s.put(4, 4, 0, 'stripped_dark_oak_log', axis='x')
    for x, z, f in ((4, 0, 'north'), (0, 4, 'west'), (8, 4, 'east'), (4, 8, 'south')):
        s.put(x, 7, z, 'slayercraft:shoji'); dx, dz = {'north': (0, -1), 'south': (0, 1), 'east': (1, 0), 'west': (-1, 0)}[f]
        a, b = ((1, 0), (-1, 0)) if dz else ((0, 1), (0, -1)); [s.put(x + dx + q[0], 7, z + dz + q[1], 'dark_oak_trapdoor', facing=f, open=True, half='bottom') for q in (a, b)]
    s.roof(-2, -2, 10, 10, 9, g=3); s.close(0, 0, 8, 8, 10); s.roof(1, -3, 7, 0 - 1, 5, g=99, maxk=1, curl=True); s.steps(4, -2)
    for z in (2, 4, 6): s.fill(1, 2, z, 1, 5, z, 'bookshelf'); s.fill(7, 2, z, 7, 5, z, 'bookshelf')
    s.fill(1, 2, 7, 7, 5, 7, 'bookshelf'); s.put(4, 2, 4, 'lectern', facing='north'); s.bed(3, 2, 2, 'white', 'south') if False else None; s.put(5, 1, 5, 'ochre_froglight', axis='y')
    s.toro(-2, -4); s.toro(10, -4); s.path(4, -6, 4, -3); s.lawn(-4, -6, 12, 11); return s

def bell_square():
    s = S(seed=8)
    for x in range(-10, 11):
        for z in range(-10, 11):
            r = (x * x + z * z) ** .5
            if r < 10.4: s.put(x, 0, z, s.r.choice(['stone_bricks', 'andesite', 'cobblestone', 'polished_andesite']) if r > 8.6 or r < 4.6 else s.r.choice(['dirt_path', 'gravel', 'dirt_path', 'dirt_path']))
    s.fill(-2, 1, -2, 2, 1, 2, 'stone_bricks')                              # bell tower
    for x in (-2, 2):
        for z in (-2, 2): s.fill(x, 2, z, x, 7, z, 'dark_oak_log', axis='y')
    for x in range(-1, 2): 
        for z in (-2, 2): s.put(x, 7, z, 'stripped_dark_oak_log', axis='x'); s.put(z, 7, x, 'stripped_dark_oak_log', axis='z'); s.put(x, 2, z, 'dark_oak_fence') if x else None; s.put(z, 2, x, 'dark_oak_fence') if x else None
    s.fill(-1, 7, 0, 1, 7, 0, 'stripped_dark_oak_log', axis='x'); s.put(0, 6, 0, 'bell', attachment='ceiling', facing='north'); s.roof(-4, -4, 4, 4, 7, g=99)
    for q, f in ((-3, 'south'), (3, 'north')): s.stair(0, 1, q, 'stone_brick', f)
    for x in range(5, 8):                                                    # well
        for z in range(4, 7): s.put(x, 1, z, 'cobblestone_wall') if (x, z) != (6, 5) else s.put(6, 0, 5, 'water', level=0)
    for x in (5, 7): s.posts([(x, 5)], 2, 2, 'dark_oak_fence')
    s.fill(5, 4, 5, 7, 4, 5, 'stripped_dark_oak_log', axis='x'); s.put(6, 3, 5, 'chain', axis='y')
    for x in range(4, 9): s.stair(x, 5, 4, 'spruce', 'south'); s.stair(x, 5, 6, 'spruce', 'north'); s.slab(x, 6, 5, 'spruce'); s.put(x, 5, 5, 'spruce_planks')
    for x, z in ((-7, 5), (-6, -6), (7, -6)): 
        for dx in range(-1, 2):
            for dz in range(-1, 2): s.put(x + dx, 0, z + dz, 'grass_block')
        s.cherry(x, z, h=5, rad=3.4)
    [s.toro(x, z) for x, z in ((-4, -8), (4, -8), (-4, 8), (3, 8))]
    for x in range(-2, 1): s.stair(x, 1, 7, 'spruce', 'south')
    s.lawn(-11, -11, 11, 11); return s

def paddies():
    s = S(seed=9)
    for lv, (x0, z0, x1, z1) in enumerate(((0, 0, 16, 4), (0, 5, 16, 9), (0, 10, 16, 14))):
        for x in range(x0 - 1, x1 + 2):
            for z in range(z0, z1 + 1):
                s.fill(x, 0, z, x, lv, z, 'dirt'); edge = x in (x0 - 1, x1 + 1) or z == z0 or x == 8 or (lv == 2 and z == z1) or (lv == 0 and z == z1 and x % 4 == 3)
                if edge: s.put(x, lv, z, s.r.choice(['packed_mud', 'grass_block', 'packed_mud', 'coarse_dirt'])); 
                elif (x + 1) % 4 == 0 or lv == 0 and z == 2: s.put(x, lv, z, 'water', level=0)
                else: s.put(x, lv, z, 'farmland', moisture=7); s.put(x, lv + 1, z, 'wheat', age=s.r.choice([5, 6, 7, 7]))
        if lv: 
            for x in range(-1, 18): s.put(x, lv, z0, s.r.choice(['cobblestone', 'mossy_cobblestone', 'stone']))
    s.stair(8, 1, 4, 'cobblestone', 'south'); s.stair(8, 2, 9, 'cobblestone', 'south'); s.cut(8, 1, 5) if False else None
    s.posts([(4, 7)], 2, 3, 'spruce_fence'); s.put(4, 5, 7, 'carved_pumpkin', facing='north'); s.put(3, 4, 7, 'spruce_fence'); s.put(5, 4, 7, 'spruce_fence'); s.put(4, 6, 7, 'hay_block', axis='y')
    s.fill(19, 0, 8, 23, 1, 13, 'stone_bricks'); s.room(19, 8, 23, 13, 2, 4, n='dw', so='w', e='w', w='w', bay=2, floor=False); s.roof(17 + 1, 7, 24, 14 + 1, 5, g=2, axis='x', tile='hay'); s.close(19, 8, 23, 13, 6); s.stair(20, 1, 7, 'cobblestone', 'south'); s.put(22, 2, 12, 'composter'); s.path(8, -2, 8, -1); s.lawn(-3, -2, 25, 16); return s

def dojo():
    s = S(seed=10); s.garden_wall(-6, -18, 24, 16, gate=[(8, -18), (9, -18), (10, -18)])
    for x in (7, 11): s.fill(x, 1, -18, x, 5, -18, 'dark_oak_log', axis='y')
    s.fill(8, 5, -18, 10, 5, -18, 'stripped_dark_oak_log', axis='x'); s.roof(5, -20, 13, -16, 6, g=1)
    s.deck(-2, -2, 20, 14); s.room(0, 0, 18, 12, 2, 6, n='sssdss'.replace('d', 'o'), so='wnwnwn', e='wnnw', w='wnnw'); s.roof(-4, -4, 22, 16, 7, g=5); s.close(0, 0, 18, 12, 8)
    s.posts([(x, -2) for x in (-2, 3, 7, 11, 15, 20)], 2, 6, 'stripped_dark_oak_log'); [s.hang(x, 5, -2) for x in (5, 13)]; [s.hang(x, 8, 6) for x in (4, 9, 14)]; s.steps(8, -3, 3)
    s.path(8, -20, 10, -4); s.fill(-3, 0, -14, 6, 0, -6, ['sand', 'sand', 'gravel', 'sand']); s.fill(12, 0, -14, 21, 0, -6, 'smooth_sandstone')
    for x in (13, 16, 19):                                                  # straw practice posts
        s.put(x, 1, -10, 'spruce_fence'); s.put(x, 2, -10, 'hay_block', axis='y'); s.put(x, 3, -10, 'hay_block', axis='y')
    for x, z in ((-1, -11), (3, -9), (0, -7)): s.put(x, 1, z, 'mossy_cobblestone'); s.put(x + 1, 1, z, 'andesite_slab', type='bottom')
    s.lawn(-6, -20, 24, 16); s.cherry(-3, -15 + 1, h=6, rad=3.6); s.toro(6, -15); s.toro(12, -15); s.toro(6, -5); s.toro(12, -5)
    s.fill(7, 2, 11, 11, 2, 11, 'spruce_slab', type='top'); s.put(9, 3, 11, 'potted_cherry_sapling'); s.put(8, 3, 11, 'candle', candles=2, lit=True); s.put(10, 3, 11, 'candle', candles=2, lit=True); s.put(8, 4, 11, 'blue_wall_banner', facing='north') if False else None; [s.put(x, 6, 6, 'lantern', hanging=True) and None for x in ()]
    for x in (5, 7, 9, 11, 13): s.put(x, 5, 11, 'blue_wall_banner' if x % 4 == 1 else 'white_wall_banner', facing='north')
    for x in (4, 6, 8, 10, 12, 14):
        for z in (6, 8): s.put(x, 2, z, 'blue_carpet')
    for z in (3, 5, 7, 9): s.put(17, 2, z, 'spruce_slab', type='bottom'); s.put(1, 2, z + 1, 'spruce_slab', type='bottom')
    for x in (1, 17): s.put(x, 2, 2, 'armor_stand') if False else s.put(x, 2, 2, 'grindstone', face='floor', facing='north') if x == 1 else s.put(x, 2, 2, 'barrel', facing='up')
    return s

def tea_house():
    s = S(seed=11)
    class Tea(Mat): tile = 'deepslate_brick'
    s.m = Tea; s.deck(-1, -1, 8, 8); s.room(0, 0, 7, 7, 2, 4, n='ssd'[0:3], so='wnw', e='sw', w='nw'); s.roof(-2, -2, 9, 9, 5, g=99) if False else s.roof(-3, -3, 10, 9 + 0, 5, g=3); s.close(0, 0, 7, 7, 6); s.steps(7, -2) if False else s.steps(4, -2, 3)
    s.fill(-9, 0, -4, -4, 0, 3, ['gravel', 'dirt_path', 'gravel'])
    for x, z in ((-7, -2),):                                                 # red parasol and benches
        s.posts([(x, z)], 1, 3, 'spruce_fence'); s.fill(x - 1, 4, z - 1, x + 1, 4, z + 1, 'red_wool'); [s.put(x + a, 4, z + b, 'red_carpet') for a, b in ()]
        for a, b in ((-2, 0), (2, 0), (0, -2), (0, 2)): s.put(x + a, 3, z + b, 'mangrove_slab', type='top'); 
        s.put(x, 5, z, 'red_carpet')
    for z in (0, 1, 2): s.put(-8, 1, z, 'spruce_slab', type='bottom') if z != 0 else None; s.put(-5, 1, z, 'red_carpet')
    s.put(6, 2, 6, 'smoker', facing='north'); s.put(5, 2, 6, 'water_cauldron', level=3); s.fill(2, 2, 3, 3, 2, 4, 'spruce_slab', type='top'); s.put(2, 3, 3, 'flower_pot'); s.bed(1, 5, 2, 'pink', 'south'); s.hang(3, 4, -1)
    for x, z in ((10, 2), (10, 3), (11, 2), (11, 4), (10, 5), (12, 3), (11, 6), (12, 5)):
        h = s.r.randint(5, 8); [s.put(x, y, z, 'bamboo', age=1, leaves='large' if y > h - 2 else 'small' if y > h - 4 else 'none', stage=0) for y in range(1, h)]
    s.path(4, -6, 6, -3); s.lawn(-10, -6, 13, 11); s.toro(1, -4); return s

def pagoda():
    s = S(seed=12)
    class Red(Mat): post, beam, foot = 'stripped_mangrove_log', 'stripped_mangrove_log', 'mangrove_planks'
    s.m = Red; s.fill(-3, 0, -3, 15, 1, 15, ['stone_bricks', 'andesite', 'stone_bricks', 'polished_andesite']); [s.stair(x, 1, -4, 'stone_brick', 'south') for x in range(5, 8)]
    y = 2
    for i in range(5):
        a, b = i, 12 - i; h = 5 if i == 0 else 4; last = i == 4; bay = {12: 4, 10: 5, 8: 4, 6: 3, 4: 2}[b - a]
        s.room(a, a, b, b, y, h, n=('wdw' if i == 0 else 'nnn'), so='nnn', e='nnn', w='nnn', bay=bay, floor=i == 0)
        s.roof(a - 3, a - 3, b + 3, b + 3, y + h - 1, g=99, maxk=99 if last else 3); s.close(a, a, b, b, y + h)
        if not last:
            for x in range(a, b + 1):
                for z in (a, b): s.put(x, y + h + 1, z, 'mangrove_fence') if False else None
        for x, z in ((a - 2, a - 2), (b + 2, a - 2), (a - 2, b + 2), (b + 2, b + 2)): s.hang(x, y + h - 2, z)
        y += h + 2 - 0
    s.lawn(-7, -8, 19, 19); s.path(5, -8, 7, -5); [s.toro(x, -6) for x in (3, 9)]; s.cherry(-4, 17 - 20 + 0, h=5, rad=3); s.cherry(17, 16, h=6, rad=3.4); return s

def cherry_garden():
    s = S(seed=20); s.lawn(0, 0, 8, 8); s.path(4, 0, 4, 2); s.cherry(4, 5, h=5, rad=3); s.toro(2, 1); s.put(1, 1, 6, 'spruce_slab', type='bottom'); s.put(1, 1, 5, 'spruce_slab', type='bottom'); s.entrance(4); return s
def bamboo_grove():
    s = S(seed=21); s.lawn(0, 0, 6, 6); s.path(3, 0, 3, 1)
    for x in range(7):
        for z in range(2, 7):
            if s.r.random() < .45:
                h = s.r.randint(5, 10); [s.put(x, y, z, 'bamboo', age=1, leaves='large' if y > h - 2 else 'small' if y > h - 4 else 'none', stage=0) for y in range(1, h)]
    s.entrance(3); return s

# building: (function, x of the entrance path, where people start, houses-pool weight)
ALL = dict(small_house=(small_house, 4, [(6, 2, 5)], 5), farmhouse=(farmhouse, 7, [(7, 2, 5), (3, 2, 3)], 4), townhouse=(townhouse, 4, [(5, 2, 5), (6, 2, 3)], 4), merchant_house=(merchant, 9, [(5, 2, 13), (10, 2, 12)], 2),
           swordsmith=(swordsmith, 3, [(9, 2, 4)], 1), shrine=(shrine, 5, [(5, 3, 17)], 0), scroll_house=(scroll_house, 4, [(4, 2, 3)], 2), rice_terraces=(paddies, 8, [(21, 2, 10)], 3), dojo=(dojo, 9, [], 0),
           tea_house=(tea_house, 5, [(5, 2, 3)], 3), pagoda=(pagoda, 6, [(6, 2, 6)], 0), bell_square=(bell_square, None, [(4, 1, 0)], 0), cherry_garden=(cherry_garden, None, [], 0), bamboo_grove=(bamboo_grove, None, [], 0))
def build(n):
    f, door, people, _ = ALL[n]; s = f()
    if door is not None: s.entrance(door)
    s.people(*people); s.clear(); return s
