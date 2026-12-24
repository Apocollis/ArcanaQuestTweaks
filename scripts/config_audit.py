"""Read-only config alignment check (stdlib only). Run from anywhere: python scripts/config_audit.py [--devbox PATH] [--strict]

Compares three records of every Tweaks config key:
  code    the @Config.Name defaults in ArcanaQuestTweaksConfig.java
  devbox  the values in the DEVBOX instance's config/arcanaquesttweaks/aqtweaks_*.cfg (what the pack ships)
  docs    the Default column of the config tables in docs/*.md (changelog and history are skipped)

Hard findings (exit code 1): a code key missing from DEVBOX (Forge would only add it on first launch, so the shipped
file is not the record). With --strict, a docs default that differs from the DEVBOX value is hard as well.
Informational: code default vs DEVBOX value (an intentional pack tuning, or a stale default), DEVBOX keys that no
longer exist in code (orphans Forge keeps in the file). Only single literal defaults are compared (numbers,
booleans, strings); arrays and objects are skipped.
JSON pass: aqtweaks_comfort_settings.json (ComfortSettings field defaults and the comfort.md table and JSON example)
and gaia_mob_damage.json (GaiaDamageConfig.createDefaults) against the DEVBOX files; hard with --strict.
Prose pass (informational): "`Key` (N)", "Key (default N)" and "Key (cfg, default N)" in the running text of the docs
against the DEVBOX value of that key (keys shorter than 6 characters, generic names and keys with different values
in several cfgs are skipped; a percentage next to a 0..1 value counts as equal).

DEVBOX path: --devbox, else the AQ_DEVBOX environment variable (instance root), else the parent of AQ_DEVBOX_MODS
(the variable build_gradle.ps1 uses), else the default instance path on this machine.
"""
import glob
import os
import re
import sys

R = os.path.dirname(os.path.dirname(os.path.abspath(__file__))).replace(chr(92), '/')
DEFAULT_DEVBOX = 'C:/Users/hughe/curseforge/minecraft/Instances/Arcana Quest DEVBOX'


def devbox_root():
    args = sys.argv[1:]
    if '--devbox' in args:
        return args[args.index('--devbox') + 1]
    if os.environ.get('AQ_DEVBOX'):
        return os.environ['AQ_DEVBOX']
    if os.environ.get('AQ_DEVBOX_MODS'):
        return os.path.dirname(os.environ['AQ_DEVBOX_MODS'].rstrip('/\\'))
    return DEFAULT_DEVBOX


def unescape_java(s):
    return re.sub(r'\\u([0-9a-fA-F]{4})', lambda m: chr(int(m.group(1), 16)), s).replace('\\"', '"')


def norm(v):
    v = v.strip().strip('`').strip('"').strip()
    try:
        return repr(float(v.rstrip('DdFfLl')))
    except ValueError:
        return v.lower()


STRICT = '--strict' in sys.argv
DEVBOX = devbox_root()
FAIL = []

src = open(R + '/src/main/java/com/apocollis/aqtweaks/ArcanaQuestTweaksConfig.java', encoding='utf-8').read()
# Every config name in the tree (shared layout classes such as ReskillablePerkLayout declare their own fields).
all_names = set()
for jf in glob.glob(R + '/src/main/java/**/*.java', recursive=True):
    all_names |= set(re.findall(r'@Config\.Name\("([^"]+)"\)', open(jf, encoding='utf-8', errors='replace').read()))
consts = dict(re.findall(r'static final (?:int|double|float|long|boolean|String) ([A-Z_][A-Z0-9_]*)\s*=\s*([^;]+);', src))
code = {}
for m in re.finditer(r'@Config\.Name\("([^"]+)"\)(?:\s*@Config\.[A-Za-z]+\((?:[^()]|\([^()]*\))*\))*'
                     r'\s*public (?:static )?(?:final )?([A-Za-z\[\]<>.]+) \w+\s*=\s*([^;]+);', src):
    name, typ, val = m.group(1), m.group(2), m.group(3).strip()
    if '[]' in typ or 'new ' in val or '(' in val:
        continue
    val = consts.get(val, val).strip()  # a default that names a constant (DEPTHS_FLOOR_Y)
    code.setdefault(name, set()).add(unescape_java(val.strip('"')) if val.startswith('"') else val)

if not os.path.isdir(DEVBOX + '/config/arcanaquesttweaks'):
    print('DEVBOX config folder not found:', DEVBOX + '/config/arcanaquesttweaks')
    print('Pass --devbox PATH or set AQ_DEVBOX.')
    sys.exit(2)
