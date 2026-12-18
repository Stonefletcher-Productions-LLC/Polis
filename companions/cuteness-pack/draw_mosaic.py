"""Generate the three native sprite sizes for the stained-glass mosaic.

The rosette is painted first as a material map (stone rim, lead cames, panes of glass,
an amber boss). Each size is then shaded from that map: heights give the normal map and
the cavity darkening, and per-material ramps with grain give the colour. The glass is
kept muted so it sits on the game's warm ground and still reads as coloured glass.
"""

from pathlib import Path
import random

from PIL import Image, ImageDraw

from deco_shading import (STONE, bevel, blur, cavity, clamp, distance_inside, encode_normal,
                          hex_keys, ids_from_image, key_light, ramp, surface_normals,
                          ValueNoise, white_noise)

RIM, LEAD, BOSS_RING, BOSS = 1, 2, 3, 4
FIRST_PANE = 10

# Old leaded glass set in the ground: slate and grey blue-greens, with amber and vermilion as
# the accents. Judged in the game frame under neutral daylight beside a vanilla stone pool and
# decor floors; the rim uses the shared stone ramp from deco_shading.
LEAD_RAMP = hex_keys((0.0, "#121216"), (0.4, "#2c2c33"), (0.72, "#55535a"), (1.0, "#8f8a80"))
GLASS = {
    "sapphire": hex_keys((0.0, "#111820"), (0.35, "#26343f"), (0.62, "#3d5260"),
                         (0.85, "#5d7480"), (1.0, "#8a9fa6")),
    "teal": hex_keys((0.0, "#101a1a"), (0.35, "#243b39"), (0.62, "#3a5a55"),
                     (0.85, "#5a7c74"), (1.0, "#8aa89c")),
    "green": hex_keys((0.0, "#121a0f"), (0.35, "#2b3d26"), (0.62, "#455c3b"),
                      (0.85, "#677e56"), (1.0, "#98a87e")),
    "red": hex_keys((0.0, "#24100f"), (0.35, "#5c2019"), (0.62, "#953524"),
                    (0.85, "#bc5a38"), (1.0, "#dc9066")),
    "amber": hex_keys((0.0, "#24160b"), (0.35, "#674017"), (0.62, "#a56f28"),
                      (0.85, "#c99a44"), (1.0, "#e8c886")),
}

# Panes of one quadrant (rotated four times): family, brightness offset, outline.
# "Light" panes lie over their darker neighbour as the brighter streak of the same glass.
QUADRANT_PANES = (
    ("sapphire", 0.00, [(14, 6), (23, 6), (21, 9), (14, 9), (10, 13), (7, 13)]),
    ("sapphire", 0.08, [(7, 14), (10, 14), (10, 21), (6, 23), (6, 15)]),
    ("green", 0.02, [(14, 10), (19, 10), (16, 14), (11, 16), (11, 14)]),
    ("red", 0.00, [(13, 17), (16, 15), (20, 19), (16, 22), (11, 21)]),
    ("red", 0.12, [(13, 17), (16, 15), (18, 17), (15, 19)]),
    ("teal", -0.04, [(7, 23), (11, 22), (15, 23), (14, 25), (7, 26)]),
    ("teal", 0.04, [(13, 12), (18, 13), (22, 20), (20, 22), (13, 18), (12, 14)]),
    ("teal", 0.16, [(13, 13), (17, 14), (20, 18), (16, 17)]),
    ("amber", 0.00, [(23, 9), (26, 14), (25, 18), (23, 21), (21, 18), (20, 14)]),
    ("amber", 0.14, [(23, 10), (23, 18), (21, 15), (21, 13)]),
)
OUTER = [(13, 1), (34, 1), (46, 13), (46, 34), (34, 46), (13, 46), (1, 34), (1, 13)]
INNER = [(14, 5), (33, 5), (42, 14), (42, 33), (33, 42), (14, 42), (5, 33), (5, 14)]


