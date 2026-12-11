"""Draw the original Cuteness Pack pixel art. Run with Python and Pillow."""
from math import sqrt
from pathlib import Path

from PIL import Image, ImageDraw

ASSETS = Path(__file__).resolve().parent / "CutenessPack/V71/assets/sprite"
FRAME = 32
MARGIN = 6
STEP = FRAME + MARGIN
ROWS = (
    ("young", 0), ("young", -1), ("young", 1),
    ("adult", 0), ("adult", -1), ("adult", 1),
    ("rest", 0), ("graze", 0),
    ("remains", 0), ("remains", 1), ("decay", 0), ("bones", 0),
)
BLUE = "#0000ff"
RED = "#ff0000"
NORMAL = (128, 128, 255, 255)


class Pose:
    """Draw in animal-relative coordinates onto one 32 px frame."""

    def __init__(self, direction, scale=1):
        self.image = Image.new("RGBA", (FRAME, FRAME))
        self.draw = ImageDraw.Draw(self.image)
        self.fx, self.fy = direction
        self.scale = scale

    def point(self, forward, side, height=0):
        return (
            round(15.5 + self.scale * (forward * self.fx - side * self.fy)),
            round(19 + self.scale * (forward * self.fy + side * self.fx - height)),
        )

    def patch(self, color, *points):
        self.draw.polygon([self.point(*p) for p in points], fill=color)

    def limb(self, color, width, *points):
        self.draw.line([self.point(*p) for p in points], fill=color, width=width)

    def oval(self, color, center, rx, ry, outline=None):
        x, y = self.point(*center)
        rx = max(1, round(rx * self.scale))
        ry = max(1, round(ry * self.scale))
        self.draw.ellipse((x - rx, y - ry, x + rx, y + ry), fill=color, outline=outline)

    def dot(self, color, *point):
        self.draw.point(self.point(*point), fill=color)


def jackrabbit(p, state, stride):
    edge, umber, sand, gold, cream = "#352c27", "#8d6244", "#b98e62", "#d4ab77", "#e9d1a4"
    resting = state == "rest"
    rise = 0 if resting else 2
    head = 1 if state == "graze" else rise + 2

    for side in (-2, 2):
        step = stride if side < 0 else -stride
        p.limb(edge, 1, (-4, side, rise), (-5-step, side, 0), (-2-step, side, 0))
        p.limb(umber, 1, (3, side, rise+1), (4+step, side, 0), (5+step, side, 0))

    p.oval(edge, (-5.7, 0, rise+2), 2, 1)
    p.dot(cream, -6.7, 0, rise+2)
    p.patch(edge, (-6, -1, rise+1), (-5, -3, rise+2), (-1, -2, rise+3),
            (4, -1, rise+3), (6, 0, rise+2), (3, 2, rise+1), (-4, 3, rise))
    p.patch(sand, (-5, -1, rise+2), (-4, -2, rise+2), (2, -1, rise+3),
            (4, 0, rise+2), (2, 1, rise+1), (-4, 2, rise+1))
    p.oval(umber, (-3.6, 1, rise+1.5), 2.7, 2.3)
    p.oval(sand, (-3.8, 0.7, rise+2), 2.2, 1.6)
    p.limb(gold, 1, (-4, -0.7, rise+3), (-1, -0.6, rise+3.4), (2, 0, rise+3))
    p.limb(cream, 1, (0, 1.4, rise+1), (3, 0.8, rise+1.8))

    for side in (-1, 1):
        tip = head + (6 if side < 0 else 7)
        forward = 0 if resting or state == "graze" else 4.3
        p.limb(edge, 3, (4, side, head+1), (forward, side*3.2, tip))
        p.limb(gold, 1, (4, side, head+2), (forward, side*3.2, tip-2))
        p.limb("#a77065", 1, (4, side, head+2), (forward, side*2.8, tip-3))
    p.oval(umber, (4.7, 0, head), 3, 2, edge)
    p.oval(gold, (4.6, -0.4, head+0.7), 2, 1)
    p.oval(cream, (6.4, 0, head-0.5), 1.6, 1)
    p.dot(edge, 5.1, 1.0, head+1)
    p.dot(edge, 7.3, 0, head-0.5)


