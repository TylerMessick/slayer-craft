#!/usr/bin/env python3
"""Writes every small JSON file (models, tags, recipes, loot, world generation, Epic Fight data, language)."""
import json, os
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/')
def w(p, d): p = R + p; os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(d, open(p, 'w'), indent=2, ensure_ascii=False)
A, D = 'assets/slayercraft/', 'data/slayercraft/'
# ---- models
for o in ('scarlet_ore', 'deepslate_scarlet_ore'):
    w(A + 'blockstates/%s.json' % o, {'variants': {'': {'model': 'slayercraft:block/' + o}}}); w(A + 'models/block/%s.json' % o, {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'slayercraft:block/' + o}})
    w(A + 'models/item/%s.json' % o, {'parent': 'slayercraft:block/' + o})
for i in ('raw_scarlet_iron', 'scarlet_ingot', 'kings_blood'): w(A + 'models/item/%s.json' % i, {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'slayercraft:item/' + i}})
MOONS = ('lower_five', 'lower_four', 'lower_three', 'lower_two', 'lower_one', 'upper_six', 'upper_five', 'upper_four', 'upper_three', 'upper_two', 'upper_one')
for e in ('stray_demon', 'water_teacher', 'swordsman', 'lower_six', *MOONS): w(A + 'models/item/%s_spawn_egg.json' % e, {'parent': 'minecraft:item/template_spawn_egg'})
def el(f, t, tex, faces='nsewud', shade=True, light=0):
    names = dict(n='north', s='south', e='east', w='west', u='up', d='down'); out = {}
    for c in faces:
        if c in 'ns': uv = [f[0], 16 - t[1], t[0], 16 - f[1]]
        elif c in 'ew': uv = [f[2], 16 - t[1], t[2], 16 - f[1]]
        else: uv = [f[0], f[2], t[0], t[2]]
        out[names[c]] = {'uv': uv, 'texture': '#' + tex}
    q = {'from': f, 'to': t, 'shade': shade, 'faces': out}
    if light: q['neoforge_data'] = {'block_light': light, 'sky_light': light, 'ambient_occlusion': False}
    return q
els = [el([0, 0, 0], [16, 6, 16], 'brick'), el([0, 6, 0], [16, 8, 2], 'brick'), el([0, 6, 14], [16, 8, 16], 'brick'), el([0, 6, 2], [2, 8, 14], 'brick', 'ewu'), el([14, 6, 2], [16, 8, 14], 'brick', 'ewu'),
       el([2, 6, 2], [14, 7, 14], 'coals', 'u', False, 15), el([5, 6, 5], [11, 9.5, 11], 'brick', 'nsew'), el([4, 9.5, 4.5], [12, 11, 11.5], 'iron'), el([6, 11, 6], [10, 12.5, 10], 'iron', 'nsew'),
       el([1.5, 12.5, 5], [13, 15.2, 11], 'iron'), el([13, 13, 6], [15.5, 15.2, 10], 'iron'), el([15.5, 13.8, 7], [17.2, 15.2, 9], 'iron'), el([.4, 13.6, 5.8], [1.5, 15.2, 10.2], 'iron')]
w(A + 'models/block/swordsmith_forge.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:solid', 'ambientocclusion': True,
  'textures': {'brick': 'slayercraft:block/forge_brick', 'coals': 'slayercraft:block/forge_coals', 'iron': 'slayercraft:block/forge_iron', 'particle': 'slayercraft:block/forge_brick'}, 'elements': els})