def large_material_map():
    """Material ids at 48 px plus each pane id's (family, brightness offset)."""
    image = Image.new("L", (48, 48), 0)
    draw = ImageDraw.Draw(image)
    draw.polygon(OUTER, fill=RIM)
    draw.polygon(INNER, fill=LEAD)
    panes = {}
    next_id = FIRST_PANE
    for turn in range(4):
        for family, offset, points in QUADRANT_PANES:
            mapped = []
            for x, y in points:
                for _ in range(turn):
                    x, y = 47 - y, x
                mapped.append((x, y))
            draw.polygon(mapped, fill=next_id)
            panes[next_id] = (family, offset)
            next_id += 1
    draw.polygon([(23, 19), (28, 23), (24, 28), (19, 24)], fill=BOSS_RING)
    draw.polygon([(23, 21), (26, 23), (24, 26), (21, 24)], fill=BOSS)
    return image, panes


def small_material_map():
    """The 16 px stamp keeps its own simplified design, mirrored from one quadrant."""
    quadrant = (
        "....ssss",
        "...ssbbb",
        "..ssbg#b",
        ".ssbr#gg",
        "ssb#rgg#",
        "sbg#gg#a",
        "sb#gg#al",
        "sbbg#aa#",
    )
    codes = {".": 0, "#": LEAD, "s": RIM, "b": FIRST_PANE, "g": FIRST_PANE + 1,
             "r": FIRST_PANE + 2, "a": FIRST_PANE + 3, "l": FIRST_PANE + 4}
    panes = {FIRST_PANE: ("sapphire", 0.0), FIRST_PANE + 1: ("teal", 0.06),
             FIRST_PANE + 2: ("red", 0.04), FIRST_PANE + 3: ("amber", 0.0),
             FIRST_PANE + 4: ("amber", 0.14)}
    image = Image.new("L", (16, 16), 0)
    for y, row in enumerate(quadrant):
        for x, code in enumerate(row):
            for px in (x, 15 - x):
                for py in (y, 15 - y):
                    image.putpixel((px, py), codes[code])
    for point in ((7, 7), (8, 7), (7, 8), (8, 8)):
        image.putpixel(point, BOSS)
    return image, panes


def medium_material_map(large):
    """32 px ids: nearest ids, with every pixel the old box-filtered sheet covered kept opaque."""
    ids = large.resize((32, 32), Image.Resampling.NEAREST)
    covered = large.point(lambda v: 255 if v else 0).resize((32, 32), Image.Resampling.BOX)
    for y in range(32):
        for x in range(32):
            if covered.getpixel((x, y)) and not ids.getpixel((x, y)):
                ids.putpixel((x, y), RIM)
    return ids


