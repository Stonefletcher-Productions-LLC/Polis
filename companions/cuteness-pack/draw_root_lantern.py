"""Generate the Root Lantern's four flame frames at each native monument size."""

from pathlib import Path

from PIL import Image, ImageDraw


def draw_roots():
    image = Image.new("RGBA", (48, 48))
    draw = ImageDraw.Draw(image)
    draw.polygon(
        [(6, 30), (10, 20), (9, 13), (15, 10), (20, 5), (26, 6), (29, 13),
         (38, 9), (41, 14), (38, 20), (43, 26), (39, 33), (41, 39),
         (34, 41), (28, 38), (23, 43), (17, 40), (12, 41), (8, 36)],
        fill="#4e4538",
    )
    draw.polygon(
        [(9, 31), (13, 22), (11, 14), (16, 12), (21, 8), (25, 8), (29, 16),
         (37, 12), (39, 14), (35, 20), (40, 26), (36, 32), (39, 38),
         (34, 39), (28, 35), (22, 41), (17, 37), (13, 39)],
        fill="#786448",
    )
    for line in (
        [(11, 34), (15, 28), (16, 21), (13, 14)],
        [(32, 38), (30, 31), (32, 22), (38, 15)],
        [(23, 37), (21, 29), (24, 24)],
        [(18, 16), (20, 12), (23, 11)],
    ):
        draw.line(line, fill="#9c8058", width=2)
    draw.line([(16, 15), (20, 11), (24, 12)], fill="#75835d", width=2)
    draw.line([(31, 35), (35, 35), (37, 38)], fill="#6e7e54", width=2)
    for x, y in ((12, 23), (16, 35), (32, 32), (36, 17), (36, 35), (23, 10)):
        draw.point((x, y), fill="#8f8d60")
    draw.polygon(
        [(18, 20), (22, 15), (28, 15), (32, 21), (31, 28),
         (27, 33), (21, 32), (17, 27), (17, 22)],
        fill="#564437",
    )
    draw.line([(18, 26), (20, 30), (25, 32), (29, 29)], fill="#9b7755")
    draw.polygon(
        [(20, 21), (23, 17), (27, 17), (30, 22), (29, 27),
         (26, 30), (22, 29), (19, 26)],
        fill="#925136",
    )
    return image


def flame_frame(roots, lean, rise):
    image = roots.copy()
    draw = ImageDraw.Draw(image)
    draw.polygon(
        [(21, 25), (22, 21), (24 + lean, 20 - rise), (26, 22), (28, 24),
         (27, 27), (23, 28), (21, 27)],
        fill="#d18848",
    )
    draw.polygon(
        [(23, 25), (24 + lean, 23 - rise), (26, 24), (26, 26), (24, 27)],
        fill="#efbd70",
    )
    draw.line([(21, 21), (21, 27)], fill="#5a4435")
    draw.line([(27, 20), (27, 28)], fill="#604736")
    draw.line([(19, 25), (29, 25)], fill="#654937")
    return image


def save_atlas(frames, tiles, sprite_dir):
    size = tiles * 16
    gutter = 3 if tiles == 1 else 6
    panel = size + 2 * gutter
    sheet_width = panel * len(frames)
    atlas = Image.new("RGBA", (2 * sheet_width, panel))
    for index, frame in enumerate(frames):
        diffuse = frame.resize((size, size), Image.Resampling.NEAREST)
        normal = Image.new("RGBA", diffuse.size, (128, 128, 255, 0))
        normal.putalpha(diffuse.getchannel("A"))
        x = index * panel + gutter
        atlas.paste(diffuse, (x, gutter))
        atlas.paste(normal, (sheet_width + x, gutter))
    atlas.save(sprite_dir / f"{tiles}x{tiles}" / "CUTENESS_ROOT_LANTERN.png", optimize=True)


def main():
    sprite_dir = Path(__file__).resolve().parent / "CutenessPack/V71/assets/sprite/game"
    roots = draw_roots()
    frames = [flame_frame(roots, lean, rise) for lean, rise in ((-1, 0), (0, 2), (1, 0), (0, 1))]
    for size in (1, 2, 3):
        save_atlas(frames, size, sprite_dir)


if __name__ == "__main__":
    main()