def highland(p, state, stride):
    edge, deep, rust, copper, gold = "#34231f", "#653628", "#a25632", "#c47443", "#df9457"
    rest = state == "rest"
    calf = state == "young"
    body = 0 if rest else 2
    head = 2 if state == "graze" else body + 3

    for side in (-3, 3):
        step = stride if side < 0 else -stride
        for forward, shift in [(-5.5, step), (4.5, -step)]:
            p.limb(edge, 3, (forward, side, body+1), (forward+shift, side, 0))
            p.limb(deep, 1, (forward, side, body+1), (forward+shift, side, 1))

    p.limb(edge, 1, (-7, 0, body+3), (-9, 0.5, body+1), (-9, 1, body-1))
    p.oval(deep, (-9, 1, body-1), 1, 1)
    p.patch(edge, (-8, -2, body+3), (-5, -4, body+4), (3, -4, body+4),
            (7, -2, body+3), (7, 3, body+1), (4, 4, body-1),
            (1, 4, body), (-1, 4, body-1), (-4, 4, body), (-7, 3, body-1), (-8, 1, body+1))
    p.patch(rust, (-7, -2, body+3), (-5, -3, body+4), (3, -3, body+4),
            (6, -2, body+3), (6, 3, body+1), (4, 3, body), (3, 2, body+1),
            (1, 3, body), (-1, 2, body+1), (-3, 3, body), (-5, 2, body+1), (-7, 2, body))
    p.patch(copper, (-7, -1, body+4), (-4, -2, body+5), (2, -2, body+5),
            (5, 0, body+4), (3, 2, body+3), (-5, 2, body+3))
    p.limb(gold, 1, (-6, -1, body+4.6), (-3, -1.5, body+5), (1, -1, body+5))
    for i in range(-5, 5, 2):
        p.limb(deep, 1, (i, 3, body+2), (i-0.7, 3.2, body+0.2))
        p.limb("#b26038", 1, (i, 1, body+4), (i-0.4, 2.1, body+2))

    span = 4 if calf else 8
    for side in (-1, 1):
        horn = [(5.8, 1.7*side, head+1), (5.4, (span-2)*side, head+0.2),
                (6.6, (span-1)*side, head+0.6), (7.0, span*side, head+1.6)]
        p.limb(edge, 3, *horn)
        p.limb("#d7bc91", 1, *horn)
        p.dot("#f3ddac", *horn[-1])

    p.oval(deep, (6, 0, head-0.7), 3, 3, edge)
    p.oval("#b08470", (7.9, 0, head-1.8), 2.5, 1.6)
    p.dot(edge, 8.5, 1, head-1.7)
    p.dot(edge, 8.5, -1, head-1.7)
    p.patch(copper, (4, -2, head+1), (6, -2.5, head+2), (8, -1, head+1),
            (7.8, 2, head-0.8), (6.8, 2, head+0.2), (6, 1, head-1),
            (5.3, 1, head+0.2), (4.5, 0, head-0.5), (4, -2, head+0.2))
    p.limb(gold, 1, (5, -1, head+1.9), (6.5, -0.2, head+1.4), (7, 1, head+0.6))
    p.dot(edge, 7, 2.1, head-0.5)


def remains(p, state, variant, cattle):
    size = 7 if cattle else 4
    bone, ivory, shade = "#ac987b", "#e4d5ac", "#4d3e38"
    if state in ("decay", "bones"):
        p.limb(shade, 3, (-size, 0), (size, 0))
        p.limb(bone, 1, (-size, 0), (size, 0))
        for forward in range(-size+1, size-1, 2):
            p.limb(ivory, 1, (forward, -1), (forward+0.5, 2))
        p.oval(bone, (size, 0, 0.5), 2, 1, shade)
        p.dot(shade, size, 0.5, 0.5)
        if state == "bones":
            return
    center = (0, 0, 0) if state == "decay" else (-1 if variant else 1, 0, 0)
    tone = "#71584b" if state == "decay" else ("#8b4938" if cattle else "#926c59")
    p.oval(shade, center, size-1, 3 if cattle else 2)
    p.oval(tone, (center[0], -0.5, 1), size-2, 2 if cattle else 1)
    if state == "remains":
        p.dot("#c69671", center[0], 0, 1)


def frame(draw_animal, state, stride, direction, icon=False):
    scale = 1.16 if icon else 0.7 if state == "young" else 1
    pose = Pose(direction, scale)
    if state in ("remains", "decay", "bones"):
        remains(pose, state, stride, draw_animal is highland)
    else:
        draw_animal(pose, state, stride)
    return pose.image


def export(file, rows, columns, background, guide):
    """V71 sources pair diffuse and normal panels with 6 px gutters."""
    panel_width = MARGIN + STEP * columns
    image = Image.new("RGBA", (panel_width * 2, MARGIN + STEP * len(rows)), background)
    for row, frames in enumerate(rows):
        for column, tile in enumerate(frames):
            x, y = MARGIN + STEP * column, MARGIN + STEP * row
            normal = Image.new("RGBA", tile.size, NORMAL)
            normal.putalpha(tile.getchannel("A"))
            for offset, layer in ((0, tile), (panel_width, normal)):
                ImageDraw.Draw(image).rectangle((offset+x-5, y-5, offset+x+36, y+36), fill=guide)
                image.paste(layer, (offset+x, y))
    file.parent.mkdir(parents=True, exist_ok=True)
    image.save(file, optimize=True)


def main():
    diagonal = sqrt(0.5)
    directions = ((0, -1), (diagonal, -diagonal))
    for name, draw_animal in (("CutenessJackrabbit", jackrabbit), ("CutenessHighlandCattle", highland)):
        poses = [[frame(draw_animal, state, stride, direction) for direction in directions]
                 for state, stride in ROWS]
        icon = frame(draw_animal, "adult", 0, (0.94, 0.34), icon=True)
        export(ASSETS / "animal" / f"{name}.png", poses, 2, BLUE, RED)
        export(ASSETS / "icon/32/animal" / f"{name}.png", [[icon]], 1, RED, "#000084")


if __name__ == "__main__":
    main()
