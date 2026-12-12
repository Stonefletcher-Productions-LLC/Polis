"""Generate the Bluebell and Wood Anemone Drift sprites and menu icon."""

from pathlib import Path

from PIL import Image, ImageDraw


# Coordinates are on the native 16-pixel tile grid. The wider drifts taper at
# the ends and leave gaps between groups so paving or soil shows through.
LAYOUTS = (
    (
        ((5, 8, 1), (11, 12, -1)),
        ((11, 6), (5, 12)),
    ),
    (
        ((6, 18, 1), (14, 13, -1), (22, 12, -1), (26, 17, -1),
         (13, 24, 1), (22, 23, 1)),
        ((5, 21), (12, 17), (20, 16), (26, 21), (16, 25)),
    ),
    (
        ((7, 25, 1), (13, 21, 1), (21, 21, -1), (25, 16, 1),
         (33, 17, -1), (42, 20, -1), (37, 26, -1), (28, 27, 1),
         (14, 32, 1), (23, 34, -1), (33, 35, -1)),
        ((5, 28), (12, 26), (20, 24), (27, 20), (36, 19), (41, 24),
         (31, 30), (24, 29), (17, 34), (33, 37)),
    ),
)


def bluebell_leaves(draw, x, y, lean):
    draw.polygon(
        [(x - 4 * lean, y - 2), (x - lean, y - 1), (x, y + 2),
         (x - 2 * lean, y + 1)],
        fill="#394b34",
    )
    draw.polygon(
        [(x, y + 2), (x + 2 * lean, y), (x + 5 * lean, y + 1),
         (x + 2 * lean, y + 3)],
        fill="#495b37",
    )
    draw.line([(x, y + 1), (x + 2 * lean, y + 1), (x + 4 * lean, y + 1)], fill="#687650")
    draw.line([(x - 3 * lean, y - 1), (x - lean, y), (x, y + 1)], fill="#61744b")


def bells(draw, x, y, lean):
    draw.line(
        [(x, y + 1), (x - lean, y - 3), (x, y - 6), (x + 2 * lean, y - 7),
         (x + 4 * lean, y - 6)],
        fill="#8b9566",
    )
    draw.line([(x, y - 4), (x + 2 * lean, y - 3)], fill="#64794c")
    for px, py in ((x + 4 * lean, y - 5), (x + 2 * lean, y - 2)):
        draw.polygon(
            [(px - lean, py), (px, py - 1), (px + lean, py),
             (px + 2 * lean, py + 2), (px - lean, py + 2)],
            fill="#514481",
        )
        draw.line([(px, py), (px + lean, py + 1)], fill="#8971c6")
        draw.line([(px - lean, py + 2), (px + lean, py + 2)], fill="#b29be3")


def anemone_leaves(draw, x, y):
    draw.polygon(
        [(x - 4, y + 1), (x - 3, y - 1), (x - 1, y), (x, y + 2),
         (x + 2, y + 1), (x + 4, y + 2), (x + 2, y + 3),
         (x, y + 3), (x - 2, y + 2)],
        fill="#46573a",
    )
    draw.point((x - 3, y + 1), fill="#77845c")
    draw.point((x + 2, y + 2), fill="#77845c")


def anemone(draw, x, y):
    draw.line([(x - 2, y), (x + 2, y)], fill="#e7e4cf")
    draw.line([(x, y - 2), (x, y + 2)], fill="#e7e4cf")
    draw.point((x + 1, y - 1), fill="#e7e4cf")
    draw.point((x - 1, y + 1), fill="#d0ccb9")
    draw.point((x, y), fill="#af8c4b")


def save_atlas(tiles, sprite_dir):
    size = tiles * 16
    diffuse = Image.new("RGBA", (size, size))
    draw = ImageDraw.Draw(diffuse)
    bluebells, anemones = LAYOUTS[tiles - 1]
    for plant in bluebells:
        bluebell_leaves(draw, *plant)
    for plant in anemones:
        anemone_leaves(draw, *plant)
    for plant in bluebells:
        bells(draw, *plant)
    for plant in anemones:
        anemone(draw, *plant)

    gutter = 3 if tiles == 1 else 6
    panel = size + 2 * gutter
    normal = Image.new("RGBA", diffuse.size, (128, 128, 255, 0))
    normal.putalpha(diffuse.getchannel("A"))
    atlas = Image.new("RGBA", (2 * panel, panel))
    atlas.paste(diffuse, (gutter, gutter))
    atlas.paste(normal, (panel + gutter, gutter))
    atlas.save(sprite_dir / f"{tiles}x{tiles}" / "CUTENESS_BLUEBELL_DRIFT.png", optimize=True)


def save_icon(sprite_dir):
    diffuse = Image.new("RGBA", (32, 32))
    draw = ImageDraw.Draw(diffuse)
    stem = [(8, 28), (10, 23), (11, 15), (14, 8), (18, 4), (23, 4), (26, 7)]
    draw.line(stem, fill="#53613d", width=3)
    draw.line(stem, fill="#a0ad68")
    draw.polygon([(8, 28), (6, 22), (3, 18), (3, 23), (6, 27)], fill="#647844")
    draw.polygon([(8, 28), (12, 22), (19, 19), (17, 24), (12, 28)], fill="#76894a")
    draw.line([(9, 27), (13, 24), (17, 21)], fill="#9fac65")

    for x, y in ((25, 8), (19, 11), (15, 16)):
        draw.line([(x - 3, y - 2), (x, y)], fill="#899a5b", width=2)
        draw.polygon(
            [(x, y), (x + 2, y), (x + 3, y + 2), (x + 3, y + 4),
             (x + 5, y + 6), (x - 2, y + 6), (x - 1, y + 4), (x - 1, y + 2)],
            fill="#665195",
        )
        draw.line([(x, y + 1), (x + 1, y + 3), (x + 1, y + 4)], fill="#a489db")
        draw.line([(x - 1, y + 5), (x + 3, y + 5)], fill="#c4a9ef")
        draw.point((x + 1, y + 6), fill="#c4a9ef")

    normal = Image.new("RGBA", diffuse.size, (128, 128, 255, 0))
    normal.putalpha(diffuse.getchannel("A"))
    atlas = Image.new("RGBA", (88, 44), "#ff0000")
    guide = ImageDraw.Draw(atlas)
    for offset, layer in ((0, diffuse), (44, normal)):
        guide.rectangle((offset + 1, 1, offset + 42, 42), fill="#000084")
        atlas.paste(layer, (offset + 6, 6))
    path = sprite_dir / "icon/32/cuteness/CutenessBluebellDrift.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    atlas.save(path, optimize=True)


def main():
    sprite_dir = Path(__file__).resolve().parent / "CutenessPack/V71/assets/sprite"
    for tiles in (1, 2, 3):
        save_atlas(tiles, sprite_dir / "game")
    save_icon(sprite_dir)


if __name__ == "__main__":
    main()
