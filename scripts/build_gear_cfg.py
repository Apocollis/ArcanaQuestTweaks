"""Fill aqtweaks_gearstats.cfg and aqtweaks_harvest.cfg from the approved stat band plan
(.plans/20261210-2200-metallurgy-stat-bands.md).

usage: python build_gear_cfg.py <config/arcanaquesttweaks dir>
Rewrites the three gear lists; merges harvest entries (existing keys replaced).
"""
import os, sys

W = [3, 8, 6, 3]          # head, chest, legs, feet share of a full set
DUR = [11, 16, 15, 13]    # piece durability / 16 of the chestplate
def split(total, present, mode):
    """Per-slot armor for pieces in `present` (indexes). mode 'worn': total over worn pieces; 'full': total is a full set."""
    if mode == 'full':
        out = [int(total * w / 20) for w in W]
        out[1] += total - sum(out)
        return out
    ws = [W[i] if i in present else 0 for i in range(4)]
    s = sum(ws)
    out = [int(total * w / s) for w in ws]
    out[1 if 1 in present else min(present)] += total - sum(out)
    return out

def fmt(v):
    if v is None: return ''
    return ('%g' % v)

lines_items = {}
gear_tiers = {}   # registry id or material name -> tier, written to Gear Tiers in aqtweaks_client.cfg
def item(i, dur=None, eff=None, dmg=None, spd=None, arm=None, tough=None):
    lines_items[i] = '%s=%s' % (i, ','.join(fmt(x) for x in (dur, eff, dmg, spd, arm, tough)))

def tier_of(chest):
    """Tier whose chestplate durability (MID) is nearest the given one."""
    return min(MID, key=lambda t: abs(MID[t] - chest))

def set_tier(names, tier):
    for n in names:
        gear_tiers[n] = tier

def armor_set(ids, total, tough, chest, mode=None):
    """ids: dict slot_index -> registry id(s) (str or list)."""
    present = sorted(ids)
    if mode is None: mode = 'worn' if len(present) >= 3 else 'full'
    arm = split(total, present, mode)
    for s in present:
        v = ids[s] if isinstance(ids[s], list) else [ids[s]]
        for i in v:
            item(i, dur=round(chest * DUR[s] / 16), arm=arm[s], tough=tough / 4)
            gear_tiers[i] = tier_of(chest)

def four(ns, stem, *suffix):  # helmet chestplate leggings boots
    names = suffix or ('helmet', 'chestplate', 'leggings', 'boots')
    return {i: '%s:%s_%s' % (ns, stem, names[i]) for i in range(4)}

MID = {1: 105, 2: 280, 3: 550, 4: 1125, 5: 1950, 6: 3200, 7: 5300}


