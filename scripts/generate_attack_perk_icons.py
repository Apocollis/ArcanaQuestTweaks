"""16x16 icons for the Keen Edge and Twin Blades perks (plans 20261222-1900 and 20261222-1700).

Run from the repo root:  python scripts/generate_attack_perk_icons.py
Writes src/main/resources/assets/aqtweaks/textures/unlockables/keen_edge.png and twin_blades.png.
Steel blades, bronze hilts, a gold spark for the crit, dark outline, light from the upper left.
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'aqtweaks', 'textures', 'unlockables')
OL = (31, 23, 40, 255)
STEEL = [(232, 238, 246, 255), (181, 192, 208, 255), (130, 142, 162, 255), (86, 96, 116, 255)]
BRONZE = [(214, 150, 70, 255), (168, 108, 48, 255), (118, 76, 34, 255)]
GOLD = [(255, 247, 190, 255), (255, 214, 84, 255), (226, 160, 40, 255)]


def blade(px, x0, y0, length, flip=False):
    """Diagonal blade from the hilt at (x0, y0) toward the upper right (or upper left when flip)."""
    dx = -1 if flip else 1
    for i in range(length):
        x, y = x0 + dx * i, y0 - i
        px[(x, y)] = STEEL[1]
        px[(x - dx, y)] = STEEL[0] if i % 2 == 0 else STEEL[1]
        px[(x + dx, y)] = STEEL[2]
    tip = (x0 + dx * length, y0 - length)
    px[tip] = STEEL[0]
    # guard and grip
    gx, gy = x0 - dx, y0 + 1
    for k in (-1, 0, 1):
        px[(gx + k, gy - k * dx * -1)] = BRONZE[0]
    px[(x0 - dx * 2, y0 + 2)] = BRONZE[1]
    px[(x0 - dx * 3, y0 + 3)] = BRONZE[2]


def spark(px, cx, cy):
    px[(cx, cy)] = GOLD[0]
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        px[(cx + dx, cy + dy)] = GOLD[1]
    for dx, dy in ((2, 0), (-2, 0), (0, 2), (0, -2)):
        px[(cx + dx, cy + dy)] = GOLD[2]


def finish(px, name):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    ip = img.load()
    for (x, y), c in px.items():
        if 0 <= x < 16 and 0 <= y < 16:
            ip[x, y] = c
    src = img.copy()
    sp = src.load()
    for y in range(16):
        for x in range(16):
            if sp[x, y][3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < 16 and 0 <= ny < 16 and sp[nx, ny][3]:
                    ip[x, y] = OL
                    break
    img.save(os.path.join(OUT, name))


def main():
    px = {}
    blade(px, 3, 12, 9)
    spark(px, 11, 4)
    finish(px, 'keen_edge.png')
    px = {}
    blade(px, 3, 13, 9)
    blade(px, 12, 13, 9, flip=True)
    finish(px, 'twin_blades.png')


if __name__ == '__main__':
    main()
