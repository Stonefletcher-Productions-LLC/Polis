"""Draw native sprite sheets for the poppy and cornflower verge."""

from pathlib import Path
from random import Random

from PIL import Image, ImageDraw


SPRITE = "CUTENESS_POPPY_VERGE"
VARIANTS = 4
LEAVES = ("#34432c", "#425235", "#566747", "#687a51")
POPPY = {"s": "#862f28", "p": "#b94835", "h": "#df714f", "c": "#422e28"}
CORNFLOWER = {"s": "#42567e", "p": "#627eaa", "h": "#8fa9d4", "c": "#3b4465"}
POPPY_SHAPE = (".hh..", "hppp.", "pcpps", ".psps", "..ss.")
CORNFLOWER_SHAPE = (".h.h.", "hp.ps", ".pcp.", "sp.ps", ".s.p.")
BUD_SHAPE = (".h.", "pcs", ".s.")


def draw_bloom(draw, x, y, palette, shape, turn):
    """Stamp a small irregular corolla with a dark center."""
    center = len(shape) // 2
    for dy, row in enumerate(shape, -center):
        for dx, pixel in enumerate(row, -center):
            if pixel == ".":
                continue
            rx, ry = -dx if turn & 1 else dx, -dy if turn & 2 else dy
            draw.point((x + rx, y + ry), fill=palette[pixel])


def draw_verge(tiles, variant):
    side = tiles * 16
    verge = Image.new("RGBA", (side, side))
    draw = ImageDraw.Draw(verge)
    rng = Random(713 + 435 * variant + tiles)
    flowers = []

    # An open scalloped edge follows the south of each stamp. Full blooms and
    # younger shoots sit in small groups, with bare ground between them.
    x = rng.randint(2, 3)
    cluster = 0
    while x < side - 2:
        y = side - rng.randint(6, 10 + tiles)
        blue = (cluster + variant) % 3 == 1
        flowers.append((x, y, blue, False))
        if x + 4 < side:
            flowers.append((x + rng.randint(2, 4), y + rng.choice((-3, 2, 3)),
                            not blue if cluster % 2 else blue, True))
        if tiles > 1 and x + 3 < side and rng.randrange(3) != 0:
            flowers.append((x + rng.randint(1, 3), y - rng.randint(5, 7),
                            not blue, rng.randrange(3) == 0))
        x += rng.randint(6, 10)
        cluster += 1

    # Carry shoots up to the ends so adjacent stamps share the same loose edge.
    for x in (0, side - 1):
        y = side - rng.randint(7, 9)
        draw.line((x, y, x + (3 if x == 0 else -3), y + 2), fill=LEAVES[1])

    for x, y, _, bud in flowers:
        stem = (x + rng.randint(-1, 1), y + rng.randint(2, 4))
        draw.line((x, y, *stem), fill=LEAVES[0])
        for _ in range(2 if bud else 4):
            tip_x = stem[0] + rng.randint(-4, 4)
            tip_y = stem[1] + rng.randint(-3, 2)
            bend_x = (stem[0] + tip_x) // 2
            bend_y = (stem[1] + tip_y) // 2
            draw.polygon(
                [stem, (bend_x, bend_y - 1), (tip_x, tip_y), (bend_x - 1, bend_y + 1)],
                fill=rng.choice(LEAVES),
            )

    for x, y, blue, bud in sorted(flowers, key=lambda flower: flower[1]):
        palette = CORNFLOWER if blue else POPPY
        shape = CORNFLOWER_SHAPE if blue else POPPY_SHAPE
        if bud:
            shape = BUD_SHAPE
        draw_bloom(draw, x, y, palette, shape, rng.randrange(4))
    return verge


def save_atlas(tiles, sprite_dir):
    side = tiles * 16
    gutter = 3 if tiles == 1 else 6
    panel = side + 2 * gutter
    # Each row is one stable, randomly selected variant. The engine expects
    # all diffuse panels on the left and their matching normals on the right.
    atlas = Image.new("RGBA", (2 * panel, VARIANTS * panel))
    for variant in range(VARIANTS):
        verge = draw_verge(tiles, variant)
        normal = Image.new("RGBA", verge.size, (128, 128, 255))
        normal.putalpha(verge.getchannel("A"))
        y = variant * panel + gutter
        atlas.paste(verge, (gutter, y))
        atlas.paste(normal, (panel + gutter, y))
    atlas.save(sprite_dir / f"{tiles}x{tiles}" / f"{SPRITE}.png", optimize=True)


def save_icon(sprite_dir):
    icon = Image.new("RGBA", (32, 32))
    draw = ImageDraw.Draw(icon)
    draw.line([(14, 29), (17, 21), (15, 9)], fill="#526745", width=3)
    draw.line([(14, 29), (20, 23), (24, 17)], fill="#667c51", width=2)
    draw.polygon([(15, 27), (9, 25), (4, 19), (10, 20), (15, 23)], fill=LEAVES[2])
    draw.line((7, 21, 14, 25), fill=LEAVES[3])
    draw.polygon([(17, 27), (22, 24), (29, 23), (24, 27), (19, 28)], fill=LEAVES[2])
    draw.line((20, 26, 26, 24), fill=LEAVES[3])

    # The broad poppy petals and the cornflower's pointed rays stay distinct at 32 px.
    draw.polygon([(13, 8), (10, 3), (5, 4), (3, 8), (5, 12), (9, 13), (10, 17),
                  (15, 18), (20, 15), (21, 11), (19, 7), (17, 5)], fill=POPPY["s"])
    draw.polygon([(13, 8), (10, 4), (6, 5), (4, 8), (6, 11), (10, 12), (11, 16),
                  (15, 16), (19, 14), (19, 10), (17, 7)], fill=POPPY["p"])
    draw.line([(5, 8), (7, 6), (10, 5), (12, 8)], fill=POPPY["h"], width=2)
    draw.line([(15, 8), (17, 8), (18, 10)], fill=POPPY["h"])
    draw.ellipse((10, 9, 15, 13), fill=POPPY["c"])
    draw.point((12, 10), fill="#ca9868")
    draw.polygon([(24, 11), (25, 14), (28, 11), (28, 15), (30, 16), (27, 18),
                  (28, 22), (24, 20), (21, 22), (22, 18), (19, 17), (22, 15),
                  (21, 12)], fill=CORNFLOWER["p"])
    draw.line([(22, 14), (24, 16), (27, 14)], fill=CORNFLOWER["h"])
    draw.line((24, 18, 26, 20), fill=CORNFLOWER["h"])
    draw.rectangle((23, 16, 25, 18), fill=CORNFLOWER["c"])
    draw.point((24, 16), fill=CORNFLOWER["h"])

    # IconMaker expects a 32 px tile with 6 px gutters and paired normal data.
    normal = Image.new("RGBA", icon.size, (128, 128, 255))
    normal.putalpha(icon.getchannel("A"))
    sheet = Image.new("RGBA", (88, 44))
    sheet.paste(icon, (6, 6))
    sheet.paste(normal, (50, 6))
    sheet.save(sprite_dir / "icon/32" / f"{SPRITE}.png", optimize=True)


def main():
    sprite_dir = Path(__file__).resolve().parent / "CutenessPack/V71/assets/sprite"
    for tiles in (1, 2, 3):
        save_atlas(tiles, sprite_dir / "game")
    save_icon(sprite_dir)


if __name__ == "__main__":
    main()