# ---------------- tool materials (sword damage / speed for ItemSword only) ----------------
tools = {
 'THAUMIUM': '1200,7.5,7,', 'VOID': '1900,10,9.5,', 'THAUMIUM_ELEMENTAL': ',,9,', 'CVOID': '1900,,9.5,',
 'CULTIST': '1500,,8,', 'PRIMALVOID': '1900,10,,',
 'IRONWOOD': '1200,7.5,7,', 'STEELEAF': '1500,8.5,8,', 'KNIGHTMETAL': '1500,8.5,8,', 'FIERY': '1900,,9,',
 'bone': '1200,7.5,7,', 'octine': '1200,7.5,7,', 'valonite': '2300,9,,',
 'TA_AURORIANSTEEL': ',,8,', 'TA_MOONSTONE': '1200,7.5,,',
 'amber_set': '1900,9,,', 'amber_set_reinforced': '1900,,,', 'unholy': '1900,,,',
 'end_fall': '2300,,11,', 'endfall_pickaxe': '2300,,,',
 'khnumite': '1500,,,',
 'MANASTEEL': ',7.5,7,', 'B_ELEMENTIUM': '1500,8.5,8,', 'TERRASTEEL': ',,9,',
 'cold_iron': '1500,8.5,8,', 'silver': '1200,9,7,',
}
# tier of each tool material (the plan's tier; swords, axes, pickaxes and shovels of that material show it)
tool_tiers = {
 'THAUMIUM': 3, 'VOID': 6, 'THAUMIUM_ELEMENTAL': 5, 'CVOID': 6, 'CULTIST': 4, 'PRIMALVOID': 6,
 'IRONWOOD': 3, 'STEELEAF': 4, 'KNIGHTMETAL': 4, 'FIERY': 5,
 'bone': 3, 'octine': 3, 'valonite': 5, 'TA_AURORIANSTEEL': 4,
 'amber_set': 5, 'amber_set_reinforced': 5, 'unholy': 5, 'end_fall': 6, 'endfall_pickaxe': 6,
 'khnumite': 4, 'MANASTEEL': 3, 'B_ELEMENTIUM': 4, 'TERRASTEEL': 5, 'cold_iron': 4, 'silver': 3,
}
item('thaumcraft:primal_crusher', 1900, 10, 9.5); set_tier(['thaumcraft:primal_crusher'], 6)
item('thebetweenlands:valonite_greataxe', 5000); set_tier(['thebetweenlands:valonite_greataxe'], 5)   # stays an outlier
# End Expansion axes and reinforced swords (damage 9-10 band)
item('ee:amber_axe', 1900, None, 10); set_tier(['ee:amber_axe'], 5)
item('ee:red_axe', None, None, 10); item('ee:red_axe_reinforced', None, None, 10); item('ee:red_sword_reinforced', None, None, 10)

# ---------------- armor materials (full 4-piece sets) ----------------
arm = {
 'THAUMIUM': (18, 4, 550), 'VOID': (22, 16, 3200), 'VOIDCALLER': (17, 8, 3200),
 'arcticarmor': (16, 4, 280), 'ironwood': (18, 4, 550), 'steeleaf': (20, 10, 1125), 'knightly': (20, 10, 1125),
 'yetiarmor': (20, 12, 1125), 'fiery': (21, 12, 1950),
 'syrmorite': (21, 12, 1950), 'valonite': (21, 12, 1950), 'ancient': (23, 16, 2100),
 'slimy_bone': (20, 10, 1125), 'lurker_skin': (20, 10, 1125), 'amphibious': (20, 10, 1125),
 'wanderer': (10, 0, 280), 'mummy': (14, 2, 550),
 'theaurorian:cerulean': (18, 4, 550), 'theaurorian:spectral': (20, 4, 550), 'theaurorian:auroriansteelarmor': (22, 10, 1125),
 'embers:ashen_cloak': (16, 0, 550), 'aw:ingot_aether': (17, 8, 1950),
 'manasteel': (18, 0, 550), 'b_elementium': (20, 10, 1125), 'terrasteel': (21, 12, 1950), 'manaweave': (14, 2, 550),
 'bewitchment:cold_iron': (20, 10, 1125), 'bewitchment:silver': (18, 8.4, 550),
 'ee:amber': (23, 14, 1950), 'ee:endfallarmor': (24, 20, 3200),
}

# ---------------- per-item armor (partial or shared-material sets) ----------------
armor_set({0: 'thaumcraft:fortress_helm', 1: 'thaumcraft:fortress_chest', 2: 'thaumcraft:fortress_legs'}, 21, 12, MID[4])
armor_set({0: 'thaumcraft:void_robe_helm', 1: 'thaumcraft:void_robe_chest', 2: 'thaumcraft:void_robe_legs'}, 16, 8, MID[6])
armor_set({0: 'thaumicwonders:void_fortress_helm', 1: 'thaumicwonders:void_fortress_chest', 2: 'thaumicwonders:void_fortress_legs'}, 25, 20, MID[6])
armor_set({0: 'thaumicaugmentation:thaumium_robes_hood', 1: 'thaumicaugmentation:thaumium_robes_chestplate', 2: 'thaumicaugmentation:thaumium_robes_leggings'}, 13, 0, MID[3])
# Crimson cult gear (three pieces each)
def cult(plate, total, tough, chest, helm, chestn, legs):
    armor_set({0: helm, 1: chestn, 2: legs}, total, tough, chest)