def shade(material, panes, seed):
    size = material.width
    scale = size / 48
    # Relief shrinks less than the sprite, so the small stamps keep readable form.
    lift = 0.5 + 0.5 * scale
    ids = ids_from_image(material)
    opaque = [i != 0 for i in ids]
    rnd = random.Random(seed)
    pane_shift = {pid: rnd.uniform(-0.05, 0.05) for pid in panes}

    def is_pane(i):
        return i >= FIRST_PANE

    # Distance to the nearest change of material (pane edges count; a light streak on
    # the same glass does not, so streaks stay inside one bevelled pane).
    edge = []
    for y in range(size):
        for x in range(size):
            here = ids[y * size + x]
            different = False
            for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                there = ids[ny * size + nx] if 0 <= nx < size and 0 <= ny < size else 0
                if is_pane(here) and is_pane(there):
                    if panes[here][0] != panes[there][0]:
                        different = True
                elif here != there:
                    different = True
            edge.append(different)
    to_edge = distance_inside([not e for e in edge], size)
    to_rim_edge = distance_inside([i == RIM for i in ids], size)
    to_boss_edge = distance_inside([i == BOSS for i in ids], size)

    ripple = ValueNoise(seed + 1)
    streak = ValueNoise(seed + 2)
    grain = ValueNoise(seed + 3)
    white = white_noise(seed + 4, size)

    height = []
    for y in range(size):
        for x in range(size):
            i = ids[y * size + x]
            u, v = (x + 0.5) / scale, (y + 0.5) / scale
            if i == RIM:
                h = 2.6 * lift * bevel(to_rim_edge[y * size + x], 2.2 * scale + 0.5)
                h += 0.12 * grain(u / 2.5, v / 2.5)
            elif i == LEAD:
                h = 1.5 * lift
            elif i == BOSS_RING:
                h = 1.8 * lift
            elif i == BOSS:
                h = 1.8 * lift + 1.4 * lift * bevel(to_boss_edge[y * size + x], 2.0 * scale + 0.5)
            elif i:
                h = 0.5 * lift * bevel(to_edge[y * size + x], 2.5 * scale + 0.5)
                h += 0.25 * ripple(u / 3.0, v / 3.0)
            else:
                h = 0.0
            height.append(h)
    soft = blur(height, size, 1, passes=1)
    height = [s if o else 0.0 for s, o in zip(soft, opaque)]
    normals = surface_normals(height, size, opaque, strength=1.0)
    hollow = cavity(height, size, max(1, round(2 * scale)))

    colour = []
    normal_pixels = []
    for y in range(size):
        for x in range(size):
            k = y * size + x
            i = ids[k]
            if not i:
                colour.append((0, 0, 0, 0))
                normal_pixels.append((128, 128, 255, 0))
                continue
            u, v = (x + 0.5) / scale, (y + 0.5) / scale
            n = normals[k]
            light = key_light(n)
            # Small stamps are mostly edges, so their cavities darken less.
            dark = clamp(hollow[k] / (1.4 * scale + 0.3), 0.0, 1.2) * (0.4 + 0.6 * scale)
            if i == RIM:
                t = 0.68 + 0.5 * light - 0.4 * dark
                t += 0.06 * white[k] + 0.08 * grain(u / 2.0, v / 2.0)
                if white[k] > 0.93:
                    t -= 0.16  # chipped, weathered pits in the stone
                rgb = ramp(STONE, t)
            elif i in (LEAD, BOSS_RING):
                t = 0.42 + 0.6 * light - 0.3 * dark + 0.05 * white[k]
                rgb = ramp(LEAD_RAMP, t)
            elif i == BOSS:
                t = 0.78 + 0.7 * light - 0.2 * dark + 0.04 * white[k]
                rgb = ramp(GLASS["amber"], t)
            else:
                family, offset = panes[i]
                t = 0.64 + offset + pane_shift[i] + 0.35 * light - 0.35 * dark
                t += 0.04 * white[k] + 0.07 * streak((u + v) / 2.2, (u - v) / 9.0)
                if white[k] > 0.97:
                    t += 0.12  # seeds (small bubbles) in the antique glass
                rgb = ramp(GLASS[family], t)
            colour.append(rgb + (255,))
            normal_pixels.append(encode_normal(n) + (255,))
    diffuse = Image.new("RGBA", (size, size))
    diffuse.putdata(colour)
    normal = Image.new("RGBA", (size, size))
    normal.putdata(normal_pixels)
    return diffuse, normal


def save_atlas(diffuse, normal, tiles, sprite_dir):
    side = diffuse.width
    # The game's single-tile sheets use a three-pixel gutter on each side.
    # Its multi-tile sheets use a six-pixel gutter.
    gutter = 3 if tiles == 1 else 6
    panel = side + 2 * gutter
    atlas = Image.new("RGBA", (2 * panel, panel))
    atlas.paste(diffuse, (gutter, gutter))
    atlas.paste(normal, (panel + gutter, gutter))
    output = sprite_dir / f"{tiles}x{tiles}" / "CUTENESS_GLASS.png"
    output.parent.mkdir(parents=True, exist_ok=True)
    atlas.save(output, optimize=True)


def main():
    sprite_dir = Path(__file__).resolve().parent / "CutenessPack/V71/assets/sprite/game"
    large, panes = large_material_map()
    small, small_panes = small_material_map()
    save_atlas(*shade(small, small_panes, 1101), 1, sprite_dir)
    save_atlas(*shade(medium_material_map(large), panes, 1102), 2, sprite_dir)
    save_atlas(*shade(large, panes, 1103), 3, sprite_dir)


if __name__ == "__main__":
    main()
