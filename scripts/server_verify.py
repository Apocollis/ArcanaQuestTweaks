"""Dedicated-server load check (plan 20261224-2330). Run from anywhere after a build:
    python scripts/server_verify.py [--devbox PATH] [--all]

A dedicated server has no net/minecraft/client/** classes and refuses classes marked @SideOnly(CLIENT). The JVM
verifier still loads a class when it must prove one type is assignable to another, even inside a method that never
runs, so a common class that passes a client object where its parent type is expected (mc.world, a WorldClient, as a
World) fails to load with NoClassDefFoundError. Forge instantiates every SimpleNetworkWrapper handler on both sides,
so packet handlers are always loaded on a server.

This compiles scripts/server_verify/ServerVerify.java (ASM from the Gradle cache), runs it over build/classes/java/main
with the Cleanroom MCP jar, libs/ and DEVBOX mods/ as the class hierarchy, then drops classes that only load on the
client: classes in a `client` package, class-level @SideOnly(CLIENT), client-list mixins, *ClientProxy, and classes
whose name only appears in such files. Exit code 1 when a class that can load on a server needs a client class.
--all prints the unfiltered findings too.
"""
import glob
import json
import os
import re
import subprocess
import sys

R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
HOME = os.path.expanduser('~')
DEFAULT_DEVBOX = 'C:/Users/hughe/curseforge/minecraft/Instances/Arcana Quest DEVBOX'
OUT = os.path.join(R, 'build', 'server_verify')


def devbox():
    a = sys.argv[1:]
    if '--devbox' in a:
        return a[a.index('--devbox') + 1]
    return os.environ.get('AQ_DEVBOX') or DEFAULT_DEVBOX


def java_bin(tool):
    # The pack JDK (Zulu 25, as build_gradle.ps1) before JAVA_HOME, which may be an old JDK 8 on this machine.
    for jh in (os.environ.get('AQ_JAVA_HOME'), 'C:/Program Files/Zulu/zulu-25', os.environ.get('JAVA_HOME')):
        if jh:
            exe = os.path.join(jh, 'bin', tool + ('.exe' if os.name == 'nt' else ''))
            if os.path.exists(exe):
                return exe
    return tool


def asm_jars():
    out = []
    for art in ('asm', 'asm-tree', 'asm-analysis'):
        hits = sorted(glob.glob(os.path.join(HOME, '.gradle/caches/modules-2/files-2.1/org.ow2.asm', art, '9.*', '*',
                                             art + '-9.*.jar')))
        hits = [h for h in hits if 'sources' not in h]
        hits.sort(key=lambda h: [int(x) for x in re.findall(r'\d+', os.path.basename(h))])  # 9.10 after 9.9
        if not hits:
            sys.exit('ASM %s 9.x not found in the Gradle cache' % art)
        out.append(hits[-1])
    return out


def cleanroom_jar():
    gradle = open(os.path.join(R, 'build.gradle'), encoding='utf-8').read()
    m = re.search(r"loader\('([^']+)'\)", gradle)
    ver = m.group(1) if m else '*'
    hits = glob.glob(os.path.join(HOME, '.gradle/caches/unimined/net/minecraft/minecraft/1.12.2/Cleanroom-FG3', ver,
                                  '*', 'forge-*-Cleanroom-FG3+cleanroom-%s-mcp.jar' % ver))
    if not hits:
        sys.exit('Cleanroom %s MCP jar not found in the Gradle cache (run a Gradle build first)' % ver)
    return hits[0]


def client_only_sources():
    """Source files that only ever load on the client, then every class referenced only from them."""
    src_root = os.path.join(R, 'src', 'main', 'java')
    files = {}
    for f in glob.glob(src_root + '/**/*.java', recursive=True):
        rel = os.path.relpath(f, src_root).replace(os.sep, '/')[:-5]
        files[rel] = open(f, encoding='utf-8', errors='replace').read()
    client = set()
    for jf in glob.glob(os.path.join(R, 'src/main/resources/mixins.aqtweaks*.json')):
        if jf.endswith('refmap.json'):
            continue
        cfg = json.load(open(jf, encoding='utf-8'))
        pkg = cfg.get('package', '').replace('.', '/')
        for m in cfg.get('client', []) or []:
            client.add(pkg + '/' + m.replace('.', '/'))
    for rel, text in files.items():
        if '/client/' in '/' + rel or rel.endswith('ClientProxy') or re.search(
                r'@SideOnly\(\s*(?:net\.minecraftforge\.fml\.relauncher\.)?Side\.CLIENT\s*\)\s*(?:public\s+)?(?:final\s+)?(?:abstract\s+)?class',
                text):
            client.add(rel)
    changed = True
    while changed:
        changed = False
        for rel, text in files.items():
            if rel in client:
                continue
            simple = rel.rsplit('/', 1)[-1]
            users = [o for o, t in files.items() if o != rel and re.search(r'\b' + re.escape(simple) + r'\b', t)]
            if users and all(u in client for u in users):
                client.add(rel)
                changed = True
    return client


def main():
    classes = os.path.join(R, 'build', 'classes', 'java', 'main')
    if not os.path.isdir(classes):
        sys.exit('build/classes/java/main is missing: run gradlew build first')
    os.makedirs(OUT, exist_ok=True)
    asm = os.pathsep.join(asm_jars())
    subprocess.run([java_bin('javac'), '-nowarn', '-cp', asm, '-d', OUT,
                    os.path.join(R, 'scripts', 'server_verify', 'ServerVerify.java')], check=True)
    jars = [cleanroom_jar()] + sorted(glob.glob(os.path.join(R, 'libs', '*.jar'))) + sorted(
        glob.glob(os.path.join(devbox(), 'mods', '*.jar')))
    lst = os.path.join(OUT, 'jars.txt')
    open(lst, 'w', encoding='utf-8').write('\n'.join(jars))
    res = subprocess.run([java_bin('java'), '-Xmx3g', '-cp', asm + os.pathsep + OUT, 'ServerVerify', classes, lst],
                         capture_output=True, text=True)
    if res.returncode != 0:
        print(res.stdout, res.stderr)
        sys.exit('ServerVerify failed to run')
    client = client_only_sources()
    keep, dropped = {}, 0
    for line in res.stdout.splitlines():
        if ' :: ' not in line:
            continue
        if '--all' in sys.argv:
            print('  (all) ' + line)
        cls = line.replace('[class @SideOnly(CLIENT)] ', '').split(' :: ')[0]
        base = cls.split('$')[0]
        if line.startswith('[class') or base in client:
            dropped += 1
            continue
        keep.setdefault(base, []).append(line.split(' :: ', 1)[1])
    print('== classes that can load on a dedicated server and need a client class ==')
    for k in sorted(keep):
        print('  ' + k.replace('/', '.'))
        for v in keep[k]:
            print('      ' + v)
    print('client-only findings skipped: %d' % dropped)
    print('FAIL %d classes' % len(keep) if keep else 'OK 0 server-loaded classes need a client class')
    return 1 if keep else 0


if __name__ == '__main__':
    sys.exit(main())