cult(0, 21, 12, MID[4], 'thaumcraft:crimson_plate_helm', 'thaumcraft:crimson_plate_chest', 'thaumcraft:crimson_plate_legs')
cult(0, 16, 6, MID[4], 'thaumcraft:crimson_robe_helm', 'thaumcraft:crimson_robe_chest', 'thaumcraft:crimson_robe_legs')
cult(0, 23, 16, MID[5], 'thaumcraft:crimson_praetor_helm', 'thaumcraft:crimson_praetor_chest', 'thaumcraft:crimson_praetor_legs')
cult(0, 20, 10, MID[4], 'crimsonrevelations:crimson_archer_helmet', 'crimsonrevelations:crimson_archer_chestplate', 'crimsonrevelations:crimson_archer_leggings')
cult(0, 20, 10, MID[4], 'crimsonrevelations:ancient_crimson_helmet', 'crimsonrevelations:ancient_crimson_chestplate', 'crimsonrevelations:ancient_crimson_leggings')
cult(0, 23, 17, MID[6], 'crimsonrevelations:crimson_paladin_helmet', 'crimsonrevelations:crimson_paladin_chestplate', 'crimsonrevelations:crimson_paladin_leggings')
cult(0, 23, 17, MID[6], 'crimsonrevelations:crimson_ranger_helmet', 'crimsonrevelations:crimson_ranger_chestplate', 'crimsonrevelations:crimson_ranger_leggings')
# Bewitchment robes (shared material): head 2, chest 5, legs 3
for s in ('witches', 'alchemist', 'besmirched', 'green_witch'):
    head = {'witches': ['bewitchment:witches_hat', 'bewitchment:witches_cowl'], 'alchemist': ['bewitchment:alchemist_hat', 'bewitchment:alchemist_hood'],
            'besmirched': ['bewitchment:besmirched_hat', 'bewitchment:besmirched_hood'], 'green_witch': ['bewitchment:green_witch_hat', 'bewitchment:green_witch_hood']}[s]
    for i, a, sl in ((head, 2, 0), (['bewitchment:%s_robes' % s], 5, 1), (['bewitchment:%s_pants' % s], 3, 2)):
        for n in i:
            item(n, dur=round(MID[2] * DUR[sl] / 16), arm=a, tough=0)
            gear_tiers[n] = 2
# Twilight Forest
armor_set({1: 'twilightforest:naga_chestplate', 2: 'twilightforest:naga_leggings'}, 18, 4, MID[3], 'full')
armor_set({0: 'twilightforest:phantom_helmet', 1: 'twilightforest:phantom_chestplate'}, 21, 12, MID[5], 'full')
# Betweenlands
armor_set({0: 'thebetweenlands:explorers_hat'}, 16, 6, MID[4], 'full')
item('thebetweenlands:rubber_boots', dur=round(MID[4] * 13 / 16), arm=5, tough=2)
# Atum desert armor (vanilla materials) and Aether sets
for m, tot, th, ch in (('iron', 18, 4, MID[3]), ('gold', 18, 4, MID[3]), ('diamond', 20, 10, MID[4])):
    armor_set({0: 'atum:desert_helmet_' + m, 1: 'atum:desert_chest_' + m, 2: 'atum:desert_legs_' + m, 3: 'atum:desert_boots_' + m}, tot, th, ch)
for s, tot, th, ch in (('zanite', 18, 4, MID[3]), ('gravitite', 20, 10, MID[4]), ('neptune', 20, 10, MID[4]), ('phoenix', 20, 10, MID[4]),
                       ('obsidian', 20, 10, MID[4]), ('valkyrie', 21, 12, MID[5])):
    armor_set(four('aether_legacy', s), tot, th, ch)
