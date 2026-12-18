"""Generate the Rain Chimes sprites and original mono bell sound.

The basin, beam and bells are painted first as a material map at 48 px and reduced to
each size the same way as before, so every sheet keeps its silhouette. Each size is then
shaded from that map: a rounded stone rim, wet walls falling to the water, rings spreading
from where the bells drip, a grained wooden beam and cast bronze bells whose verdigris
shares the water's hue. The beam and bells cast a short shadow on the basin.
"""

from array import array
import math
from math import exp, pi, sin
from pathlib import Path
import sys
import wave

from PIL import Image, ImageDraw

from deco_shading import (STILL_WATER, STONE as SHARED_STONE, bevel, blur, cavity, clamp, distance_inside, encode_normal,
                          hex_keys, ids_from_image, key_light, ramp, surface_normals,
                          ValueNoise, white_noise)

STONE, WALL, WATER, RIPPLE, BEAM, POST, HANGER, BELL, LIP, CLAPPER = range(1, 11)

# The rim is the shared stone and the water the shared still water (deco_shading); the wet
# walls sit between them, so the bronze bells stand out against a dark basin.
STONE_RAMP = SHARED_STONE
WET_STONE = hex_keys((0.0, "#15181c"), (0.35, "#2f3537"), (0.65, "#525853"),
                     (1.0, "#7e8276"))
WATER_RAMP = STILL_WATER
WOOD = hex_keys((0.0, "#1a1210"), (0.35, "#4a3424"), (0.62, "#7b5b3d"),
                (0.85, "#a8845a"), (1.0, "#caa978"))
BRONZE = hex_keys((0.0, "#22140e"), (0.3, "#5a361c"), (0.55, "#9a672e"),
                  (0.78, "#c99447"), (0.92, "#e6bf70"), (1.0, "#f6e0a8"))
VERDIGRIS = (104, 150, 128)


def chimes_material_map(count):
    image = Image.new("L", (48, 48), 0)
    p = ImageDraw.Draw(image)
    p.polygon([(10, 12), (34, 12), (42, 22), (39, 37), (33, 43), (14, 43), (6, 35), (5, 22)],
              fill=STONE)
    p.polygon([(13, 17), (31, 17), (37, 24), (34, 34), (30, 38), (16, 38), (11, 33), (10, 24)],
              fill=WALL)
    p.polygon([(14, 19), (30, 19), (35, 25), (32, 33), (29, 36), (17, 36), (13, 32), (12, 25)],
              fill=WATER)
    p.line([(10, 33), (16, 39), (31, 39), (36, 34)], fill=STONE, width=2)
    p.line([(16, 31), (20, 29), (27, 29), (31, 31)], fill=RIPPLE, width=2)
    p.line([(21, 33), (26, 33)], fill=RIPPLE)
    p.line([(20, 26), (24, 25), (29, 26)], fill=RIPPLE)
    # The beam keeps its old five-pixel footprint where it stands clear of the basin;
    # over the rim it narrows to a three-pixel timber with the stone showing below it.
    footprint = Image.new("L", (48, 48), 0)
    ImageDraw.Draw(footprint).line([(8, 15), (19, 10), (30, 10), (38, 15)], fill=255, width=5)
    for y in range(48):
        for x in range(48):
            if footprint.getpixel((x, y)) and not image.getpixel((x, y)):
                image.putpixel((x, y), BEAM)
    p.line([(8, 14), (19, 9), (30, 9), (38, 14)], fill=BEAM, width=3)
    for x, y in ((8, 15), (38, 15)):
        p.rectangle((x - 2, y - 2, x + 2, y + 3), fill=POST)
    bells = {1: [(23, 12, 6, 11)], 2: [(17, 13, 4, 8), (29, 12, 5, 10)],
             3: [(13, 15, 3, 7), (23, 11, 4, 9), (33, 15, 3, 7)]}
    # In the game the bells read as one bronze clutter while they overlapped the beam, so they
    # hang a few pixels lower, clear of it and over the water, on longer cords.
    drop = 3
    for x, y, w, h in bells[count]:
        p.line([(x, 10), (x, y + drop + 5)], fill=HANGER, width=2)
        y += drop
        p.polygon([(x - 2, y + 4), (x + 2, y + 4), (x + w, y + h), (x + w, y + h + 2),
                   (x - w, y + h + 2), (x - w, y + h)], fill=BELL)
        p.line([(x - w + 1, y + h), (x + w - 1, y + h)], fill=LIP)
        p.point((x, y + h + 3), fill=CLAPPER)
    return image