dev = {}
categories = set()
for f in sorted(glob.glob(DEVBOX + '/config/arcanaquesttweaks/aqtweaks_*.cfg')):
    base = os.path.basename(f)
    for line in open(f, encoding='utf-8', errors='replace'):
        c = re.match(r'\s*"?([^"{]+?)"?\s*\{\s*$', line)
        if c:
            categories.add(c.group(1).strip().lower())  # Forge writes category names in lower case
            continue
        m = re.match(r'\s*[BIDS]:"?([^"=<]+?)"?\s*(=|<)(.*)$', line)
        if m:
            dev.setdefault(m.group(1).strip(), []).append((base, m.group(3).strip() if m.group(2) == '=' else None))

docs = {}
for f in glob.glob(R + '/docs/*.md'):
    if f.endswith('changelog.md'):
        continue
    for line in open(f, encoding='utf-8', errors='replace'):
        if not line.startswith('|'):
            continue
        cells = [c.strip() for c in line.strip().strip('|').split('|')]
        if len(cells) < 2:
            continue
        key = cells[0].strip('`').strip()
        if key in code:
            docs.setdefault(key, []).append((os.path.basename(f), cells[1]))

print('DEVBOX:', DEVBOX)
print('keys: code %d (with a literal default %d), devbox %d, documented defaults %d'
      % (len(all_names), len(code), len(dev), len(docs)))

print('== code keys missing from DEVBOX ==')
for k in sorted(k for k in all_names - set(dev) if k.lower() not in categories):
    print(' ', k)
    FAIL.append('missing ' + k)

print('== code default differs from DEVBOX value (informational) ==')
for k in sorted(code):
    vals = [v for _, v in dev.get(k, []) if v is not None]
    if len(code[k]) != 1 or len(vals) != 1:
        continue
    c, d = next(iter(code[k])), vals[0]
    if norm(c) != norm(d):
        print('  %s: code=%s devbox=%s' % (k, c[:70], d[:70]))

print('== docs default differs from DEVBOX value ==')
for k, rows in sorted(docs.items()):
    vals = [v for _, v in dev.get(k, []) if v is not None]
    if len(vals) != 1:
        continue
    d = vals[0]
    for doc, val in rows:
        raw = val.strip().strip('`')
        first = re.split(r'[ (/,;]', raw)[0].strip('`')
        if not first or first.lower() in ('yes', 'no', '-', 'empty') or raw.startswith('('):
            continue
        if norm(first) != norm(d) and norm(raw) != norm(d):
            print('  %s [%s]: docs=%s devbox=%s' % (k, doc, val[:60], d[:60]))
            if STRICT:
                FAIL.append('docs ' + k)

print('== DEVBOX keys not in code (orphans, informational) ==')
for k in sorted(set(dev) - all_names):
    if k.lower() in categories:
        continue
    print('  %s [%s]' % (k, ', '.join(sorted({b for b, _ in dev[k]}))))

# ---- pack JSON configs (review 2026-12-24): code defaults vs the DEVBOX file vs the docs ------------------------------
import json

JSON_DIR = DEVBOX + '/config/arcanaquesttweaks/'


def load_json(name):
    try:
        return json.load(open(JSON_DIR + name, encoding='utf-8-sig'))
    except (OSError, ValueError) as e:
        print('  cannot read %s: %s' % (name, e))
        return None


def field_defaults(java_path):
    text = open(R + '/src/main/java/com/apocollis/aqtweaks/' + java_path, encoding='utf-8').read()
    out = {}
    for m in re.finditer(r'public (?:float|double|int|long|boolean|String) (\w+)\s*=\s*([^;]+);', text):
        out[m.group(1)] = m.group(2).strip().strip('"')
    return out


def num_eq(a, b):
    return norm(str(a)) == norm(str(b))


print('== pack JSON: code default differs from DEVBOX file (informational; --strict makes it hard) ==')
comfort = load_json('aqtweaks_comfort_settings.json')
if comfort is not None:
    code_c = field_defaults('comfort/ComfortSettings.java')
    for k, v in sorted(comfort.items()):
        if isinstance(v, (dict, list)) or k not in code_c:
            continue
        if not num_eq(code_c[k], v):
            print('  comfort %s: code=%s devbox=%s' % (k, code_c[k], v))
            if STRICT:
                FAIL.append('json comfort ' + k)
    # Doc table rows: | (root) | `key` | default | ...
    comfort_doc = open(R + '/docs/comfort.md', encoding='utf-8').read()
    for m in re.finditer(r'^\|[^|]*\|\s*`(\w+)`\s*\|\s*([^|]+?)\s*\|', comfort_doc, re.M):
        k, d = m.group(1), m.group(2).strip('` ')
        if k in comfort and not isinstance(comfort[k], (dict, list)):
            first = re.split(r'[ (/,;]', d)[0]
            if first and not num_eq(first, comfort[k]) and not num_eq(d, comfort[k]):
                print('  comfort.md %s: docs=%s devbox=%s' % (k, d[:40], comfort[k]))
    for m in re.finditer(r'"(\w+)":\s*([-\d.]+|true|false)', comfort_doc):
        k, d = m.group(1), m.group(2)
        if k in comfort and not isinstance(comfort[k], (dict, list)) and not num_eq(d, comfort[k]):
            print('  comfort.md JSON example %s: docs=%s devbox=%s' % (k, d, comfort[k]))

