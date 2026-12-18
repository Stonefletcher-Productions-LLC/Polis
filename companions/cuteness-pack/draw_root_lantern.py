"""Generate the Root Lantern's four flame frames at each native monument size.

The knot of roots and the lantern are painted first as a material map at 48 px and
reduced to each size the same way as before, so every sheet keeps its silhouette.
Each size is then shaded from that map: the roots mound up from their edges with raised
ridges and bark grain running out from the centre, the lantern's glass bulges inside an
iron cage, and the flame's glow spills onto the nearby bark.
"""

import math
from pathlib import Path

from PIL import Image, ImageDraw

from deco_shading import (bevel, blur, cavity, clamp, distance_inside, encode_normal,
                          hex_keys, ids_from_image, key_light, ramp, surface_normals,
                          ValueNoise, white_noise)

BARK, RIDGE, MOSS, CAGE, LIP, GLASS, FLAME, CORE, BAR = range(1, 10)
CENTRE = (24.0, 23.5)

# The game multiplies the sprite by the scene light and the lantern casts no light of its own,
# so the bark sits near the value of vanilla's wooden furniture rather than in deep shadow.
BARK_RAMP = hex_keys((0.0, "#1c1719"), (0.2, "#3c302c"), (0.45, "#6a5442"),
                     (0.7, "#977a5a"), (0.88, "#b99b74"), (1.0, "#d6bd95"))
MOSS_RAMP = hex_keys((0.0, "#151d14"), (0.35, "#384a28"), (0.6, "#617a3e"),
                     (0.85, "#8fa058"), (1.0, "#b8bd78"))
IRON = hex_keys((0.0, "#111114"), (0.4, "#33302e"), (0.7, "#625950"), (1.0, "#9e917c"))
BRASS = hex_keys((0.0, "#22160e"), (0.4, "#64462a"), (0.7, "#a87c45"), (1.0, "#dcb878"))
GLOW = hex_keys((0.0, "#4a2214"), (0.35, "#94441c"), (0.6, "#d0772e"),
                (0.8, "#eeac56"), (1.0, "#fde2a2"))
FIRE = hex_keys((0.0, "#b5521e"), (0.5, "#e59440"), (1.0, "#fbe7b0"))
WARM = (226, 140, 60)

# (lean, rise, glow) for each of the four flicker frames.
FRAMES = ((-1, 0, 0.92), (0, 2, 1.06), (1, 0, 0.96), (0, 1, 1.0))


def root_material_map():
    image = Image.new("L", (48, 48), 0)
    draw = ImageDraw.Draw(image)
    draw.polygon(
        [(6, 30), (10, 20), (9, 13), (15, 10), (20, 5), (26, 6), (29, 13),
         (38, 9), (41, 14), (38, 20), (43, 26), (39, 33), (41, 39),
         (34, 41), (28, 38), (23, 43), (17, 40), (12, 41), (8, 36)],
        fill=BARK,
    )
    for line in (
        [(11, 34), (15, 28), (16, 21), (13, 14)],
        [(32, 38), (30, 31), (32, 22), (38, 15)],
        [(23, 37), (21, 29), (24, 24)],
        [(18, 16), (20, 12), (23, 11)],
    ):
        draw.line(line, fill=RIDGE, width=2)
    draw.line([(16, 15), (20, 11), (24, 12)], fill=MOSS, width=2)
    draw.line([(31, 35), (35, 35), (37, 38)], fill=MOSS, width=2)
    for x, y in ((12, 23), (16, 35), (32, 32), (36, 17), (36, 35), (23, 10)):
        draw.point((x, y), fill=MOSS)
    draw.polygon(
        [(18, 20), (22, 15), (28, 15), (32, 21), (31, 28),
         (27, 33), (21, 32), (17, 27), (17, 22)],
        fill=CAGE,
    )
    draw.line([(18, 26), (20, 30), (25, 32), (29, 29)], fill=LIP)
    draw.polygon(
        [(20, 21), (23, 17), (27, 17), (30, 22), (29, 27),
         (26, 30), (22, 29), (19, 26)],
        fill=GLASS,
    )
    return image


def frame_material_map(roots, lean, rise):
    image = roots.copy()
    draw = ImageDraw.Draw(image)
    draw.polygon(
        [(21, 25), (22, 21), (24 + lean, 20 - rise), (26, 22), (28, 24),
         (27, 27), (23, 28), (21, 27)],
        fill=FLAME,
    )
    draw.polygon(
        [(23, 25), (24 + lean, 23 - rise), (26, 24), (26, 26), (24, 27)],
        fill=CORE,
    )
    draw.line([(21, 21), (21, 27)], fill=BAR)
    draw.line([(27, 20), (27, 28)], fill=BAR)
    draw.line([(19, 25), (29, 25)], fill=BAR)
    return image