def shade(material, seed):
    size = material.width
    scale = size / 48
    lift = 0.5 + 0.5 * scale
    ids = ids_from_image(material)
    opaque = [i != 0 for i in ids]
    basin = [i in (STONE, WALL, WATER, RIPPLE) for i in ids]
    stone = [i == STONE for i in ids]
    to_stone_edge = distance_inside(stone, size)
    from_stone = distance_inside([not s for s in stone], size)
    beam = [i in (BEAM, POST) for i in ids]
    to_beam_edge = distance_inside(beam, size)
    bell = [i in (BELL, LIP) for i in ids]
    to_bell_edge = distance_inside(bell, size)

    grain = ValueNoise(seed)
    rings = ValueNoise(seed + 1)
    patina = ValueNoise(seed + 2)
    white = white_noise(seed + 3, size)
    drip_x, drip_y = 23.5, 29.5

    height = []
    for y in range(size):
        for x in range(size):
            k = y * size + x
            i = ids[k]
            u, v = (x + 0.5) / scale, (y + 0.5) / scale
            if i == STONE:
                h = 2.8 * lift * bevel(to_stone_edge[k], 2.5 * scale + 0.5)
                h += 0.15 * grain(u / 2.0, v / 2.0)
            elif i == WALL:
                h = 0.5 * lift + 1.6 * lift * clamp(1.0 - from_stone[k] / (2.0 * scale + 0.5))
            elif i in (WATER, RIPPLE):
                r = math.hypot(u - drip_x, (v - drip_y) * 1.5)
                h = 0.5 * lift + 0.18 * lift * math.sin(r * 1.3) * clamp(1.2 - r / 14)
                if i == RIPPLE:
                    h += 0.15 * lift
                h += 0.06 * rings(u / 2, v / 2)
            elif i in (BEAM, POST):
                h = (6.0 if i == BEAM else 6.6) * lift
                h += 1.2 * lift * bevel(to_beam_edge[k], 1.8 * scale + 0.5)
            elif i == HANGER:
                h = 6.0 * lift
            elif i in (BELL, LIP):
                h = 4.2 * lift + 1.6 * lift * bevel(to_bell_edge[k], 2.5 * scale + 0.5)
            elif i == CLAPPER:
                h = 3.4 * lift
            else:
                h = 0.0
            height.append(h)
    soft = blur(height, size, 1, passes=1)
    # Soften each surface but keep the tall steps (beam and bells over the basin) sharp.
    height = [(s if abs(s - h) <= 0.8 * lift else h) if o else 0.0
              for s, h, o in zip(soft, height, opaque)]
    normals = surface_normals(height, size, opaque, strength=1.0, max_step=1.2 * lift)
    # Occlusion from the basin's own relief only; the cast shadow below covers the beam.
    hollow = cavity([min(h, 3.0 * lift) for h in height], size, max(1, round(2 * scale)))

    # A short cast shadow from the beam and bells, down and to the right of them.
    reach = max(1, round(2.5 * scale))
    shadow = [0.0] * (size * size)
    for y in range(size):
        for x in range(size):
            k = y * size + x
            if not basin[k]:
                continue
            for step in range(1, reach + 1):
                sx, sy = x - (step + 1) // 2, y - step
                if 0 <= sx < size and 0 <= sy < size:
                    if height[sy * size + sx] - height[k] > 1.6 * lift + 0.3 * step:
                        shadow[k] = max(shadow[k], 1.0 - 0.25 * (step - 1))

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
            dark = clamp(hollow[k] / (1.4 * scale + 0.3), 0.0, 1.2) * (0.45 + 0.55 * scale)
            dark += 0.22 * shadow[k]
            if i == STONE:
                t = 0.64 + 0.5 * light - 0.45 * dark
                t += 0.06 * white[k] + 0.08 * grain(u / 1.7, v / 1.7)
                if white[k] > 0.94:
                    t -= 0.15
                rgb = ramp(STONE_RAMP, t)
            elif i == WALL:
                t = 0.55 + 0.4 * light - 0.5 * dark + 0.06 * white[k]
                rgb = ramp(WET_STONE, t)
            elif i in (WATER, RIPPLE):
                # Deeper and darker under the walls, a pale sky sheen across the middle.
                depth = clamp(1.0 - from_stone[k] / (4.0 * scale + 0.5))
                t = 0.64 - 0.18 * depth + 0.55 * light - 0.45 * dark
                t += 0.04 * white[k] + 0.05 * rings(u / 3, v / 1.2)
                if i == RIPPLE:
                    t += 0.14
                rgb = ramp(WATER_RAMP, t)
            elif i in (BEAM, POST):
                t = 0.62 + 0.6 * light - 0.4 * dark + 0.04 * white[k]
                t += 0.12 * grain(u / 7.0, v * 1.4) if i == BEAM else 0.1 * grain(u * 1.4, v / 5)
                rgb = ramp(WOOD, t)
            elif i == HANGER:
                t = 0.4 + 0.4 * light + 0.05 * white[k]
                rgb = ramp(WOOD, t)
            else:
                t = 0.6 + 0.85 * light - 0.45 * dark + 0.04 * white[k]
                if i == LIP:
                    t += 0.22
                elif i == CLAPPER:
                    t = 0.22
                rgb = ramp(BRONZE, t)
                green = clamp((patina(u / 1.6, v / 1.6) - 0.15) * 2.5) * 0.7
                if i == BELL and green > 0:
                    rgb = tuple(int(round(c + (g * (0.45 + 0.7 * t) - c) * green))
                                for c, g in zip(rgb, VERDIGRIS))
            colour.append(tuple(max(0, min(255, c)) for c in rgb) + (255,))
            normal_pixels.append(encode_normal(n) + (255,))
    diffuse = Image.new("RGBA", (size, size))
    diffuse.putdata(colour)
    normal = Image.new("RGBA", (size, size))
    normal.putdata(normal_pixels)
    return diffuse, normal


