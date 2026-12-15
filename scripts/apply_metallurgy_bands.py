"""Apply the approved stat bands (.plans/20261210-2200-metallurgy-stat-bands.md) to Metallurgy materials.json.

usage: python apply_metallurgy_bands.py <materials.json>
Edits in place (the pack config is under git). None = leave the current value.
Row: harvest, durability, efficiency, sword damage, sword speed, armor set, toughness set.
"""
import json, sys

BANDS_CHEST = {1: (80, 130), 2: (240, 320), 3: (500, 600), 4: (1000, 1250), 5: (1700, 2200), 6: (2800, 3600), 7: (4600, 6000)}
N = None
# name: (tier, harvest, pickDur, eff, swordDmg, swordSpd, armorSet, toughSet)
ROWS = {
 'brass':        (1, 1, N, 6.5, 6.5, 1.4, N, N),
 'copper':       (1, 1, N, N, N, N, N, N),
 'prometheum':   (1, 1, N, N, N, N, N, N),
 'bronze':       (2, 2, N, N, N, N, N, N),
 'deep_iron':    (2, 2, N, N, 6, N, 13, N),
 'silver':       (3, 3, 1200, 9, 7, N, 18, N),
 'black_steel':  (3, 3, N, 7.5, N, 1.4, 18, 12),
 'damascus_steel': (3, 3, 1200, 7.5, 7, N, 18, 4),
 'shadow_iron':  (3, 3, 1200, 7.5, 8.5, 1.4, N, 4),
 'steel':        (3, 3, 1200, 7.5, 7, N, 18, N),
 'astral_silver': (4, 4, 1500, N, N, N, 20, N),
 'ceruclase':    (4, 4, 1200, 8.5, 8, N, 20, 10),
 'ignatius':     (4, 4, 1200, 8.5, 8, N, 20, 10),
 'kalendrite':   (4, 4, 1200, 8.5, N, N, 20, N),
 'orichalcum':   (4, 4, N, 8.5, 9.5, N, 20, 10),
 'sanguinite':   (4, 4, 1200, 10.5, 9.5, N, N, 14),
 'vulcanite':    (4, 4, 1500, N, 8, N, 20, 14),
 'vyroxeres':    (4, 4, 1500, 10.5, 9.5, N, 20, N),
 'shadow_steel': (5, 5, 1500, N, 10, N, 21, N),
 'desichalkos':  (5, 5, N, N, 9, N, 21, 12),
 'platinum':     (5, 5, 1500, N, 9, N, 21, 12),
 'eximite':      (5, 5, 1900, 9, 9, N, 21, N),
 'celenegil':    (5, 5, 1500, 9, 9, N, 21, N),
 'amordrine':    (5, 5, 1900, 10, 9, N, 21, 12),
 'atlarus':      (6, 6, 2300, N, 9.5, N, 22, 16),
 'mithril':      (6, 6, 2300, 10, N, N, 22, 16),
 'quicksilver':  (6, 6, 1900, N, 9.5, N, 22, 16),
 'tartarite':    (7, 7, N, N, N, N, 24, N),
}

def split(total, weights):
    s = sum(weights)
    out = [int(total * w / s) for w in weights]  # floor
    out[2] += total - sum(out)  # remainder to chestplate (index 2: boots, legs, chest, head)
    return out

def main(path):
    data = json.load(open(path, encoding='utf-8'))
    for e in data:
        if not isinstance(e, dict) or e['name'] not in ROWS:
            continue
        tier, harvest, dur, eff, dmg, spd, arm, tough = ROWS[e['name']]
        t = e['tool_stats']
        t['harvest_level'] = harvest
        if dur is not None: t['durability'] = dur
        if eff is not None: t['efficiency'] = eff
        if dmg is not None: t['damage'] = round(dmg - 4, 2)
        if spd is not None:
            v = round(spd - 1.6, 2)
            if v == 0: t.pop('attack_speed', None)
            else: t['attack_speed'] = v
        a = e['armor_stats']
        if arm is not None:
            a['damage_reduction'] = split(arm, a['damage_reduction'])
        if tough is not None:
            a['toughness'] = round(tough / 4, 3)
        lo, hi = BANDS_CHEST[tier]
        chest = a['durability'] * 16
        if not (lo <= chest <= hi):
            a['durability'] = round((lo + hi) / 2 / 16)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write('\n')

if __name__ == '__main__':
    main(sys.argv[1])