def shade(material, glow, seed):
    size = material.width
    scale = size / 48
    lift = 0.5 + 0.5 * scale
    ids = ids_from_image(material)
    opaque = [i != 0 for i in ids]
    to_outside = distance_inside(opaque, size)
    lantern = [i in (CAGE, LIP, GLASS, FLAME, CORE, BAR) for i in ids]
    to_lantern_edge = distance_inside(lantern, size)
    glass = [i in (GLASS, FLAME, CORE, BAR) for i in ids]
    to_glass_edge = distance_inside(glass, size)
    ridge = [i == RIDGE for i in ids]
    to_ridge_edge = distance_inside(ridge, size)
    to_ridge = distance_inside([not r for r in ridge], size)

    grain = ValueNoise(seed)
    knots = ValueNoise(seed + 1)
    fuzz = ValueNoise(seed + 2)
    white = white_noise(seed + 3, size)
    flame_x, flame_y = 24.5, 23.5

    height = []
    groove = []
    for y in range(size):
        for x in range(size):
            k = y * size + x
            i = ids[k]
            u, v = (x + 0.5) / scale, (y + 0.5) / scale
            angle = math.atan2(v - CENTRE[1], u - CENTRE[0])
            radius = math.hypot(u - CENTRE[0], v - CENTRE[1])
            # Bark grain runs outward along the roots: fast across them, slow along them.
            g = grain(angle * 14.0 + 1.2 * knots(u / 7, v / 7), radius / 6.0)
            groove.append(g)
            if not i:
                height.append(0.0)
                continue
            # Each root is a rounded strand swelling around its ridge line; the hollows
            # between strands drop toward the ground.
            strand = math.exp(-to_ridge[k] / (3.0 * scale + 0.5))
            h = bevel(to_outside[k], 5 * scale + 1) * lift * (1.6 + 1.8 * strand)
            h += 0.7 * lift * g
            if i == RIDGE:
                h += 0.8 * lift * bevel(to_ridge_edge[k], 1.0 * scale + 0.5)
            elif i == MOSS:
                h += 0.35 * lift + 0.2 * fuzz(u, v)
            elif lantern[k]:
                # The lantern sits down in a hollow of the knot, its glass bulging.
                h = 2.2 * lift + 0.8 * lift * bevel(to_lantern_edge[k], 1.5 * scale + 0.5)
                if glass[k]:
                    h += 2.0 * lift * bevel(to_glass_edge[k], 3.5 * scale + 0.5)
                if i == BAR:
                    h += 0.5 * lift
            height.append(h)
    soft = blur(height, size, 1, passes=1)
    height = [s if o else 0.0 for s, o in zip(soft, opaque)]
    normals = surface_normals(height, size, opaque, strength=1.0)
    hollow = cavity(height, size, max(1, round(2.5 * scale)))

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
            dark = clamp(hollow[k] / (1.2 * scale + 0.3), 0.0, 1.3) * (0.45 + 0.55 * scale)
            reach = math.hypot(u - flame_x, v - flame_y)
            spill = glow * clamp(1.0 - (reach - 6.0) / 9.0) ** 2
            if i in (BARK, RIDGE):
                t = 0.5 + 0.55 * light - 0.55 * dark + 0.22 * groove[k] + 0.05 * white[k]
                t += 0.16 * math.exp(-to_ridge[k] / (2.0 * scale + 0.5))
                rgb = ramp(BARK_RAMP, t)
            elif i == MOSS:
                t = 0.58 + 0.5 * light - 0.4 * dark + 0.12 * fuzz(u * 1.5, v * 1.5)
                t += 0.06 * white[k]
                rgb = ramp(MOSS_RAMP, t)
            elif i in (CAGE, BAR):
                t = 0.42 + 0.6 * light - 0.35 * dark + 0.06 * white[k]
                rgb = ramp(IRON, t)
                spill *= 1.3
            elif i == LIP:
                t = 0.58 + 0.6 * light - 0.3 * dark + 0.05 * white[k]
                rgb = ramp(BRASS, t)
            elif i == GLASS:
                # Lit from inside: brightest beside the flame, darker toward the cage.
                t = glow * (0.95 - reach / 9.0) + 0.25 * light + 0.04 * white[k]
                rgb = ramp(GLOW, t)
                spill = 0.0
            else:
                t = (0.55 if i == FLAME else 0.92) * glow + 0.06 * white[k]
                rgb = ramp(FIRE, t)
                spill = 0.0
            if spill > 0:
                f = 0.35 * spill
                rgb = tuple(int(round(c + (w * (0.35 + 0.65 * c / 255) - c) * f))
                            for c, w in zip(rgb, WARM))
            colour.append(rgb + (255,))
            normal_pixels.append(encode_normal(n) + (255,))
    diffuse = Image.new("RGBA", (size, size))
    diffuse.putdata(colour)
    normal = Image.new("RGBA", (size, size))
    normal.putdata(normal_pixels)
    return diffuse, normal


def save_atlas(frames, tiles, sprite_dir):
    size = tiles * 16
    gutter = 3 if tiles == 1 else 6
    panel = size + 2 * gutter
    sheet_width = panel * len(frames)
    atlas = Image.new("RGBA", (2 * sheet_width, panel))
    for index, (material, glow) in enumerate(frames):
        diffuse, normal = shade(material.resize((size, size), Image.Resampling.NEAREST),
                                glow, 2200 + 10 * tiles)
        x = index * panel + gutter
        atlas.paste(diffuse, (x, gutter))
        atlas.paste(normal, (sheet_width + x, gutter))
    atlas.save(sprite_dir / f"{tiles}x{tiles}" / "CUTENESS_ROOT_LANTERN.png", optimize=True)


def main():
    sprite_dir = Path(__file__).resolve().parent / "CutenessPack/V71/assets/sprite/game"
    roots = root_material_map()
    frames = [(frame_material_map(roots, lean, rise), glow) for lean, rise, glow in FRAMES]
    for size in (1, 2, 3):
        save_atlas(frames, size, sprite_dir)


if __name__ == "__main__":
    main()