# Aurorian slime boots (special case: durability kept)
item('theaurorian:aurorianslimeboots', None, None, None, None, 3, 0); set_tier(['theaurorian:aurorianslimeboots'], 2)
# Astral mantle: durability only
item('astralsorcery:itemcape', 500)
# End Expansion partial sets
armor_set({0: 'ee:lamented_helmet', 1: 'ee:lamented_chestplate'}, 21, 12, MID[5], 'full')
armor_set({0: 'ee:lidoped_helmet'}, 22, 16, MID[6], 'full')
armor_set({0: 'ee:dark_helmet', 1: 'ee:dark_chestplate'}, 24, 20, MID[6], 'full')
# Dungeon Additions
DA = [
 (16, 6, 1125, {0: 'da:flower_crown'}),
 (16, 6, 1125, {0: 'da:mage_helmet', 1: 'da:mage_chestplate', 2: 'da:mage_leggings', 3: 'da:mage_boots'}),
 (20, 10, 1125, {1: 'da:colossus_chestplate'}), (20, 10, 1125, {0: 'da:warlord_helmet'}),
 (20, 10, 1125, {0: 'da:fallen_helmet', 1: 'da:fallen_chestplate', 2: 'da:fallen_leggings', 3: 'da:fallen_boots'}),
 (20, 10, 1125, {0: 'da:lich_helmet'}),
 (20, 10, 1125, {0: 'da:adventure_helmet', 1: 'da:adventure_chestplate', 2: 'da:adventure_leggings', 3: 'da:adventure_boots'}),
 (22, 14, 1200, {0: 'da:draugr_helmet', 1: 'da:draugr_chestplate'}),
 (22, 14, 1200, {0: 'da:incendium_helmet', 2: 'da:incendium_leggings'}),
 (22, 14, 1200, {0: 'da:dark_metal_helmet', 1: 'da:dark_metal_chestplate', 2: 'da:dark_metal_leggings', 3: 'da:dark_metal_boots'}),
 (22, 14, 1200, {0: 'da:enderphrite_helmet', 1: 'da:enderphrite_chestplate', 2: 'da:enderphrite_leggings', 3: 'da:enderphrite_boots'}),
 (22, 14, 1200, {0: 'da:nightfall_helmet', 1: 'da:nightfall_chestplate'}),
 (22, 14, 1200, {0: 'da:wyrk_helmet', 3: 'da:wyrk_boots'}),
 (22, 14, 1800, {0: 'da:novik_helmet', 1: 'da:novik_chestplate', 2: 'da:novik_leggings', 3: 'da:novik_boots'}),
 (22, 14, 1800, {0: 'da:obsidian_helm'}),
 (23, 16, 2100, {0: 'da:flame_helmet', 1: 'da:flame_chestplate', 2: 'da:flame_leggings', 3: 'da:flame_boots'}),
 (23, 16, 2100, {0: 'da:imperial_helmet', 1: 'da:imperial_chestplate', 2: 'da:imperial_leggings', 3: 'da:imperial_boots'}),
 (22, 16, 2900, {1: 'da:voidiant_chestplate'}), (23, 18, 3200, {0: 'da:king_helmet'}), (24, 20, 3400, {0: 'da:apathyr_helmet'}),
]
for tot, th, ch, ids in DA:
    armor_set(ids, tot, th, ch, 'full' if len(ids) < 3 else None)
# DA weapons: durability floor of the weapon's tier (T3 1200, T4 1500, T5 1900, T6 2300). Tiers (user 2026-12-20): a weapon takes the
# tier of the dimension it comes from, one higher when it is a boss drop or needs one (plan 20261210-2200).
for w in ('kopis', 'champion_axe'):
    item('da:' + w, 1200); set_tier(['da:' + w], 3)
for w in ('adventure_sword', 'colossus_mace', 'dark_dagger', 'dark_sicle', 'exalted_kopis', 'frost_sword', 'nightfall_gauntlets'):
    item('da:' + w, 1500); set_tier(['da:' + w], 4)