w(A + 'blockstates/swordsmith_forge.json', {'variants': {'facing=' + f: {'model': 'slayercraft:block/swordsmith_forge', 'y': y} for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
w(A + 'models/item/swordsmith_forge.json', {'parent': 'slayercraft:block/swordsmith_forge'})
# ---- Epic Fight: the katana uses its uchigatana moveset; a cool white trail on ordinary cuts
w(D + 'capabilities/weapons/nichirin_katana.json', {'type': 'epicfight:uchigatana', 'attributes': {'common': {'armor_negation': 12.0, 'impact': 0.8, 'max_strikes': 2}}})
w(A + 'item_skins/nichirin_katana.json', {'trail': {'color': [196, 226, 250], 'begin_pos': [0.0, 0.0, -0.3], 'end_pos': [0.0, 0.08, -1.30], 'lifetime': 4, 'interpolations': 6, 'texture_path': 'epicfight:textures/particle/swing_trail.png', 'particle_type': 'epicfight:swing_trail'}})
# ---- tags, loot, recipes
w('data/c/tags/entity_type/bosses.json', {'values': ['slayercraft:stray_demon', 'slayercraft:lower_six', *('slayercraft:' + m for m in MOONS)]})   # hides Epic Fight's own bar; ours shows health and stance
w('data/minecraft/tags/block/mineable/pickaxe.json', {'values': ['slayercraft:scarlet_ore', 'slayercraft:deepslate_scarlet_ore', 'slayercraft:swordsmith_forge']})
w('data/minecraft/tags/block/needs_stone_tool.json', {'values': ['slayercraft:scarlet_ore', 'slayercraft:deepslate_scarlet_ore']})
w('data/minecraft/tags/item/swords.json', {'values': ['slayercraft:nichirin_katana']})
w('data/minecraft/tags/damage_type/bypasses_armor.json', {'values': ['slayercraft:sunlight']}); w('data/minecraft/tags/damage_type/bypasses_cooldown.json', {'values': ['slayercraft:nichirin']})
w('data/minecraft/tags/damage_type/no_knockback.json', {'values': ['slayercraft:nichirin', 'slayercraft:sunlight']})
w(D + 'tags/item/handle_wraps.json', {'values': ['minecraft:string', 'minecraft:leather', '#minecraft:wool']})
w(D + 'damage_type/nichirin.json', {'message_id': 'slayercraft.nichirin', 'scaling': 'never', 'exhaustion': 0.0}); w(D + 'damage_type/sunlight.json', {'message_id': 'slayercraft.sunlight', 'scaling': 'never', 'exhaustion': 0.0, 'effects': 'burning'})
silk = [{'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}]
for o in ('scarlet_ore', 'deepslate_scarlet_ore'):
    w(D + 'loot_table/blocks/%s.json' % o, {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [{'type': 'minecraft:item', 'name': 'slayercraft:' + o, 'conditions': silk},
      {'type': 'minecraft:item', 'name': 'slayercraft:raw_scarlet_iron', 'functions': [{'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'}, {'function': 'minecraft:explosion_decay'}]}]}]}]})
w(D + 'loot_table/blocks/swordsmith_forge.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'slayercraft:swordsmith_forge'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
def drop(item, a, b, chance=1.0): return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:' + item, 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b}}]}], **({'conditions': [{'condition': 'minecraft:random_chance', 'chance': chance}]} if chance < 1 else {})}
# demons carry what the mobs they replaced used to drop, so nothing in the game becomes unobtainable
w(D + 'loot_table/entities/stray_demon.json', {'type': 'minecraft:entity', 'pools': [drop('bone', 0, 2), drop('string', 0, 2), drop('gunpowder', 1, 2, .35), drop('slime_ball', 1, 2, .12), drop('ender_pearl', 1, 1, .06)]})
w(D + 'loot_table/entities/lower_six.json', {'type': 'minecraft:entity', 'pools': [drop('bone', 2, 5), drop('string', 4, 9), drop('ender_pearl', 1, 2)]})
for _i, _m in enumerate(MOONS): w(D + 'loot_table/entities/%s.json' % _m, {'type': 'minecraft:entity', 'pools': [drop('bone', 3, 6), drop('ender_pearl', 1, 3), drop('diamond', 1 + _i // 2, 2 + _i)]})
def smelt(kind, src, t): w(D + 'recipe/scarlet_ingot_%s_%s.json' % (kind, src), {'type': 'minecraft:' + kind, 'category': 'misc', 'group': 'scarlet_ingot', 'ingredient': {'item': 'slayercraft:' + src}, 'result': {'id': 'slayercraft:scarlet_ingot'}, 'experience': 0.8, 'cookingtime': t})
for s in ('raw_scarlet_iron', 'scarlet_ore', 'deepslate_scarlet_ore'): smelt('smelting', s, 200); smelt('blasting', s, 100)
w(D + 'recipe/swordsmith_forge.json', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['III', 'CKC', 'CCC'], 'key': {'I': {'item': 'minecraft:iron_ingot'}, 'C': {'tag': 'minecraft:stone_crafting_materials'}, 'K': {'tag': 'minecraft:coals'}}, 'result': {'id': 'slayercraft:swordsmith_forge', 'count': 1}})
def adv(name, items): w(D + 'advancement/recipes/%s.json' % name, {'parent': 'minecraft:recipes/root', 'criteria': {'has': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': i} for i in items]}}, 'known': {'trigger': 'minecraft:recipe_unlocked', 'conditions': {'recipe': 'slayercraft:' + name}}}, 'requirements': [['has', 'known']], 'rewards': {'recipes': ['slayercraft:' + name]}})
adv('swordsmith_forge', ['minecraft:iron_ingot'])
# ---- ore: plentiful near the sun, rarer below
targets = [{'target': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:stone_ore_replaceables'}, 'state': {'Name': 'slayercraft:scarlet_ore'}}, {'target': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:deepslate_ore_replaceables'}, 'state': {'Name': 'slayercraft:deepslate_scarlet_ore'}}]
w(D + 'worldgen/configured_feature/scarlet_ore.json', {'type': 'minecraft:ore', 'config': {'size': 6, 'discard_chance_on_air_exposure': 0.0, 'targets': targets}})
def placed(n, count, h): w(D + 'worldgen/placed_feature/%s.json' % n, {'feature': 'slayercraft:scarlet_ore', 'placement': [{'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'}, {'type': 'minecraft:height_range', 'height': h}, {'type': 'minecraft:biome'}]})
placed('scarlet_ore_peaks', 14, {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': 84}, 'max_inclusive': {'absolute': 256}}); placed('scarlet_ore_low', 6, {'type': 'minecraft:trapezoid', 'min_inclusive': {'absolute': 0}, 'max_inclusive': {'absolute': 100}})
w(D + 'neoforge/biome_modifier/scarlet_ore.json', {'type': 'neoforge:add_features', 'biomes': '#minecraft:is_overworld', 'features': ['slayercraft:scarlet_ore_peaks', 'slayercraft:scarlet_ore_low'], 'step': 'underground_ores'})
GONE = 'zombie zombie_villager husk drowned skeleton stray bogged creeper spider cave_spider enderman witch slime silverfish phantom pillager'.split()
w(D + 'neoforge/biome_modifier/no_vanilla_hostiles.json', {'type': 'neoforge:remove_spawns', 'biomes': '#minecraft:is_overworld', 'entity_types': ['minecraft:' + g for g in GONE]})
w(D + 'neoforge/biome_modifier/demons.json', {'type': 'neoforge:add_spawns', 'biomes': '#slayercraft:demon_country', 'spawners': {'type': 'slayercraft:stray_demon', 'weight': 100, 'minCount': 1, 'maxCount': 2}})
w(D + 'tags/worldgen/biome/demon_country.json', {'values': ['#minecraft:is_overworld']}); w(D + 'neoforge/biome_modifier/quiet_fields.json', {'type': 'neoforge:none'})
# ---- thatch
w(A + 'blockstates/thatch.json', {'variants': {'': {'model': 'slayercraft:block/thatch'}}}); w(A + 'models/item/thatch.json', {'parent': 'slayercraft:block/thatch'})
w(A + 'models/block/thatch.json', {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'top': 'slayercraft:block/thatch_top', 'bottom': 'slayercraft:block/thatch_end', 'side': 'slayercraft:block/thatch'}})
w(D + 'loot_table/blocks/thatch.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'slayercraft:thatch'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
w('data/minecraft/tags/block/mineable/hoe.json', {'values': ['slayercraft:thatch']})
w(D + 'recipe/thatch.json', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['WSW', 'WSW', 'WSW'], 'key': {'S': {'item': 'minecraft:stick'}, 'W': {'item': 'minecraft:wheat'}}, 'result': {'id': 'slayercraft:thatch', 'count': 8}})
# ---- paper screens
P = 'slayercraft:block/shoji_'; sides = [('north', None), ('east', 90), ('south', None), ('west', 90)]
for part in ('post', 'side', 'side_alt', 'noside', 'noside_alt'):
    w(A + 'models/block/shoji_%s.json' % part, {'parent': 'minecraft:block/template_glass_pane_' + part, 'textures': {'pane': 'slayercraft:block/shoji', 'edge': 'slayercraft:block/shoji_edge', 'particle': 'slayercraft:block/shoji'}})
mp = [{'apply': {'model': P + 'post'}}]
for d, m, y in (('north', 'side', 0), ('east', 'side', 90), ('south', 'side_alt', 0), ('west', 'side_alt', 90)): mp.append({'when': {d: 'true'}, 'apply': {'model': P + m, **({'y': y} if y else {})}})
for d, m, y in (('north', 'noside', 0), ('east', 'noside_alt', 0), ('south', 'noside_alt', 90), ('west', 'noside', 270)): mp.append({'when': {d: 'false'}, 'apply': {'model': P + m, **({'y': y} if y else {})}})
w(A + 'blockstates/shoji.json', {'multipart': mp}); w(A + 'models/item/shoji.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'slayercraft:block/shoji'}})
w(D + 'loot_table/blocks/shoji.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'slayercraft:shoji'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
w('data/minecraft/tags/block/mineable/axe.json', {'values': ['slayercraft:shoji', 'slayercraft:meditation_mat']})
w(D + 'recipe/shoji.json', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['SPS', 'SPS'], 'key': {'S': {'item': 'minecraft:stick'}, 'P': {'item': 'minecraft:paper'}}, 'result': {'id': 'slayercraft:shoji', 'count': 8}})
# ---- language
form = lambda n, o, t, d: {'form.slayercraft.water_%d' % n: t}
L = {'block.slayercraft.shoji': 'Paper Screen', 'block.slayercraft.thatch': 'Thatch', 'itemGroup.slayercraft': 'Slayer Craft', 'item.slayercraft.nichirin_katana': 'Nichirin Katana', 'item.slayercraft.nichirin_katana.forged': '%s forging (+%s%% damage)', 'item.slayercraft.nichirin_katana.neck': "Cuts a demon's neck once its stance is broken",
     'item.slayercraft.grade.flawless': 'Flawless', 'item.slayercraft.grade.fine': 'Fine', 'item.slayercraft.grade.sound': 'Sound', 'item.slayercraft.grade.rough': 'Rough', 'item.slayercraft.nichirin_saya': 'Scabbard', 'item.slayercraft.hot_blade': 'Unfinished Blade',
     'item.slayercraft.raw_scarlet_iron': 'Raw Scarlet Iron', 'item.slayercraft.scarlet_ingot': 'Scarlet Iron Ingot', 'item.slayercraft.stray_demon_spawn_egg': 'Demon Spawn Egg', 'item.slayercraft.water_teacher_spawn_egg': 'Water Teacher Spawn Egg',
     'block.slayercraft.scarlet_ore': 'Scarlet Iron Ore', 'block.slayercraft.deepslate_scarlet_ore': 'Deepslate Scarlet Iron Ore', 'block.slayercraft.swordsmith_forge': "Swordsmith's Forge",
     'entity.slayercraft.stray_demon': 'Demon', 'entity.slayercraft.stray_demon.stray': 'Stray Demon', 'entity.slayercraft.stray_demon.brute': 'Brute', 'entity.slayercraft.stray_demon.stalker': 'Stalker', 'entity.slayercraft.stray_demon.howler': 'Howler', 'entity.slayercraft.water_teacher': 'Water Teacher', 'entity.slayercraft.mist_teacher': 'Mist Teacher', 'entity.slayercraft.flame_teacher': 'Flame Teacher', 'death.attack.slayercraft.nichirin': '%1$s was cut down', 'death.attack.slayercraft.nichirin.player': '%1$s was cut down by %2$s', 'death.attack.slayercraft.sunlight': '%1$s met the sun', 'death.attack.slayercraft.sunlight.player': '%1$s met the sun',
     'key.categories.slayercraft': 'Slayer Craft', 'key.slayercraft.cast': 'Breathe the Chosen Form', 'key.slayercraft.stance': 'Show All Forms (Hold)', 'key.slayercraft.carry': 'Carry on Hip or Back', 'key.slayercraft.style': 'Change Breathing',
     **form(1, 'First Form', 'Water Surface Slash', 'One wide, level cut.'), **form(2, 'Second Form', 'Water Wheel', 'Leap, turn over, and cut the whole way round.'), **form(3, 'Third Form', 'Flowing Dance', 'Five joined cuts, steered as you move.'),
     **form(4, 'Fourth Form', 'Striking Tide', 'Three heavy cuts that break a stance.'), **form(5, 'Fifth Form', 'Blessed Rain After the Drought', 'A gentle cut. Ending a demon with it restores you.'),
     'task.slayercraft.none': 'Speak with the teacher', 'task.slayercraft.form_hits': 'Strike demons with a form', 'task.slayercraft.vanish': 'Make demons lose you in mist', 'task.slayercraft.burn': 'Set demons alight', 'task.slayercraft.ambush': 'Cut demons that cannot see you', 'task.slayercraft.deflect': 'Clash with or deflect claws', 'task.slayercraft.slay': "Cut demons' necks", 'task.slayercraft.break': "Break demons' stances",
     'objective.slayercraft.forge': 'Forge a Nichirin katana', 'objective.slayercraft.forge.hint': "Craft a Swordsmith's Forge. Mine scarlet iron, richest on high ground.", 'objective.slayercraft.hunt': 'Cut the neck of a demon', 'objective.slayercraft.hunt.hint': 'They come out at night. Break its stance, then strike.',
     'objective.slayercraft.seek': 'Find a teacher', 'objective.slayercraft.seek.hint': 'One lives in every village, and teaches one breathing.', 'objective.slayercraft.distance': '%s blocks', 'objective.slayercraft.other': 'Find the teacher of %s', 'objective.slayercraft.learn': 'Learn to breathe', 'objective.slayercraft.learn.hint': 'Speak with the teacher.', 'objective.slayercraft.return': 'Return to the teacher', 'objective.slayercraft.count': '%s: %s of %s',
     'title.slayercraft.katana': 'Nichirin Katana', 'title.slayercraft.katana.sub': 'Now a demon can die by your hand', 'title.slayercraft.slayer': 'Demon Slayer', 'title.slayercraft.slayer.sub': 'Find a teacher and learn to breathe',
     'message.slayercraft.slayer': 'You tire slowly and heal fast now. Right-click guards, Left Alt rolls.', 'message.slayercraft.village': 'A village %s blocks from here has a teacher of %s.', 'message.slayercraft.no_teacher': 'No village nearby teaches %s. Travel, and ask again.', 'message.slayercraft.no_village': 'No village lies nearby. Travel, and look again.', 'message.slayercraft.regenerates': 'It will rise again. Only a Nichirin blade can end it.', 'message.slayercraft.forge.ingots': 'Needs %s more scarlet iron ingots', 'message.slayercraft.forge.string': 'The handle needs a wrap: string, leather or wool',
     'hud.slayercraft.keys': '%s to breathe, hold %s for all', 'hud.slayercraft.hidden': 'Hidden in the mist', 'hud.slayercraft.other': '%s: change to %s', 'hud.slayercraft.no_breath': 'Not enough breath', 'hud.slayercraft.cut': 'Cut the neck', 'hud.slayercraft.dodge': 'Dodge', 'hud.slayercraft.clash': 'Press %s', 'hud.slayercraft.clash_won': 'You press through',
     'hud.slayercraft.forge.ingots': 'Scarlet iron: %s of %s', 'hud.slayercraft.forge.heat': 'The iron is heating', 'hud.slayercraft.forge.hammer': 'Blow %s of %s: press %s on the bright mark', 'hud.slayercraft.forge.quench': 'Quenching', 'hud.slayercraft.forge.wrap': 'Wrap the handle: string, leather or wool', 'hud.slayercraft.forge.grade0': 'Off the mark', 'hud.slayercraft.forge.grade1': 'Good', 'hud.slayercraft.forge.grade2': 'Perfect',
     'teacher.slayercraft.learn': 'Teach me %s', 'teacher.slayercraft.show': 'Show me %s', 'teacher.slayercraft.leave': 'Leave', 'teacher.slayercraft.ask': '%s?',
     'teacher.slayercraft.water.forge': 'You smell of the road, not of steel. Forge a Nichirin katana, and then we will have something to talk about.', 'teacher.slayercraft.water.hunt': 'A new blade, and it has never been tested. Cut the neck of one demon. If you live, come back.',
     'teacher.slayercraft.water.meet': 'So you killed one, %s. I heard it scream from here. You swing with your arms. Water does not swing, it moves. Stand there and watch my feet.',
     'teacher.slayercraft.water.ready1': 'Stand there and watch my feet.', 'teacher.slayercraft.water.ready2': 'Your cut is level now. The next one is not. You will leave the ground and turn over once. Do not close your eyes.',
     'teacher.slayercraft.water.ready3': 'You have met their claws and kept your feet. Now learn not to stop. Five cuts, one movement. Look where you want to go.', 'teacher.slayercraft.water.ready4': 'Five more villagers will sleep tonight. This form is not graceful. It is a tide, and it does not ask permission.',
     'teacher.slayercraft.water.ready5': 'The last one I can teach you has no anger in it. Every demon was a person. When one kneels in front of you, let it feel rain instead of steel.',
     'teacher.slayercraft.water.practice1': 'Come closer. We have not begun.', 'teacher.slayercraft.water.practice2': 'You know the shape of the First Form. Now use it on something that moves.', 'teacher.slayercraft.water.practice3': 'You are still afraid of their claws. Meet them. Strike as they strike, or turn them aside at the last moment.',
     'teacher.slayercraft.water.practice4': 'The dance is pretty. The village is still not safe. Go out at night.', 'teacher.slayercraft.water.practice5': 'Stop hacking at them. Take away their balance first and the rest is easy.',
     'teacher.slayercraft.water.master': 'I have nothing left to teach you, %s. Come by anyway. I will show you any of them again.'}
L['teacher.slayercraft.water.meet_other'] = 'Someone taught you to breathe already. Good lungs, wrong rhythm. Forget it for an hour and stand here. You will not lose it.'
L.update({'style.slayercraft.water': 'Water Breathing', 'style.slayercraft.mist': 'Mist Breathing', 'style.slayercraft.flame': 'Flame Breathing'})
L.update({'form.slayercraft.ordinal%d' % (i + 1): o + ' Form' for i, o in enumerate(('First', 'Second', 'Third', 'Fourth', 'Fifth', 'Sixth', 'Seventh', 'Eighth', 'Ninth'))})
L.update({'form.slayercraft.flame_%d' % (i + 1): t for i, t in enumerate(('Unknowing Fire', 'Rising Scorching Sun', 'Blazing Universe', 'Blooming Flame Undulation', 'Flame Tiger', 'Rengoku'))})
L.update({'form.slayercraft.mist_%d' % (i + 1): t for i, t in enumerate(('Low Clouds, Distant Haze', 'Eight-Layered Mist', 'Scattering Mist Splash', 'Shifting Flow Slash', 'Sea of Clouds and Haze', 'Lunar Dispersing Mist', 'Obscuring Clouds'))})
L.update({'teacher.slayercraft.mist.' + k: v for k, v in {
    'forge': 'You came all this way without a sword. Go and forge one. The fog will still be here.', 'hunt': 'That blade is clean. Go out tonight and change that. Then I will believe you.',
    'meet': 'You walked straight up to me, %s. A demon would have heard you from the ridge. Mist makes no sound and has no edges. Watch. If you can.',
    'meet_other': 'You breathe like a river. Everything can hear you coming. Put that down for a while and I will show you how to be nowhere.',
    'ready1': 'Watch. If you can.', 'ready2': 'One thrust is easy to remember. So give them eight things to remember, all at once.', 'ready3': 'Good. They looked right at you and saw nothing. Now take everything they throw and send it back as fog.',
    'ready4': 'You stood close to their claws and did not blink. Then go closer. Go under. Be behind them before they finish turning.', 'ready5': 'They never knew where it came from. Now do that to a whole field. Run, and let the sea follow you.',
    'ready6': 'You have thinned them out. The moon does not fight the lake, it only lands on it. Jump, and look down.', 'ready7': 'This one I made myself, on a bad night. Be slow while they look at you. Be gone when they strike. Nobody has taught it to you, understand? You saw some fog.',
    'practice1': 'Come closer. We have not begun.', 'practice2': 'A thrust is only a thrust until something bleeds. Go and use it.', 'practice3': 'Every cut you make leaves some fog behind. Step back into it and stand still. Let them lose you. Three times, so I know it was not luck.',
    'practice4': 'You hide well. Too well. Stand in front of one and turn its claws aside.', 'practice5': 'Cut one that has lost you. They come apart when they are looking the other way.', 'practice6': 'There are still footprints around this village at dawn. Fewer of them, please.',
    'practice7': 'Break their balance first. The last form is wasted on something that can still stand.', 'master': 'I have nothing else, %s. Sit if you like. You are easier to talk to now that I cannot see you.'}.items()})
L.update({'teacher.slayercraft.flame.' + k: v for k, v in {
    'forge': 'Ha! Empty hands! Go and hit some iron until it is a sword. Then we talk.', 'hunt': 'Good steel. Cold steel. Warm it up on one of those things tonight.',
    'meet': '%s! You killed one! I pulled people out of burning houses for thirty years, and do you know what I learned? You do not walk into a fire a little. Feet wide. Watch.',
    'meet_other': 'You have been taught already. Good! Now stop being so polite with it. Feet wide. One cut, and you mean it.',
    'ready1': 'Feet wide. Watch.', 'ready2': 'You hit things now! From the front, straight across, very good. Now from below. Start so low your knuckles are dirty.', 'ready3': 'I could see them burning from the wall. So: you know up. This one is down. Put the whole sky behind it.',
    'ready4': 'You break them. Fine. But a fire crew that only goes forward loses people. This one is for whoever is standing behind you.', 'ready5': 'You stood there and let it hit your sword instead of you. That is most of it. The rest is a tiger. You will see.',
    'ready6': 'There were nine. I know five, and the last. Nobody can tell me the three between. The last one takes everything you have, so only use it when that is a fair price.',
    'practice1': 'Come closer. We have not begun.', 'practice2': 'You have one good cut. Go and spend it. Eight times.', 'practice3': 'Fire is supposed to spread. Set some of them alight, then come and tell me about it.', 'practice4': 'Do not chip at them like firewood. Knock them off their feet.',
    'practice5': 'Stop dodging! Once in a while, stand still and turn the claws away.', 'practice6': 'The last one is not for practice. Go and clear the road at night, and come back with all your fingers.',
    'master': 'That is all of it, %s. All I have, anyway. If you ever find out what the other three were, you come and tell me first.'}.items()})
L.update({'entity.slayercraft.lower_six': 'Rokuhara, Lower Six', 'entity.slayercraft.stray_demon.lower_six': 'Rokuhara, Lower Six', 'item.slayercraft.lower_six_spawn_egg': 'Lower Six Spawn Egg', 'key.slayercraft.crow': 'Call Your Crow', 'key.slayercraft.sense': "Slayer's Sense",
    'crow.slayercraft.name': 'Your Crow', 'crow.slayercraft.take': 'Accept', 'crow.slayercraft.sealed': 'Sealed', 'crow.slayercraft.drop': 'Give it up',
    'crow.slayercraft.hunt': '%s demons, somewhere out there. They only come out at night. Pays in scarlet iron.', 'crow.slayercraft.six': 'Six arms, and hands under the ground. Go at night. Bring a friend.', 'crow.slayercraft.six.sealed': 'Learn every form of one breathing first. Any breathing.',
    'crow.slayercraft.line.early': 'CAW! You cannot even breathe yet. Find a teacher, learn one form, then call me again.', 'crow.slayercraft.line.first': 'CAW! There is work. Pick some.', 'crow.slayercraft.line.again': 'CAW! Still alive? Good. There is always more.',
    'crow.slayercraft.line.ready_six': 'CAW! You know every form. This one is bad.', 'crow.slayercraft.line.busy.hunt': 'CAW! You have a job already! Follow me. I know the way, you do not.', 'crow.slayercraft.line.busy.lower_six': 'CAW! He is praying out there. Do not stand still when the ground turns red. Cut the neck, and when that does not work, cut it again.',
    'crow.slayercraft.say.not_here': 'CAW! Not down here. Call me under a sky.', 'crow.slayercraft.say.no_word': 'CAW! Nothing but water out there. Try somewhere else.', 'crow.slayercraft.say.wait': 'CAW! This is the place. Wait for night.', 'crow.slayercraft.say.here': 'CAW! They are here!', 'crow.slayercraft.say.six': 'CAW! CAW! Word about a Lower Moon. Call me.',
    'mission.slayercraft.hunt': 'Night Hunt', 'mission.slayercraft.lower_six': 'Lower Six', 'mission.slayercraft.left': 'Demons left: %s', 'mission.slayercraft.lower_six.fight': 'Reach the neck %s times', 'mission.slayercraft.night': 'Wait for night', 'mission.slayercraft.elsewhere': 'Back in the overworld', 'mark.slayercraft.teacher': 'Teacher',
    'hud.slayercraft.crow': 'Your crow has a letter: %s', 'message.slayercraft.six_flees': 'It goes to ground before the sun. It will be back at nightfall.',
    'title.slayercraft.six': 'Rokuhara', 'title.slayercraft.six.sub': 'Lower Six', 'title.slayercraft.six_slain': 'Lower Six has fallen', 'title.slayercraft.six_slain.first': 'You breathe deeper now', 'title.slayercraft.six_slain.sub': 'Again', 'title.slayercraft.hunt_done': 'The night is quiet', 'title.slayercraft.hunt_done.sub': 'Your crow has something for you'})
MOON_ = {'five': ('Ayatori', 'Lower Five', 'Threads you cannot see until they are tight. She weaves with people. Bring a sharp edge.', 'she'), 'four': ('Hanamari', 'Lower Four', 'He wants to play ball. The balls come back. Turn them with your blade.', 'he'),
    'three': ('Yamuki', 'Lower Three', 'He points, and you go there. Do not stand near walls.', 'he'), 'two': ('Tsuzumaro', 'Lower Two', 'Drums. When the drum speaks the ground is torn, or the sky moves. Keep your feet.', 'he'), 'one': ('Utatane', 'Lower One', 'Do not listen to her. If you fall asleep, fight it. The strongest of the Lower Moons.', 'she')}
for _k, (_n, _t, _w, _p) in MOON_.items():
    L.update({'entity.slayercraft.lower_' + _k: _n + ', ' + _t, 'entity.slayercraft.stray_demon.lower_' + _k: _n + ', ' + _t, 'item.slayercraft.lower_%s_spawn_egg' % _k: _t + ' Spawn Egg', 'mission.slayercraft.lower_' + _k: _t, 'crow.slayercraft.lower_' + _k: _w,
              'title.slayercraft.lower_' + _k: _n, 'title.slayercraft.lower_%s.sub' % _k: _t, 'title.slayercraft.lower_%s_slain' % _k: _t + ' has fallen'})
for _k, (_n, _t, _w) in {'six': ('Obigiri', 'Upper Six', 'Sashes that cut like steel. When she falls, he wakes up, and his sickles come back to you.'), 'five': ('Tsubonushi', 'Upper Five', 'It moves from jar to jar. If the water closes round you, fight it.'), 'four': ('Kidoma', 'Upper Four', 'Four masks: spear, lightning, wind, and a scream. Then the forest.'),
        'three': ('Kobushi', 'Upper Three', 'It has no weapon. Do not try to run from it.'), 'two': ('Hisame', 'Upper Two', 'Ice. Do not breathe near her for long. That is not a joke.'), 'one': ('Mikazuki', 'Upper One', 'He was one of us. Moon Breathing. I do not want to tell you to go.')}.items():
    L.update({'entity.slayercraft.upper_' + _k: _n + ', ' + _t, 'entity.slayercraft.stray_demon.upper_' + _k: _n + ', ' + _t, 'item.slayercraft.upper_%s_spawn_egg' % _k: _t + ' Spawn Egg', 'mission.slayercraft.upper_' + _k: _t, 'crow.slayercraft.upper_' + _k: _w,
              'title.slayercraft.upper_' + _k: _n, 'title.slayercraft.upper_%s.sub' % _k: _t, 'title.slayercraft.upper_%s_slain' % _k: _t + ' has fallen'})
w('data/slayercraft/skill_parameters/slayer_roll.json', {'consumption': 2.5})
L.update({'skill.slayercraft.slayer_roll': 'Slayer Roll', 'skill.slayercraft.slayer_roll.tooltip': 'A long, low roll in the direction you are moving. Nothing touches you on the way. Roll through a blow and you get breath back, and your next cut lands harder.'})
L.update({'crow.slayercraft.upper.sealed': 'An Upper Moon. Only a Hashira is sent.', 'hud.slayercraft.drowning': 'The water has you. Press %s to break out'})
L.update({'title.slayercraft.lower_six': 'Rokuhara', 'title.slayercraft.lower_six.sub': 'Lower Six', 'title.slayercraft.lower_six_slain': 'Lower Six has fallen', 'crow.slayercraft.line.busy.moon': 'CAW! One of the Twelve. It fights alone, so nothing else will bother you there. Cutting the neck once will not end it, and it is worse each time.',
    'hud.slayercraft.asleep': 'You are dreaming. Press %s to wake', 'title.slayercraft.rank.swing': 'Common demons fall to one swing'})
L.update({'subtitles.slayercraft.' + k: v for k, v in json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sound/subtitles.json'))).items()})
L.update({'style.slayercraft.thunder': 'Thunder Breathing', 'entity.slayercraft.thunder_teacher': 'Thunder Teacher', 'task.slayercraft.chain': 'Strike again straight out of the First Form', 'task.slayercraft.arc': 'Make lightning leap between demons',
    'hud.slayercraft.chain': 'Hold %s: again (%s of %s)'})
L.update({'form.slayercraft.thunder_%d' % (i + 1): t for i, t in enumerate(('Thunderclap and Flash', 'Rice Spirit', 'Thunder Swarm', 'Distant Thunder', 'Heat Lightning', 'Rumble and Flash'))})
L.update({'teacher.slayercraft.thunder.' + k: v for k, v in {
    'forge': 'No sword? Then you are early. I am never early, I am on time. Go and forge one, quickly.', 'hunt': 'A sword that has not cut anything is luggage. One demon, tonight. Run back and tell me.',
    'meet': 'You took your time, %s. I carried letters over that pass for forty years, and nobody ever saw me go by. They heard me, after. Crouch. Blade in. Breathe until it hurts. Now watch, because it is already over.',
    'meet_other': 'Another breathing first, and now you want this one? Fine. That one teaches you to stand. This one teaches you to have left.',
    'ready1': 'Crouch. Blade in. Watch, because it is already over.', 'ready2': 'Good, you do not stop to admire it any more. Now stand still for once. Five cuts, and your feet do not move.',
    'ready3': 'Five is a start. Now pick one of them and go round it until it does not know where the front is.', 'ready4': 'You let them get very close. Brave, or slow, I cannot tell. Here is one for when they are too far to run to.',
    'ready5': 'You have seen it jump by itself now. It wants to go somewhere. Give it a way up.', 'ready6': 'The last one. You kneel, you collect all of it, and then you let the whole mountain hear you. Not indoors.',
    'practice1': 'Come closer. We have not begun.', 'practice2': 'Once is a letter. I want the whole bag delivered. Hold the breath and go again, straight out of the first one.', 'practice3': 'Quick is no use if it hits air. Go and land some of them.',
    'practice4': 'You are fast, and you still duck. Stand there and turn their claws aside.', 'practice5': 'Find two of them standing close together. Cut one. Watch the other.', 'practice6': 'There are demons on my old road. I would like it to be a road again.',
    'master': 'That is the lot, %s. My knees are glad. If you hear thunder on a clear day, wave.'}.items()})
RANKS = 'Mizunoto Mizunoe Kanoto Kanoe Tsuchinoto Tsuchinoe Hinoto Hinoe Kinoto Kinoe Hashira'.split()
L.update({'rank.slayercraft.' + r.lower(): r for r in RANKS})
L.update({'rank.slayercraft.next': '%s of %s merit to %s', 'rank.slayercraft.top': 'There is no higher rank', 'rank.slayercraft.gate': 'Master a breathing and cut down a Lower Moon', 'title.slayercraft.rank': 'You have risen in rank', 'title.slayercraft.rank.heart': 'You hit harder, and you can take more', 'title.slayercraft.rank.hashira': 'Pillar of %s',
    'message.slayercraft.hashira': '%s has become a Hashira of %s.', 'focus.slayercraft': 'Total Concentration', 'focus.slayercraft.level': 'Total Concentration %s of 5',
    'title.slayercraft.focus.1': 'Your breath grows as the fight goes on', 'title.slayercraft.focus.2': 'Deeper', 'title.slayercraft.focus.3': 'It no longer stops while you cut', 'title.slayercraft.focus.4': 'Deeper still', 'title.slayercraft.focus.5': 'Constant. Fighting tires you no more than resting'})
L.update({'style.slayercraft.insect': 'Insect Breathing', 'entity.slayercraft.insect_teacher': 'Insect Teacher', 'task.slayercraft.poison': 'Poison a demon that has none in it', 'task.slayercraft.wilt': 'Let the poison finish a demon', 'hud.slayercraft.sting': 'Sting it, or cut the neck'})
L.update({'form.slayercraft.dance%d' % (i + 1): 'Dance of the ' + d for i, d in enumerate(('Butterfly', 'Bee Sting', 'Dragonfly', 'Centipede'))})
L.update({'form.slayercraft.insect_%d' % (i + 1): t for i, t in enumerate(('Caprice', 'True Flutter', 'Compound Eye Hexagon', 'Hundred-Legged Zigzag'))})
L.update({'teacher.slayercraft.insect.' + k: v for k, v in {
    'forge': 'Mind the hives, please. No sword? Then you are only a visitor. Forge one and come back. Walk slowly on your way out.', 'hunt': 'That blade has never been used. I can tell, the bees are not interested. Take one demon, tonight.',
    'meet': 'You killed one, %s, by cutting. Good. I cannot. My wrists went years ago, so I had to think of something else. A bee weighs nothing at all, and nobody argues with a bee. Watch the point, never the edge.',
    'meet_other': 'Someone taught you to cut. Keep it, it is useful. I will teach you to need less. Watch the point, never the edge.',
    'ready1': 'Watch the point, never the edge.', 'ready2': 'You have seen it now, that color under the skin. That is wisteria, and I brew it myself. Five small ones are pretty. This is one, and you go with it.',
    'ready3': 'Your hand has stopped shaking. A dragonfly sees six of everything and misses none of them. Six corners. Do not breathe in the middle.', 'ready4': 'They lie down so quietly, do they not? The last one is not quiet. It runs along the ground and it never goes where it is looking.',
    'practice1': 'Come closer. We have not begun.', 'practice2': 'Go and put some poison in them. A new one every time, so you learn how it starts.', 'practice3': 'More stings. A swarm is only patience, and a great many stings.',
    'practice4': 'Now do not cut. Sting it, step back, and wait. Four doses are enough, once it is down to its last heart. Be polite about it. It was somebody.',
    'master': 'That is every dance I have, %s. Take some honey. And if you are stung, scrape, never pinch.'}.items()})
# ---- dojo compasses: a dial with the sign of its breathing, and a needle in 32 steps
DYES = {'water': 'blue', 'mist': 'light_gray', 'flame': 'orange', 'thunder': 'yellow', 'insect': 'purple', 'serpent': 'green'}
for st, dye in DYES.items():
    n = st + '_dojo_compass'; I = 'slayercraft:item/dojo/'
    for i in range(32): w(A + 'models/item/dojo/%s_%02d.json' % (st, i), {'parent': 'minecraft:item/generated', 'textures': {'layer0': I + st, 'layer1': I + 'needle_%02d' % i}})
    w(A + 'models/item/%s.json' % n, {'parent': 'slayercraft:item/dojo/%s_16' % st, 'overrides': [{'predicate': {'minecraft:angle': 0.0 if i == 0 else (i - .5) / 32}, 'model': 'slayercraft:item/dojo/%s_%02d' % (st, (16 + i) % 32)} for i in range(33)]})
    w(D + 'recipe/%s.json' % n, {'type': 'minecraft:crafting_shapeless', 'category': 'equipment', 'group': 'dojo_compass', 'ingredients': [{'item': 'minecraft:compass'}, {'item': 'slayercraft:scarlet_ingot'}, {'item': 'minecraft:%s_dye' % dye}], 'result': {'id': 'slayercraft:' + n, 'count': 1}})
    adv(n, ['minecraft:compass'])
    L['item.slayercraft.' + n] = st.capitalize() + ' Dojo Compass'
# ---- things to train with
w(D + 'loot_table/blocks/meditation_mat.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'slayercraft:meditation_mat'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
w(D + 'recipe/meditation_mat.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['L', 'W'], 'key': {'L': {'tag': 'minecraft:wool'}, 'W': {'item': 'minecraft:wheat'}}, 'result': {'id': 'slayercraft:meditation_mat', 'count': 1}})
w(D + 'recipe/training_gourd.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': 'minecraft:pumpkin'}, {'item': 'minecraft:string'}], 'result': {'id': 'slayercraft:training_gourd', 'count': 1}})
w(D + 'recipe/training_boulder.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['CCC', 'SSS', 'CCC'], 'key': {'C': {'tag': 'minecraft:stone_crafting_materials'}, 'S': {'item': 'minecraft:string'}}, 'result': {'id': 'slayercraft:training_boulder', 'count': 1}})
adv('meditation_mat', ['minecraft:wheat']); adv('training_gourd', ['minecraft:pumpkin']); adv('training_boulder', ['minecraft:string'])
L.update({'block.slayercraft.meditation_mat': 'Meditation Mat', 'item.slayercraft.training_gourd': 'Training Gourd', 'item.slayercraft.training_gourd.big': 'Large Training Gourd', 'item.slayercraft.training_gourd.great': 'Giant Training Gourd', 'item.slayercraft.training_gourd.tip': 'Use it, then blow until it bursts',
    'item.slayercraft.training_boulder': 'Rope-Bound Boulder', 'item.slayercraft.training_boulder.tip': 'Use a Nichirin katana on it. Sneak and use an empty hand to pick it up.', 'entity.slayercraft.training_boulder': 'Boulder',
    'item.slayercraft.dojo_compass.leads': 'Points to a dojo of %s', 'item.slayercraft.dojo_compass.hold': 'Hold it to find one', 'item.slayercraft.dojo_compass.at': 'Near %s, %s', 'item.slayercraft.dojo_compass.looking': 'The needle is looking for a %s dojo...', 'item.slayercraft.dojo_compass.none': 'No dojo of %s in reach. Travel, and use it again.', 'item.slayercraft.dojo_compass.away': '%s: %s blocks',
    'drill.slayercraft.meditate': 'Meditate', 'drill.slayercraft.gourd': 'Burst a gourd', 'drill.slayercraft.boulder': 'Split a boulder', 'drill.slayercraft.not_yet': 'Become a slayer first', 'drill.slayercraft.fighting': 'Not in the middle of a fight',
    'drill.slayercraft.boulder.later': 'It is already split. Another will be here soon.', 'drill.slayercraft.boulder.blade': 'Hold your Nichirin katana', 'drill.slayercraft.boulder.room': 'Not enough room for it here',
    'drill.slayercraft.done': '%s: %s of %s', 'drill.slayercraft.ready': 'Lesson finished. Return to the teacher.', 'drill.slayercraft.focus': 'Your Total Concentration deepens',
    'hud.slayercraft.drill.in': 'Breathe in: hold %s', 'hud.slayercraft.drill.hold': 'Hold it', 'hud.slayercraft.drill.out': 'Breathe out: let go of %s', 'hud.slayercraft.drill.blow': 'Hold %s to blow. Keep it in the green.', 'hud.slayercraft.drill.choke': 'Too hard! Catch your breath', 'hud.slayercraft.drill.cut': '%s when the rings meet',
    'hud.slayercraft.drill.grade1': 'Good', 'hud.slayercraft.drill.grade2': 'Missed', 'hud.slayercraft.drill.grade3': 'Perfect',
    'entity.slayercraft.stray_demon.lasher': 'Lasher', 'entity.slayercraft.stray_demon.sinker': 'Sinker', 'entity.slayercraft.stray_demon.spitter': 'Spitter', 'entity.slayercraft.stray_demon.gnawer': 'Gnawer', 'entity.slayercraft.stray_demon.bloater': 'Bloater', 'entity.slayercraft.stray_demon.biter': 'Biter'})
# ---- squads and duels
L.update({'key.slayercraft.squad': 'Squad and Duels', 'gamerule.slayerFriendlyFire': 'Slayers can hurt each other outside duels',
    'squad.slayercraft.title': 'Squad', 'squad.slayercraft.at_dojo': 'At a dojo: duels allowed', 'squad.slayercraft.no_dojo': 'Duels only at a dojo', 'squad.slayercraft.dueling': 'In a duel', 'squad.slayercraft.duel': 'Duel', 'squad.slayercraft.invite': 'Invite', 'squad.slayercraft.leave': 'Leave squad', 'squad.slayercraft.close': 'Close',
    'squad.slayercraft.yes': 'Accept', 'squad.slayercraft.no': 'Decline', 'squad.slayercraft.alone': 'Nobody else is here', 'squad.slayercraft.offline': 'Offline', 'squad.slayercraft.elsewhere': 'In another dimension', 'squad.slayercraft.ask.squad': '%s invites you', 'squad.slayercraft.ask.duel': '%s wants to duel',
    'squad.slayercraft.sent': 'You invited %s', 'squad.slayercraft.asked': '%s invites you to a squad', 'squad.slayercraft.joined': '%s joined the squad', 'squad.slayercraft.left': '%s left the squad', 'hud.slayercraft.squad_asked': '%s invites you to a squad: %s', 'hud.slayercraft.duel_asked': '%s wants to duel: %s',
    'duel.slayercraft.sent': 'You challenged %s', 'duel.slayercraft.asked': '%s challenges you', 'duel.slayercraft.refused': '%s declined', 'duel.slayercraft.go': 'Begin', 'duel.slayercraft.against': 'Against %s', 'duel.slayercraft.mended': 'Your health is restored', 'duel.slayercraft.won': 'You won', 'duel.slayercraft.lost': 'You lost', 'duel.slayercraft.draw': 'A draw',
    'duel.slayercraft.word.won': '%s won a duel against %s', 'duel.slayercraft.word.left': '%s won: %s left the duel', 'duel.slayercraft.no.busy': '%s is already in a duel', 'duel.slayercraft.no.far': '%s is too far away', 'duel.slayercraft.no.dojo': 'Duels are only allowed near the teacher of a dojo', 'duel.slayercraft.no.not_now': 'Not now', 'duel.slayercraft.no.pvp': 'This server does not allow fighting between players'})
# ---- choosing a breathing, and teachers on the road
L.update({'switch.slayercraft.title': 'Change breathing', 'switch.slayercraft.pick': 'Choose', 'switch.slayercraft.picked': 'Chosen', 'switch.slayercraft.now': 'In use', 'switch.slayercraft.yes': 'Switch to %s', 'switch.slayercraft.no': 'Keep %s', 'switch.slayercraft.forms': '%s of %s forms', 'switch.slayercraft.lesson': 'lesson %s of %s',
    'switch.slayercraft.hint': 'Every breathing keeps its own progress.', 'switch.slayercraft.keeps': 'Your progress in %s is kept.', 'switch.slayercraft.only_one': 'You know only one breathing', 'hud.slayercraft.other': '%s: change breathing',
    'teacher.slayercraft.learn_switch': 'Learn it, switch to %s', 'teacher.slayercraft.learn_keep': 'Learn it, keep %s', 'teacher.slayercraft.switch': 'Switch to this', 'teacher.slayercraft.others': 'Others?', 'teacher.slayercraft.come': 'Travel with me', 'teacher.slayercraft.stay': 'Stay here', 'teacher.slayercraft.home': 'Go home', 'teacher.slayercraft.gives': '%s gives you: %s',
    'teacher.slayercraft.travel.come': '%s will travel with you', 'teacher.slayercraft.travel.stay': '%s will wait here', 'teacher.slayercraft.travel.home': '%s goes home'})
# ---- Serpent
L.update({'style.slayercraft.serpent': 'Serpent Breathing', 'entity.slayercraft.serpent_teacher': 'Serpent Teacher', 'task.slayercraft.bind': 'Coil a demon until it cannot move', 'hud.slayercraft.bound': 'Bound'})
L.update({'form.slayercraft.serpent_%d' % (i + 1): t for i, t in enumerate(('Winding Serpent Slash', 'Venom Fangs of the Narrow Head', 'Coil Choke', 'Twin-Headed Reptile', 'Slithering Serpent'))})
L.update({'teacher.slayercraft.serpent.' + k: v for k, v in {
    'forge': 'I make rope. You see the river, and the ferry that has not broken loose in thirty years. You have no sword. Those are the facts. Go and change one.', 'hunt': 'Good iron. Stiff, though. Take it to one demon, and find out what it does when the demon is not where you aimed.',
    'meet': 'One dead demon, %s, and you got there in a straight line. I counted your steps. A straight rope holds nothing. It has to go round. Watch my wrist, not the blade.',
    'meet_other': 'You have learned to breathe in a straight line. Most do. Stand here, and I will put a bend in it. Watch my wrist.',
    'ready1': 'Watch my wrist, not the blade.', 'ready2': 'You bend now. Barely. The next one goes round the whole demon and comes in at the neck, from the side it is not looking at.', 'ready3': 'You let them come close, and you gave a little instead of breaking. That is rope. Now go round, and round, and pull.',
    'ready4': 'I saw one of them stand there and not understand its own arms. Good knot. This one has two ends, and both of them bite.', 'ready5': 'The last is not one knot. It is the whole net. Go between them, all of them, and do not stop until you are out the other side.',
    'practice1': 'Come closer. We have not begun.', 'practice2': 'Tie the first knot until your hands do it without you. Ten times, on something that moves.', 'practice3': 'You are pulling too early. Let their claws come, and turn them.',
    'practice4': 'Every cut of yours lays a turn of rope on them now. Four turns, quickly, and they cannot lift an arm. Show me.', 'practice5': 'The ferry runs at night this week, and there are demons on the bank. I would like it to keep running.',
    'master': 'There is no more rope, %s. You are the rope. Do not tell anyone I said that.'}.items()})
# ---- the mark, the king's blood, and the corps in the villages
def nums(k, xs, base=0): L.update({k + str(i + base): x for i, x in enumerate(xs)})
L.update({'style.slayercraft.thorn': 'Blood Demon Art: Thorn', 'style.slayercraft.shadow': 'Blood Demon Art: Shadow', 'form.slayercraft.art': 'Blood Demon Art'})
L.update({'style.slayercraft.dark.' + k: v for k, v in {'water': 'Black Water Breathing', 'mist': 'Ashen Mist Breathing', 'flame': 'Black Flame Breathing', 'thunder': 'Black Thunder Breathing', 'insect': 'Blight Insect Breathing', 'serpent': 'Bone Serpent Breathing'}.items()})
nums('form.slayercraft.thorn_', ('Briar Lash', 'Thorn Furrow', 'Blood Rose', 'Crown of Briars'), 1)
nums('form.slayercraft.shadow_', ('Grasp', 'Understep', 'Hundred Hands', 'Starless Night'), 1)
nums('form.slayercraft.dark.water_', ('Black Surface Slash', 'Drowning Wheel', 'Undertow Dance', 'Sunken Tide', 'Rain That Does Not Stop'), 1)
nums('form.slayercraft.dark.mist_', ('Low Ash, Distant Haze', 'Eightfold Smother', 'Scattering Cinders', 'Shifting Grave Slash', 'Sea of Ash', 'Eclipsed Mist', 'Blinding Pall'), 1)
nums('form.slayercraft.dark.flame_', ('Unknowing Black Fire', 'Setting Sun', 'Burnt Universe', 'Withered Flame Undulation', 'Starving Tiger', 'Purgatory'), 1)
nums('form.slayercraft.dark.thunder_', ('Red Thunderclap', 'Spirit of the Empty Field', 'Carrion Swarm', 'Thunder Below', 'Blood Lightning', 'Rumble Without Rain'), 1)
nums('form.slayercraft.dark.insect_', ('Rotten Caprice', 'Last Flutter', 'Dead Eye Hexagon', 'Hundred-Legged Plague'), 1)
nums('form.slayercraft.dark.serpent_', ('Winding Bone Slash', 'Fangs of the Dead Head', 'Rib Cage Choke', 'Twin-Skulled Reptile', 'Crawling Ossuary'), 1)
nums('item.slayercraft.kings_blood.tip', ('Carried by the six Upper Moons', 'Drink it to become a demon', 'There is no way back'))
L.update({'item.slayercraft.kings_blood': "Demon King's Blood", 'item.slayercraft.swordsman_spawn_egg': 'Demon Slayer Spawn Egg', 'entity.slayercraft.swordsman': 'Demon Slayer', 'entity.slayercraft.swordsman.named': '%s %s',
    'tier.slayercraft.corps': 'Slayer', 'tier.slayercraft.senior': 'Senior Slayer', 'tier.slayercraft.pillar': 'Hashira', 'corps.slayercraft.said': '%s: %s',
    'message.slayercraft.blood': "It left a vial behind. The Demon King's Blood.", 'message.slayercraft.sun': 'The sun is burning you! Get under a roof.',
    'message.slayercraft.demon.dark': 'You heal fast, see in the dark and never go hungry. The sun kills. Demons leave you alone. Your cuts drink blood. Kill slayers to grow, and to take the breathings they know.',
    'message.slayercraft.demon.art': 'You heal fast, see in the dark and never go hungry. The sun kills. Demons leave you alone. Your art needs no sword. Kill slayers to grow and to learn the rest of it.',
    'title.slayercraft.turn': 'The blood takes hold. You are not a slayer any more.', 'title.slayercraft.chosen.sub': 'This is what you are now', 'title.slayercraft.taken': 'Taken from the dead',
    'title.slayercraft.blood.more': 'You grow stronger', 'title.slayercraft.blood.chosen': 'Now take a seat from the Twelve. Call your crow.', 'title.slayercraft.blood.sun': 'The sun cannot touch you',
    'title.slayercraft.prey_done': 'Nobody left', 'title.slayercraft.prey_done.sub': 'You feed well tonight', 'title.slayercraft.seat_kept': 'The seat is yours',
    'mission.slayercraft.prey': 'Slayer Patrol', 'mission.slayercraft.prey_left': 'Slayers left: %s', 'objective.slayercraft.blood': '%s of %s blood to %s', 'objective.slayercraft.seat': 'Take the seat of %s',
    'crow.slayercraft.prey': '%s slayers on patrol, looking for you. Get to them first. Pays in blood.', 'crow.slayercraft.seat': 'Beat whoever sits here, and the seat is yours. At night, and alone.', 'crow.slayercraft.seat.sealed': 'Grow first. Then take the seats in order.',
    'crow.slayercraft.say.prey': 'They have drawn their swords!', 'crow.slayercraft.line.king.early': 'The blood is still working. Wait.', 'crow.slayercraft.line.king.again': 'The king is watching you through me. Hunt.', 'crow.slayercraft.line.king.ready': 'You are strong enough. Take a seat from one of the Twelve.',
    'crow.slayercraft.line.king.prey': 'They are out there. Follow me.', 'crow.slayercraft.line.king.seat': 'It will not give the seat up. Cut the neck, and do it again until it stops getting up.',
    'turn.slayercraft.title': 'What will you become?', 'turn.slayercraft.pick': 'Choose', 'turn.slayercraft.sure': 'Sure? Click again', 'turn.slayercraft.cannot': 'No breathing learned', 'turn.slayercraft.dark': 'Dark Breathing',
    'turn.slayercraft.thorn': 'Art of Thorns', 'turn.slayercraft.shadow': 'Art of Shadows', 'turn.slayercraft.about.none': 'Only for somebody who learned a breathing before he drank.',
    'turn.slayercraft.about.water': 'Every form you know, in black water. Cuts drag them in, slow them, and give you health.', 'turn.slayercraft.about.mist': 'Every form you know, in ash. Cuts rot them, blind them, and give you health.',
    'turn.slayercraft.about.flame': 'Every form you know, in black fire. It keeps burning, and the burning heals you.', 'turn.slayercraft.about.thunder': 'Every form you know, in red lightning. It jumps to three more, and cuts give you health.',
    'turn.slayercraft.about.insect': 'Every form you know, gone rotten. The rot spreads when they die, and cuts give you health.', 'turn.slayercraft.about.serpent': 'Every form you know, in bone. The third cut locks them in place, and cuts give you health.',
    'turn.slayercraft.about.thorn': 'No sword needed. Briars from your arms and out of the ground: a whip, a row of thorns, a flower that bursts, a crown round the whole field.',
    'turn.slayercraft.about.shadow': 'No sword needed. Hands made of shadow: they grab, they beat, they let you step through the ground, and the last one puts out the light.',
    'death.attack.slayercraft.rot': '%1$s rotted away', 'death.attack.slayercraft.rot.player': '%1$s rotted away from a cut by %2$s'})
L.update({'blood.slayercraft.' + k: v for k, v in {'fledgling': 'New Demon', 'prowler': 'Prowler', 'devourer': 'Devourer', 'bloodbound': 'Bloodbound', 'chosen': 'Chosen of the King'}.items()})
L.update({'blood.slayercraft.%s_%s' % (h, n): '%s %s' % (h.capitalize(), n.capitalize()) for h in ('lower', 'upper') for n in ('six', 'five', 'four', 'three', 'two', 'one')})
nums('name.slayercraft.', ('Okabe', 'Shirase', 'Nomura', 'Kuze', 'Hatano', 'Minagawa', 'Tachiki', 'Sonoda', 'Hirose', 'Kitami', 'Morinaga', 'Asakura', 'Fujino', 'Ogata', 'Kurihara', 'Yasuda', 'Mikami', 'Takano', 'Enomoto', 'Sugihara', 'Isobe', 'Wakui', 'Nagase', 'Hoshide'))
nums('corps.slayercraft.hit.', ('Watch where you swing that.', 'Save it for the demons.', 'Again? I felt nothing.', 'If you want to train, go to the dojo.'))
nums('corps.slayercraft.stranger.', ('Stay inside after dark.', 'Want to join us? You need a Nichirin blade first. Ask at the forge.', 'We have this village. Sleep well.'))
nums('corps.slayercraft.pillar.', ('That mark... Hashira! It is an honour.', 'If a Hashira is here, should I be worried?', 'Nothing to report. The village is safe.'))
nums('corps.slayercraft.day.', ('Quiet today. I like quiet.', 'The noodles here are worth the walk.', 'I sleep when the sun is up. Mostly.', 'My blade needs oil. So does yours.', 'The children keep asking to hold my sword. No.', 'The teacher worked me hard this morning.'))
nums('corps.slayercraft.night.', ('Stay close to the lanterns.', 'I smell one. Not close. Not yet.', 'Go for the neck. Always the neck.', 'I take the north side. You take the south.', 'If you hear me shout, come running.', 'Long night. Keep your hand near the hilt.'))
L.update({'teacher.slayercraft.%s.demon' % k: v for k, v in {'water': '%s will not look at you. The lesson is over.', 'mist': '%s sees what you are, and turns away.', 'flame': '%s: I had such hopes for you.', 'thunder': '%s: No. Not you. Go away!', 'insect': '%s smiles, and does not put the needle down.', 'serpent': '%s: I do not teach your kind.'}.items()})
w(A + 'lang/en_us.json', L)
os.remove(R + D + 'neoforge/biome_modifier/quiet_fields.json')
print('data ok')
