"""Read-only config alignment check (stdlib only). Run from anywhere: python scripts/config_audit.py [--devbox PATH] [--strict]

Compares three records of every Tweaks config key:
  code    the @Config.Name defaults in ArcanaQuestTweaksConfig.java
  devbox  the values in the DEVBOX instance's config/arcanaquesttweaks/aqtweaks_*.cfg (what the pack ships)
  docs    the Default column of the config tables in docs/*.md (changelog and history are skipped)

Hard findings (exit code 1): a code key missing from DEVBOX (Forge would only add it on first launch, so the shipped
file is not the record). With --strict, a docs default that differs from the DEVBOX value is hard as well.
Informational: code default vs DEVBOX value (an intentional pack tuning, or a stale default), DEVBOX keys that no
longer exist in code (orphans Forge keeps in the file). Only single literal defaults are compared (numbers,
booleans, strings); arrays and objects are skipped. Pack JSON configs (comfort settings, battlemages) are not read.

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

print('FAIL %d hard findings' % len(FAIL) if FAIL else 'OK 0 hard findings')
sys.exit(1 if FAIL else 0)