def save_sprite(diffuse, normal, size, output):
    side = size * 16
    gutter = 3 if size == 1 else 6
    panel = side + 2 * gutter
    atlas = Image.new("RGBA", (panel * 2, panel))
    atlas.paste(diffuse, (gutter, gutter))
    atlas.paste(normal, (panel + gutter, gutter))
    atlas.save(output, optimize=True)


def save_sound(output):
    rate = 22050
    duration = 1.6
    # Inharmonic partials and progressively shorter upper modes give the bell its strike and tail.
    partials = ((487, 0.33, 2.4), (966, 0.20, 3.5), (1313, 0.13, 5.7),
                (2131, 0.08, 9.5), (3069, 0.05, 21.0))
    samples = array("h")
    for index in range(int(rate * duration)):
        time = index / rate
        envelope = min(1.0, time / 0.004, (duration - time) / 0.08)
        signal = sum(amplitude * exp(-decay * time) * sin(2 * pi * frequency * time)
                     for frequency, amplitude, decay in partials)
        samples.append(round(24000 * envelope * signal))
    if sys.byteorder != "little":
        samples.byteswap()
    output.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(output), "wb") as wav:
        wav.setparams((1, 2, rate, 0, "NONE", "not compressed"))
        wav.writeframes(samples.tobytes())


def main():
    assets = Path(__file__).resolve().parent / "CutenessPack/V71/assets"
    for size in (1, 2, 3):
        side = size * 16
        material = chimes_material_map(size).resize((side, side), Image.Resampling.NEAREST)
        diffuse, normal = shade(material, 3300 + size)
        save_sprite(diffuse, normal, size,
                    assets / f"sprite/game/{size}x{size}/CUTENESS_RAIN_CHIMES.png")
    save_sound(assets / "audio/mono/cuteness/RainBell.wav")


if __name__ == "__main__":
    main()
