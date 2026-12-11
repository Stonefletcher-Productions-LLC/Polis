"""Generate the three native sprite sizes for the stained-glass mosaic."""

from pathlib import Path

from PIL import Image, ImageDraw


def draw_rosette():
    glass = Image.new("RGBA", (48, 48))
    draw = ImageDraw.Draw(glass)
    draw.polygon(
        [(13, 1), (34, 1), (46, 13), (46, 34), (34, 46), (13, 46), (1, 34), (1, 13)],
        fill="#66574b",
    )
    draw.polygon(
        [(13, 3), (34, 3), (44, 13), (44, 34), (34, 44), (13, 44), (3, 34), (3, 13)],
        fill="#a18d71",
    )
    draw.polygon(
        [(14, 5), (33, 5), (42, 14), (42, 33), (33, 42), (14, 42), (5, 33), (5, 14)],
        fill="#383631",
    )

    # Draw one quadrant and rotate it around the shared center. Separate sheets
    # preserve the same design and rotation behavior at each placement size.
    for turn in range(4):
        def pane(color, points):
            mapped = []
            for x, y in points:
                for _ in range(turn):
                    x, y = 47 - y, x
                mapped.append((x, y))
            draw.polygon(mapped, fill=color)

        # Sapphire border panes, with a small piece of green glass in every corner.
        pane("#37586b", [(14, 6), (23, 6), (21, 9), (14, 9), (10, 13), (7, 13)])
        pane("#466f7d", [(7, 14), (10, 14), (10, 21), (6, 23), (6, 15)])
        pane("#578872", [(14, 10), (19, 10), (16, 14), (11, 16), (11, 14)])
        # A vermilion ribbon and a darker pane turn between the eight petals.
        pane("#994e42", [(13, 17), (16, 15), (20, 19), (16, 22), (11, 21)])
        pane("#b36b50", [(13, 17), (16, 15), (18, 17), (15, 19)])
        pane("#4c777b", [(7, 23), (11, 22), (15, 23), (14, 25), (7, 26)])
        # Diagonal and cardinal petals alternate around the amber center.
        pane("#619695", [(13, 12), (18, 13), (22, 20), (20, 22), (13, 18), (12, 14)])
        pane("#87aaa1", [(13, 13), (17, 14), (20, 18), (16, 17)])
        pane("#c99552", [(23, 9), (26, 14), (25, 18), (23, 21), (21, 18), (20, 14)])
        pane("#e4b975", [(23, 10), (23, 18), (21, 15), (21, 13)])

    draw.polygon([(23, 19), (28, 23), (24, 28), (19, 24)], fill="#39352e")
    draw.polygon([(23, 21), (26, 23), (24, 26), (21, 24)], fill="#dab67c")
    draw.point((23, 22), fill="#f1d7a5")
    return glass


def draw_small_rosette():
    # The smallest stamp simplifies the outer ribbon into four bright accent panes.
    palette = {
        ".": (0, 0, 0, 0),
        "#": "#383631",
        "s": "#a18d71",
        "b": "#37586b",
        "g": "#78a099",
        "r": "#a65c49",
        "a": "#d8a75f",
        "l": "#ebc889",
    }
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
    glass = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(glass)
    for y, row in enumerate(quadrant):
        for x, pixel in enumerate(row):
            for px in (x, 15 - x):
                for py in (y, 15 - y):
                    draw.point((px, py), fill=palette[pixel])
    for point in ((7, 7), (8, 7), (7, 8), (8, 8)):
        draw.point(point, fill=palette["l"])
    return glass


def save_atlas(glass, tiles, sprite_dir):
    side = glass.width
    # The game's single-tile sheets use a three-pixel gutter on each side.
    # Its multi-tile sheets use a six-pixel gutter.
    gutter = 3 if tiles == 1 else 6
    panel = side + 2 * gutter
    normal = Image.new("RGBA", glass.size, (128, 128, 255, 0))
    normal.putalpha(glass.getchannel("A"))
    atlas = Image.new("RGBA", (2 * panel, panel))
    atlas.paste(glass, (gutter, gutter))
    atlas.paste(normal, (panel + gutter, gutter))
    output = sprite_dir / f"{tiles}x{tiles}" / "CUTENESS_GLASS.png"
    output.parent.mkdir(parents=True, exist_ok=True)
    atlas.save(output, optimize=True)


def main():
    sprite_dir = Path(__file__).resolve().parent / "CutenessPack/V71/assets/sprite/game"
    large = draw_rosette()
    save_atlas(draw_small_rosette(), 1, sprite_dir)
    save_atlas(large.resize((32, 32), Image.Resampling.BOX), 2, sprite_dir)
    save_atlas(large, 3, sprite_dir)


if __name__ == "__main__":
    main()
