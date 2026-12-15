"""Check a /aqharvest dump against the stat bands (.plans/20261210-2200-metallurgy-stat-bands.md).

usage: python check_gear_bands.py <harvest_audit.tsv>
Reports (1) every pickaxe whose durability or efficiency is outside the band of its harvest level, (2) armor materials whose worn
total, toughness or chestplate durability differ from the plan's targets (build_gear_cfg.arm and the Metallurgy rows).
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_gear_cfg import arm as ARM_TARGETS
from apply_metallurgy_bands import ROWS, BANDS_CHEST

PICK_DUR = {1: (120, 190), 2: (200, 350), 3: (1200, 1500), 4: (1500, 1900), 5: (1900, 2300), 6: (2300, 2700), 7: (3000, 3800)}
PICK_EFF = {1: (4.5, 6.5), 2: (6, 7.5), 3: (7.5, 9), 4: (8.5, 10.5), 5: (9, 10), 6: (10, 12), 7: (11, 13)}
ARM = {1: (7, 9), 2: (13, 16), 3: (18, 20), 4: (20, 22), 5: (21, 23), 6: (22, 24), 7: (24, 25)}

# Items that are not in the pack (user 2026-12-15): the 16 Metallurgy metals disabled by
# scripts/crafttweaker/disable_metallurgy_metals.zs, Embers electrum (inactive) and Mystical World copper and silver (disabled).
DISABLED_METALS = ('adamantine', 'haderoth', 'osmium', 'krik', 'lutetium', 'inolashite', 'alduorite', 'carmot', 'rubracium',
                   'midasium', 'oureclase', 'angmallen', 'hepatizon', 'lemurite', 'electrum', 'etherium')
SKIP_PREFIXES = tuple('metallurgy:%s_' % m for m in DISABLED_METALS) + ('embers:pickaxe_electrum', 'mysticalworld:copper_', 'mysticalworld:silver_')

def skipped(name):
    return name.startswith(SKIP_PREFIXES)

def num(x):
    try: return float(x)
    except ValueError: return None

def sections(path):
    cur, out = None, {}
    for ln in open(path, encoding='utf-8'):
        ln = ln.rstrip('\n')
        if ln.startswith('# '): cur = ln[2:].split(' (')[0]; out[cur] = []
        elif cur and ln: out[cur].append(ln.split('\t'))
    return out

def main(path):
    sec = sections(path)
    bad = 0
    print('== pickaxes outside their harvest-level band')
    for r in sec.get('Tools', [])[1:]:
        if len(r) < 10 or 'pickaxe=' not in r[2] or skipped(r[0]): continue
        lvl = int(r[2].split('pickaxe=')[1].split(',')[0])
        dur, eff = num(r[3]), num(r[4])
        if lvl not in PICK_DUR or dur is None or dur < 0: continue
        flags = []
        if not PICK_DUR[lvl][0] <= dur <= PICK_DUR[lvl][1]: flags.append('durability %g' % dur)
        if eff is not None and not PICK_EFF[lvl][0] <= eff <= PICK_EFF[lvl][1]: flags.append('efficiency %g' % eff)
        if flags: bad += 1; print('  T%d %-45s %s' % (lvl, r[0], ', '.join(flags)))
    print('== armor materials off plan')
    for r in sec.get('Armor materials', [])[1:]:
        if len(r) < 8 or skipped(r[0]): continue
        name, total, chest, tough = r[0], num(r[5]), num(r[6]), num(r[7])
        key = name[len('metallurgy:'):] if name.startswith('metallurgy:') else None
        if name in ARM_TARGETS:
            t_arm, t_tough, t_dur = ARM_TARGETS[name]
        elif key in ROWS and ROWS[key][6] is not None:
            tier, t_arm, t_tough = ROWS[key][0], ROWS[key][6], ROWS[key][7]
            t_dur = None
            lo, hi = BANDS_CHEST[tier]
            if chest is not None and not lo <= chest <= hi: print('  %-34s chestplate %g outside T%d band %d-%d' % (name, chest, tier, lo, hi)); bad += 1
        else:
            continue
        flags = []
        if t_arm is not None and total is not None and abs(total - t_arm) > 0.5: flags.append('armor %g (plan %g)' % (total, t_arm))
        if t_tough is not None and tough is not None and abs(tough * 4 - t_tough) > 0.5: flags.append('toughness set %g (plan %g)' % (tough * 4, t_tough))
        if t_dur is not None and chest is not None and abs(chest - t_dur) > 20: flags.append('chestplate %g (plan %g)' % (chest, t_dur))
        if flags: bad += 1; print('  %-34s %s' % (name, ', '.join(flags)))
    print('%d findings' % bad)

if __name__ == '__main__':
    main(sys.argv[1])
