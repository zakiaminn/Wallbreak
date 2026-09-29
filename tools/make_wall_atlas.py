# builds assets/wall_atlas.png: a 4x4 grid of 64px wall pieces, one per neighbour
# bitmask (N=1, E=2, S=4, W=8). piece m sits at row m/4, column m%4.
# arms go all the way to the tile edge so neighbouring walls join up.
#
#   python3 tools/make_wall_atlas.py

import random
from PIL import Image

T = 64            # tile size
LO, HI = 12, 52   # wall body spans these pixels, so walls are 40px thick
FACE = 8          # height of the darker front face at the bottom of the wall

OUTLINE = (20, 21, 24, 255)
TOP = (74, 79, 88, 255)
TOP_LIGHT = (104, 110, 121, 255)
SEAM = (52, 56, 63, 255)
FRONT = (40, 42, 48, 255)
FRONT_DARK = (30, 31, 36, 255)
RIVET = (132, 138, 148, 255)
ACCENT = (224, 138, 44, 255)


def shape(mask):
    inside = [[False] * T for _ in range(T)]
    for y in range(T):
        for x in range(T):
            core = LO <= x < HI and LO <= y < HI
            n = mask & 1 and LO <= x < HI and y < LO
            e = mask & 2 and x >= HI and LO <= y < HI
            s = mask & 4 and LO <= x < HI and y >= HI
            w = mask & 8 and x < LO and LO <= y < HI
            inside[y][x] = bool(core or n or e or s or w)
    return inside


def piece(mask, rng):
    img = Image.new("RGBA", (T, T), (0, 0, 0, 0))
    px = img.load()
    inside = shape(mask)

    def solid(x, y):
        # off the tile counts as solid where an arm continues into the next tile,
        # so there's no outline drawn across the join
        if x < 0: return bool(mask & 8) and LO <= y < HI
        if x >= T: return bool(mask & 2) and LO <= y < HI
        if y < 0: return bool(mask & 1) and LO <= x < HI
        if y >= T: return bool(mask & 4) and LO <= x < HI
        return inside[y][x]

    for y in range(T):
        for x in range(T):
            if not inside[y][x]:
                continue
            if not (solid(x - 1, y) and solid(x + 1, y) and solid(x, y - 1) and solid(x, y + 1)):
                px[x, y] = OUTLINE
                continue
            # distance down to the bottom edge of the wall decides the front face
            below = 0
            while below < FACE and solid(x, y + below + 1):
                below += 1
            if below < FACE and not (y + below + 1 >= T and mask & 4):
                c = FRONT_DARK if below < 2 else FRONT
            elif not solid(x, y - 2):
                c = TOP_LIGHT
            else:
                c = TOP
            # a bit of grit so it doesn't look flat
            if c in (TOP, FRONT) and rng.random() < 0.08:
                c = tuple(max(0, v - 8) for v in c[:3]) + (255,)
            px[x, y] = c

    # plate seams across the arms, rivets on the core, orange marker in the middle
    if mask & 1: _hline(px, inside, LO, HI, LO - 1)
    if mask & 4: _hline(px, inside, LO, HI, HI)
    if mask & 8: _vline(px, inside, LO - 1, LO, HI - FACE)
    if mask & 2: _vline(px, inside, HI, LO, HI - FACE)
    for rx, ry in ((LO + 4, LO + 4), (HI - 5, LO + 4), (LO + 4, HI - FACE - 5), (HI - 5, HI - FACE - 5)):
        px[rx, ry] = RIVET
        px[rx + 1, ry + 1] = OUTLINE
    for x in range(30, 34):
        px[x, 27] = ACCENT
        px[x, 28] = ACCENT
    return img


def _hline(px, inside, x0, x1, y):
    for x in range(x0 + 1, x1 - 1):
        if inside[y][x] and px[x, y] not in (OUTLINE, FRONT, FRONT_DARK):
            px[x, y] = SEAM


def _vline(px, inside, x, y0, y1):
    for y in range(y0 + 1, y1):
        if inside[y][x] and px[x, y] != OUTLINE:
            px[x, y] = SEAM


if __name__ == "__main__":
    rng = random.Random(3)
    atlas = Image.new("RGBA", (T * 4, T * 4), (0, 0, 0, 0))
    for m in range(16):
        atlas.paste(piece(m, rng), ((m % 4) * T, (m // 4) * T))
    atlas.save("assets/wall_atlas.png")
    print("wrote assets/wall_atlas.png")
