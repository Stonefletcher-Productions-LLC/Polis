"""Draw the Pet resource art for the Cuteness Pack. Run with Python and Pillow.

Two sheets, both laid out as the game's loaders read them (init.resources.Sprite
and init.sprite.UI.IconMaker): the left half is the picture, the right half its
normal map.

Resource sheet, 244x94, 16 px tiles on a 22 px pitch:
  column 0: the carried item (straight, then diagonal) and a colour sample;
  columns 1-4: the item on the ground or in stock, as a pile of 1, 4, 9 and 16,
  with four variants of each.
Icon sheet, 72x36: one 24 px picture.
"""
from math import sqrt
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

ASSETS = Path(__file__).resolve().parent / "CutenessPack/V71/assets/sprite"
BLUE, RED, GREEN, PURPLE = "#000084", "#ff0000", "#4cff00", "#b200ff"
FLAT = (128, 128, 255, 255)

# Kept dark: the game lights resources brightly, and pale straw glows on a bench.
WICKER = ("#4a2a14", "#633a1c", "#7a4a22")
STRAW = ("#8a6734", "#7a5a2c")
# Fur, ear and tail colours of each pet, matching the pack's jackrabbit and calf.
FURS = (
    ("#cfb287", "#4a3628", "#efe6d2"),
    ("#9c7f58", "#3d2c21", "#efe6d2"),
    ("#dcc79d", "#7d6349", "#efe6d2"),
    ("#b06e37", "#5e3618", "#e0b170"),
)


def basket(columns, rows, first):
    """A wicker basket seen from above with columns x rows pets sitting in straw."""
    width, height = 2 + columns * 4 + 1, 2 + rows * 6 + 1
    image = Image.new("RGBA", (width, height))
    for y in range(height):
        for x in range(width):
            rim = x in (0, width - 1) or y in (0, height - 1)
            colour = WICKER[(x + y) % 2 + (0 if rim else 1)] if rim else STRAW[(x * 3 + y) % 2]
            image.putpixel((x, y), colour_of(colour))
    for row in range(rows):
        for column in range(columns):
            fur, ear, tail = FURS[(first + column + row * columns) % len(FURS)]
            x, y = 2 + column * 4, 2 + row * 6
            for dx, dy, colour in ((0, 0, ear), (2, 0, ear), (0, 1, fur), (1, 1, fur), (2, 1, fur),
                                   (0, 2, fur), (1, 2, fur), (2, 2, fur), (0, 3, fur), (1, 3, fur),
                                   (2, 3, fur), (1, 4, tail)):
                image.putpixel((x + dx, y + dy), colour_of(colour))
    return image


def colour_of(text):
    return tuple(int(text[i:i+2], 16) for i in (1, 3, 5)) + (255,)


def tile(picture, turn=0):
    """Centre a picture in a 16 px tile, with a normal map that bevels its edge."""
    diffuse = Image.new("RGBA", (16, 16))
    diffuse.paste(picture, ((16 - picture.width) // 2, (16 - picture.height) // 2))
    if turn:
        diffuse = diffuse.rotate(turn, Image.NEAREST)
    normal = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if not diffuse.getpixel((x, y))[3]:
                continue
            def solid(i, j):
                return 0 <= i < 16 and 0 <= j < 16 and diffuse.getpixel((i, j))[3]
            nx = (0 if solid(x - 1, y) else -1) + (0 if solid(x + 1, y) else 1)
            ny = (0 if solid(x, y - 1) else -1) + (0 if solid(x, y + 1) else 1)
            normal.putpixel((x, y), (128 + 60 * nx, 128 + 60 * ny, 255 if not (nx or ny) else 225, 255))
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
    sample = Image.new("RGBA", (16, 16), colour_of(FURS[0][0]))
    place(0, 2, (sample, Image.new("RGBA", (16, 16), FLAT)), GREEN)
    place(0, 3, (None, None), GREEN)
    piles = ((1, 1), (2, 1), (2, 2), (3, 2))
    for row, (columns, rows) in enumerate(piles):
        for variant in range(4):
            place(1 + variant, row, tile(basket(columns, rows, variant)), RED)
    return image


def icon_sheet():
    """A hare's face with a red bow, painted large and shrunk to 24 px with hard edges."""
    zoom, size = 8, 24
    big = Image.new("RGBA", (size * zoom, size * zoom))
    draw = ImageDraw.Draw(big)

    def oval(colour, x, y, rx, ry):
        draw.ellipse(((x - rx) * zoom, (y - ry) * zoom, (x + rx) * zoom, (y + ry) * zoom), fill=colour)

    def shape(colour, *points):
        draw.polygon([(x * zoom, y * zoom) for x, y in points], fill=colour)

    for x in (8.2, 15.8):
        oval("#b3966f", x, 6.6, 2.5, 6.0)
        oval("#dba393", x, 7.4, 1.1, 4.2)
        shape("#2a211d", (x - 2.2, 3.4), (x - 1.2, 1.2), (x, 0.5), (x + 1.2, 1.2), (x + 2.2, 3.4))
    oval("#b3966f", 12, 14.6, 7.6, 6.6)
    oval("#d0b48a", 12, 13.6, 6.2, 4.8)
    oval("#f5ead0", 12, 17.4, 4.6, 3.2)
    for x in (8.4, 15.6):
        oval("#1a1310", x, 13.6, 1.5, 1.6)
        oval("#fffbee", x - 0.5, 12.9, 0.5, 0.5)
    oval("#c98d80", 12, 16.2, 1.2, 0.9)
    shape("#c8323c", (11.2, 21.4), (6.6, 19.4), (6.6, 23.6))
    shape("#c8323c", (12.8, 21.4), (17.4, 19.4), (17.4, 23.6))
    oval("#8f1f2a", 12, 21.5, 1.4, 1.4)

    small = big.resize((size, size), Image.BOX)
    alpha = small.getchannel("A").point(lambda a: 255 if a >= 128 else 0)
    bump = alpha.filter(ImageFilter.GaussianBlur(1.8))
    diffuse, normal = Image.new("RGBA", small.size), Image.new("RGBA", small.size)
    for y in range(size):
        for x in range(size):
            if not alpha.getpixel((x, y)):
                continue
            r, g, b, a = small.getpixel((x, y))
            # Un-premultiply the edge pixels that BOX blended with empty space.
            diffuse.putpixel((x, y), tuple(min(255, round(c * 255 / a)) for c in (r, g, b)) + (255,))
            def at(i, j):
                return bump.getpixel((min(size - 1, max(0, i)), min(size - 1, max(0, j)))) / 255
            nx, ny = -(at(x+1, y) - at(x-1, y)) * 0.7, -(at(x, y+1) - at(x, y-1)) * 0.7
            length = sqrt(nx*nx + ny*ny + 1)
            normal.putpixel((x, y), (round(128 + 127*nx/length), round(128 + 127*ny/length),
                                     round(128 + 127/length), 255))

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