for w in ('ambition_sword', 'knight_rapier', 'stormvier_trident', 'spear_staff', 'spear_weapon'):
    item('da:' + w, 1900); set_tier(['da:' + w], 5)
for w in ('flame_blade', 'novik_sword', 'imperial_halberd'):
    item('da:' + w, 1900); set_tier(['da:' + w], 5)
for w in ('void_dagger', 'void_hammer', 'king_claw', 'apathyr_axe'):
    item('da:' + w, 2300); set_tier(['da:' + w], 6)
# Atum weapons
for w, dmg in (('anputs_hunger', 9.5), ('anubiss_wrath', 9.5), ('atums_will', 9.5), ('horuss_ascension', 9.5), ('nuits_ire', 9.5), ('nuits_quarter', 9.5), ('seths_sting', 9.5)):
    item('atum:' + w, 2300, None, dmg); set_tier(['atum:' + w], 5)
for w in ('gebs_might', 'tefnuts_blessing', 'gebs_toil', 'montus_strike', 'shus_exile'): item('atum:' + w, 2300); set_tier(['atum:' + w], 5)
item('atum:ptahs_decadence', 2300, 9.5); item('atum:ptahs_undoing', 2300); set_tier(['atum:ptahs_decadence', 'atum:ptahs_undoing'], 5)
for w, dmg in (('iron_club', None), ('iron_dagger', None), ('iron_greatsword', None), ('iron_khopesh', 7), ('iron_scimitar', 7), ('dagger_poison', None)):
    item('atum:' + w, 1200, None, dmg); set_tier(['atum:' + w], 3)
# Aether tools (stats only)
for t, dmg in (('sword', 7), ('pickaxe', None), ('axe', None), ('shovel', None)):
    item('aether_legacy:zanite_' + t, 1200, None, dmg); set_tier(['aether_legacy:zanite_' + t], 3)
item('aether_legacy:gravitite_sword', None, None, 8); item('lost_aether:phoenix_sword', None, None, 8)
set_tier(['aether_legacy:gravitite_sword', 'lost_aether:phoenix_sword'], 4)
for t in ('axe', 'shovel'): item('aether_legacy:valkyrie_' + t, 2300); set_tier(['aether_legacy:valkyrie_' + t], 5)
item('aether_legacy:valkyrie_pickaxe', 2300, 9); set_tier(['aether_legacy:valkyrie_pickaxe'], 5)
# Thaumic Tinkerer Sword of the Condor (an infusion upgrade of the Elemental Sword, tier 5): the top of the tier 5 band (user 2026-12-20)
item('thaumictinkerer:condor_sword', 2300, None, 10); set_tier(['thaumictinkerer:condor_sword'], 5)

# ---------------- write ----------------
def write_list(text, key, entries):
    # replace the body of `S:"<key>" <` ... ` >`
    import re
    pat = re.compile(r'(S:"?%s"? <\r?\n)(.*?)(^[ \t]*>)' % re.escape(key), re.S | re.M)
    m = pat.search(text)
    assert m, key
    body = ''.join('        ' + e + '\n' for e in entries)
    return text[:m.start(2)] + body + text[m.end(2):]


# tiers that are not banded (kept from the earlier config): Kami Ichorium and the Infinity Blade sit above the ladder
FIXED_TIERS = {'ICHORIUM': 7, 'TA_MOONSTONE': 3, 'aqtweaks:infinity_blade': 7}
# Ingot Tiers that moved with the stat bands (plan 20261210-2200): ore dictionary name or registry id -> tier
INGOT_FIXES = {'ingotSilver': 3, 'ingotColdIron': 4, 'ingotPlatinum': 5, 'ingotShadowSteel': 5, 'ingotCelenegil': 5,
               'ingotEximite': 5, 'ingotDesichalkos': 5, 'ingotAmordrine': 5}