gaia = load_json('gaia_mob_damage.json')
if gaia is not None:
    gsrc = open(R + '/src/main/java/com/apocollis/aqtweaks/gaia/GaiaDamageConfig.java', encoding='utf-8').read()
    body = gsrc[gsrc.index('static GaiaDamageConfig createDefaults'):]
    body = body[:body.index('private static void putDamage')]
    gcode = {'mobs': {}, 'health': {}, 'armor': {}, 'spellMultiplier': None, 'bombMultiplier': None}
    # Replay the assignments in source order (later lines override the tier values).
    for m in re.finditer(r'putDamage\(c, ([\d.]+)f,([^;]+)\);|putStats\(c, ([\d.]+)f, ([\d.]+)f,([^;]+)\);'
                         r'|c\.(mobs|health|armor)\.put\("([^"]+)", ([\d.]+)f\)|c\.(spellMultiplier|bombMultiplier) = ([\d.]+)f', body):
        if m.group(1):
            for p in re.findall(r'"([^"]+)"', m.group(2)):
                gcode['mobs']['grimoireofgaia:' + p] = float(m.group(1))
        elif m.group(3):
            for p in re.findall(r'"([^"]+)"', m.group(5)):
                gcode['health']['grimoireofgaia:' + p] = float(m.group(3))
                gcode['armor']['grimoireofgaia:' + p] = float(m.group(4))
        elif m.group(6):
            gcode[m.group(6)][m.group(7)] = float(m.group(8))
        else:
            gcode[m.group(9)] = float(m.group(10))
    for k in ('spellMultiplier', 'bombMultiplier'):
        if gaia.get(k) is not None and gcode[k] is not None and not num_eq(gcode[k], gaia[k]):
            print('  gaia %s: code=%s devbox=%s' % (k, gcode[k], gaia[k]))
            if STRICT:
                FAIL.append('json gaia ' + k)
    for sec in ('mobs', 'health', 'armor'):
        for k in sorted(set(gcode[sec]) | set(gaia.get(sec, {}))):
            a, b = gcode[sec].get(k), gaia.get(sec, {}).get(k)
            if a != b:
                print('  gaia %s %s: code=%s devbox=%s' % (sec, k, a, b))
                if STRICT:
                    FAIL.append('json gaia %s %s' % (sec, k))
print('  (not compared: aqtweaks_comfort_blocks.json, aqtweaks_starter_classes.json, cultist_battlemages.json; lists, no single defaults)')

# ---- doc prose values (review 2026-12-24): "`Key` (N)" / "Key (default N)" in running text vs DEVBOX ----------------
print('== doc prose value differs from DEVBOX (informational) ==')
GENERIC = {'cooldown ticks', 'max distance', 'enable', 'radius', 'chance', 'interval ticks'}
single = {}
for k, rows in dev.items():
    vals = {norm(v) for _, v in rows if v is not None}
    if len(vals) == 1 and len(k) >= 6 and k.lower() not in GENERIC:
        single[k] = next(v for _, v in rows if v is not None)
for f in sorted(glob.glob(R + '/docs/*.md')):
    if f.endswith('changelog.md'):
        continue
    text = open(f, encoding='utf-8', errors='replace').read()
    for k, d in single.items():
        # Not preceded by a word (with or without a space): "Splash Warning Ticks" is not "Warning Ticks".
        pat = (r'(?<![A-Za-z])(?<![A-Za-z] )`?' + re.escape(k) + r'`?\s*\((?:cfg, )?(?:default )?([-+]?\d+(?:\.\d+)?%?)\)')
        for m in re.finditer(pat, text):
            raw = m.group(1)
            dv = norm(d)
            if raw.endswith('%'):
                try:
                    ok = abs(float(raw[:-1]) / 100.0 - float(d)) < 1e-6 or norm(raw[:-1]) == dv
                except ValueError:
                    ok = False
            else:
                ok = norm(raw) == dv
            if not ok:
                print('  %s [%s]: docs=%s devbox=%s' % (k, os.path.basename(f), raw, d))

print('FAIL %d hard findings' % len(FAIL) if FAIL else 'OK 0 hard findings')
sys.exit(1 if FAIL else 0)
