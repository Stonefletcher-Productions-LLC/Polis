"""Draw the Pet resource art for the Cuteness Pack. Run with Python and Pillow.

Two sheets, both laid out as the game's loaders read them (init.resources.Sprite
and init.sprite.UI.IconMaker): the left half is the picture, the right half its
normal map.

Resource sheet, 244x94, 16 px tiles on a 22 px pitch:
  column 0: the carried item (straight, then diagonal) and a colour sample;
  columns 1-4: the item on the ground or in stock, as a pile of 1, 4, 9 and 16,
  with four variants of each.
Icon sheet, 72x36: one 24 px picture.

Like vanilla's resources (Livestock's crates, for one), every pixel is lit from
the upper left, the edges facing away from the light fall dark, and grain runs
through the wicker and straw. The icon is drawn with the animal icons' Sculpt.
"""
from math import sqrt
from pathlib import Path

from PIL import Image, ImageDraw

from draw_animals import ICON_MATERIALS, Sculpt, blend, noise

ASSETS = Path(__file__).resolve().parent / "CutenessPack/V71/assets/sprite"
BLUE, RED, GREEN, PURPLE = "#000084", "#ff0000", "#4cff00", "#b200ff"
FLAT = (128, 128, 255, 255)

# Ramps run dark to light; shadows lean cool, lights warm. The straw stays a mid
# tone so the pets, pale or ginger, stand out against it: at settlement zoom in the
# game a pet only a step lighter than its straw disappeared into the basket, and
# near-black ears left a 3 px face mostly dark, so the ears are a deeper fur tone.
WICKER = ("#22120b", "#3a2112", "#56331a", "#744824", "#8f5f31")
STRAW = ("#33240f", "#4c3718", "#654c22", "#7e622e", "#977a3e")
# Fur ramp, ear colour and chin colour of each pet, after the pack's jackrabbit and calf.
FURS = (
    (("#7a6248", "#a88a64", "#d0b488", "#ecd6ae", "#faecd0"), "#8a6c4c", "#fff8ea"),
    (("#5a4434", "#86694e", "#ac8e6c", "#ceb28c", "#e6d0ac"), "#6e5440", "#f4ead6"),
    (("#6e5e4c", "#a08a70", "#cab496", "#e8d8b8", "#f8eed6"), "#94785c", "#fff8ea"),
    (("#7a3c18", "#b0602a", "#dc8838", "#f0ac58", "#fad08a"), "#9a4c22", "#fdeac8"),
)
PET = (
    "e.e",
    "lmm",
    "kmk",
    "mnm",
    "ccc",
)


def colour_of(text):
    return tuple(int(text[i:i+2], 16) for i in (1, 3, 5)) + (255,)