def gear_tiers_all():
    """Item ids first, then material names; a material name used by two lists must agree."""
    out = dict(FIXED_TIERS)
    mats = dict(tool_tiers)
    for k, v in arm.items():
        t = tier_of(v[2])
        if k in mats and mats[k] != t:
            print('CLASH material', k, mats[k], t)
        mats[k] = t
    out.update(mats)
    out.update(gear_tiers)
    return out

def write_client(d):
    import re
    p = os.path.join(d, 'aqtweaks_client.cfg')
    if not os.path.exists(p):
        print('no aqtweaks_client.cfg, Gear Tiers not written')
        return
    t = open(p, encoding='utf-8', newline='').read()
    t = write_list(t, 'Gear Tiers', ['%s=%d' % kv for kv in sorted(gear_tiers_all().items())])
    m = re.search(r'(S:"Ingot Tiers" <\r?\n)(.*?)(^[ \t]*>)', t, re.S | re.M)
    body = m.group(2)
    for k, v in INGOT_FIXES.items():
        pat = re.compile(r'^([ \t]*)%s=\d+' % re.escape(k), re.M)
        if pat.search(body):
            body = pat.sub(lambda mm: '%s%s=%d' % (mm.group(1), k, v), body)
        else:
            eol = '\r\n' if '\r\n' in body else '\n'
            body += '        %s=%d%s' % (k, v, eol)
    t = t[:m.start(2)] + body + t[m.end(2):]
    open(p, 'w', encoding='utf-8', newline='').write(t)

def main(d):
    g = os.path.join(d, 'aqtweaks_gearstats.cfg'); h = os.path.join(d, 'aqtweaks_harvest.cfg')
    t = open(g, encoding='utf-8', newline='').read()
    t = write_list(t, 'Tool Materials', ['%s=%s' % kv for kv in tools.items()])
    t = write_list(t, 'Armor Materials', ['%s=%s' % (k, ','.join(fmt(x) for x in v)) for k, v in arm.items()])
    t = write_list(t, 'Items', sorted(lines_items.values()))
    open(g, 'w', encoding='utf-8', newline='').write(t)
    # harvest levels
    mats = {'VOID': 6, 'PRIMALVOID': 6, 'THAUMIUM_ELEMENTAL': 5, 'cold_iron': 4, 'B_ELEMENTIUM': 4, 'TERRASTEEL': 5, 'IRONWOOD': 3,
            'STEELEAF': 4, 'KNIGHTMETAL': 4, 'FIERY': 5, 'valonite': 5, 'bone': 3, 'octine': 3, 'amber_set': 5, 'amber_set_reinforced': 5,
            'unholy': 5, 'silver': 3, 'embers:silver': 3, 'embers:copper': 1, 'embers:dawnstone': 3}
    itemsl = {'atum:ptahs_decadence': 5, 'atum:ptahs_undoing': 5, 'atum:montus_strike': 5, 'atum:shus_exile': 5}
    ht = open(h, encoding='utf-8', newline='').read()
    import re
    def merge(text, key, new):
        m = re.search(r'(S:"%s" <\r?\n)(.*?)(^[ \t]*>)' % re.escape(key), text, re.S | re.M)
        cur = {}
        order = []
        for ln in m.group(2).splitlines():
            ln = ln.strip()
            if '=' in ln:
                k, v = ln.rsplit('=', 1); cur[k] = v; order.append(k)
        for k, v in new.items():
            if k not in cur: order.append(k)
            cur[k] = str(v)
        body = ''.join('        %s=%s\n' % (k, cur[k]) for k in order)
        return text[:m.start(2)] + body + text[m.end(2):]
    ht = merge(ht, 'Tool Material Levels', mats)
    ht = merge(ht, 'Item Levels', itemsl)
    open(h, 'w', encoding='utf-8', newline='').write(ht)
    write_client(d)
    print('items', len(lines_items), 'tool mats', len(tools), 'armor mats', len(arm), 'gear tiers', len(gear_tiers_all()))

if __name__ == '__main__':
    main(sys.argv[1])