def basket(columns, rows, first):
    """A wicker basket seen from above with columns x rows pets sitting in straw.

    Returns the picture and a height field for its normal map.
    """
    width, height = 2 + columns * 4 + 1, 2 + rows * 6 + 1
    image = Image.new("RGBA", (width, height))
    heights = {}
    for y in range(height):
        for x in range(width):
            grain = noise(x, y, first + 3)
            if x in (0, width - 1) or y in (0, height - 1):
                # The rim: lit on its top and left side, shaded on the bottom and right, woven in pairs.
                tone = 0.55 + (0.25 if x == 0 or y == 0 else -0.25) + (0.12 if (x + y) % 2 else -0.08)
                if (x, y) in ((0, height - 1), (width - 1, 0)):
                    tone = 0.45
                if (x, y) == (width - 1, height - 1):
                    tone = 0.0
                heights[x, y] = 2.0
                image.putpixel((x, y), blend(WICKER, tone + 0.1 * grain) + (255,))
            else:
                # Straw in the shadow of the rim on the top and left.
                tone = 0.55 + 0.2 * grain - (0.3 if x == 1 or y == 1 else 0)
                heights[x, y] = 0.6 + 0.2 * grain
                image.putpixel((x, y), blend(STRAW, tone) + (255,))
    for row in range(rows):
        for column in range(columns):
            fur, ear, chin = FURS[(first + column + row * columns) % len(FURS)]
            left, top = 2 + column * 4, 2 + row * 6
            # Each pet throws a shadow on the straw below and to its right.
            for dx, dy in ((3, 1), (3, 2), (3, 3), (3, 4), (1, 5), (2, 5), (3, 5)):
                x, y = left + dx, top + dy
                if (x, y) in heights and heights[x, y] < 1:
                    r, g, b, a = image.getpixel((x, y))
                    image.putpixel((x, y), (r * 3 // 5, g * 3 // 5, b * 3 // 5, a))
            for dy, line in enumerate(PET):
                for dx, key in enumerate(line):
                    if key == ".":
                        continue
                    x, y = left + dx, top + dy
                    side = (1 - dx) * 0.12 + (2 - dy) * 0.08
                    colour = {
                        "e": colour_of(ear)[:3],
                        "l": blend(fur, 0.9),
                        "m": blend(fur, 0.55 + side + 0.08 * noise(x, y, first)),
                        "k": (18, 12, 10),
                        "n": (190, 118, 108),
                        "c": tuple(c * (4 if dx == 2 else 5) // 5 for c in colour_of(chin)[:3]),
                    }[key]
                    heights[x, y] = 1.6 + (0.6 if 0 < dy < 4 and dx == 1 else 0.2 if dy else 0.4)
                    image.putpixel((x, y), colour + (255,))
    return image, heights


def tile(picture, turn=0):
    """Centre a picture in a 16 px tile, with a normal map from its height field."""
    image, heights = picture
    shift = ((16 - image.width) // 2, (16 - image.height) // 2)
    diffuse = Image.new("RGBA", (16, 16))
    diffuse.paste(image, shift)
    relief = Image.new("L", (16, 16))
    for (x, y), h in heights.items():
        relief.putpixel((x + shift[0], y + shift[1]), round(h * 100))
    if turn:
        diffuse = diffuse.rotate(turn, Image.NEAREST)
        relief = relief.rotate(turn, Image.NEAREST)
    normal = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if not diffuse.getpixel((x, y))[3]:
                continue

            def at(i, j):
                return relief.getpixel((min(15, max(0, i)), min(15, max(0, j)))) / 100

            nx, ny = -(at(x + 1, y) - at(x - 1, y)) * 0.6, -(at(x, y + 1) - at(x, y - 1)) * 0.6
            length = sqrt(nx * nx + ny * ny + 1)
            normal.putpixel((x, y), (round(128 + 127 * nx / length), round(128 + 127 * ny / length),
                                     round(128 + 127 / length), 255))
    return diffuse, normal


def resource_sheet():
    image = Image.new("RGBA", (244, 94), BLUE)
    draw = ImageDraw.Draw(image)

    def place(column, row, pair, guide):
        x = 6 + 22 * column + (6 if column else 0)
        y = 6 + 22 * row
        for offset, layer in zip((0, 122), pair):
            draw.rectangle((offset + x - 5, y - 5, offset + x + 20, y + 20), fill=guide)
            draw.rectangle((offset + x, y, offset + x + 15, y + 15), fill=(255, 255, 255, 0))
            if layer:
                image.paste(layer, (offset + x, y))

    one = basket(1, 1, 0)
    place(0, 0, tile(one), GREEN)
    place(0, 1, tile(one, 45), GREEN)
    sample = Image.new("RGBA", (16, 16), colour_of(FURS[0][0][2]))
    place(0, 2, (sample, Image.new("RGBA", (16, 16), FLAT)), GREEN)
    place(0, 3, (None, None), GREEN)
    piles = ((1, 1), (2, 1), (2, 2), (3, 2))
    for row, (columns, rows) in enumerate(piles):
        for variant in range(4):
            place(1 + variant, row, tile(basket(columns, rows, variant)), RED)
    return image


# A pet's face is seen from the front, so it takes the light more evenly than the hare's profile.
# Its base tone sits above the hare's: beside vanilla's resource icons in the game it read as muddy.
ICON = dict(ICON_MATERIALS,
            pet=ICON_MATERIALS["hare"][:1] + (0.72, 0.70, 0.09, ((0.0, 1.0), 0.08)),
            bow=(("#3e0a14", "#6e1420", "#9c202c", "#c4343a", "#de5a52", "#ef8a78"), 0.64, 0.80, 0.05, None))


def icon_sheet():
    """A hare's face with a red bow, built at 24 px like the animal icons."""
    p = Sculpt(24, 73, ICON)
    for side in (-1, 1):
        ear = [(12 + side * 3.6, 9.6), (12 + side * 4.2, 5), (12 + side * 4.4, 0.6)]
        p.taper("pet", ear, (4.6, 3.2), lift=0.7, soft=1.0)
        inner = [(12 + side * 3.6, 9), (12 + side * 4.2, 5), (12 + side * 4.4, 2.4)]
        p.taper("earinner", inner, (1.8, 1.2), lift=-0.2, soft=0.6)
        p.taper("eartip", [(12 + side * 4.3, 2.4), (12 + side * 4.4, 0.4)], (3.4, 2.2), lift=0.7, soft=0.6)
    p.oval("pet", (12, 14.4), 7.6, 6.4, lift=1.6, soft=2.4)
    p.oval("cream", (12, 17.6), 4.6, 2.9, lift=0.6, soft=1.4)
    for side in (-1, 1):
        p.oval("pet", (12 + side * 4.2, 16.6), 2.4, 2, lift=0.5, soft=1.2)
    # The bow under the chin.
    p.shape("bow", (11.4, 20.6), (6.6, 18.4), (6.2, 20.6), (6.8, 23), lift=0.8, soft=1.0)
    p.shape("bow", (12.6, 20.6), (17.4, 18.4), (17.8, 20.6), (17.2, 23), lift=0.8, soft=1.0)
    p.oval("bow", (12, 20.7), 1.6, 1.5, lift=0.9, soft=0.6)
    # Big dark eyes with a glint, a pink nose and a split lip.
    for x in (8, 15):
        p.dot("#0e0a09", (x, 13), (x + 1, 13), (x, 14), (x + 1, 14), (x, 15))
        p.dot("#5a3a22", (x + 1, 15))
        p.dot("#f6f1e6", (x, 13))
    p.dot("#c27a70", (11, 16), (12, 16))
    p.dot("#7a4a42", (11, 17), (12, 17))
    p.dot("#5a1018", (12, 21), (11, 21))
    p.dot("#f0907e", (11, 20))
    diffuse, normal = p.finish()

    image = Image.new("RGBA", (72, 36), BLUE)
    draw = ImageDraw.Draw(image)
    for offset, layer in ((0, diffuse), (36, normal)):
        draw.rectangle((offset + 1, 1, offset + 34, 34), fill=RED)
        draw.rectangle((offset + 2, 2, offset + 33, 33), fill=PURPLE)
        draw.rectangle((offset + 6, 6, offset + 29, 29), fill=(0, 0, 0, 0))
        image.paste(layer, (offset + 6, 6))
    return image


def main():
    for folder, picture in (("resource", resource_sheet()), ("icon/24/resource", icon_sheet())):
        file = ASSETS / folder / "CutenessPet.png"
        file.parent.mkdir(parents=True, exist_ok=True)
        picture.save(file, optimize=True)


if __name__ == "__main__":
    main()
