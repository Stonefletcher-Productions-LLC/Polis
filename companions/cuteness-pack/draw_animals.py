"""Draw the original Cuteness Pack animal art. Run with Python and Pillow.

The game's own animals are seen from straight above: a compact body with no
outline, mottled fur, and a normal map that the lighting uses. Each animal here
is a list of rounded parts in animal space (forward, side, height). The sheet
frames sample those parts from above, so the north and north-east frames come
from the same shapes. The icons are painted as portraits, as vanilla's are.
"""
from math import hypot, sqrt
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw, ImageFilter

ASSETS = Path(__file__).resolve().parent / "CutenessPack/V71/assets/sprite"
FRAME = 32
MARGIN = 6
STEP = FRAME + MARGIN
# Row order is fixed by the game (settlement.entity.animal.Sprite). The game
# also uses the laying row for a fresh carcass.
ROWS = (
    ("standing", True), ("walk1", True), ("walk2", True),
    ("standing", False), ("walk1", False), ("walk2", False),
    ("laying", False), ("eating", False),
    ("bodypart1", False), ("bodypart2", False), ("rotten", False), ("bones", False),
)
BLUE = "#0000ff"
RED = "#ff0000"
SAMPLES = 4
COVERAGE = 0.45
SLOPE = 0.3
LIGHT = (-0.35, -0.45, 0.82)

# The game multiplies every animal by a random brightness of about 47% to 100% (Animal's colour), so the
# coats are drawn bright and features rely on contrast that survives darkening.
# name: (colour ramp from dark to light, base tone, noise, grain along and across, vote weight)
MATERIALS = {
    "coat": (("#5e2e19", "#84441f", "#a85a2a", "#c47335", "#da8c45", "#eaa75c"), 0.55, 0.24, (1.0, 1.0), 1),
    "fringe": (("#c97d3c", "#e09a50", "#f0b96d", "#fad590"), 0.62, 0.16, (1.0, 1.0), 1.6),
    "calf": (("#8a4e28", "#ad6832", "#cc8645", "#e2a55f", "#f2c27f"), 0.55, 0.22, (1.0, 1.0), 1),
    "muzzle": (("#8a6455", "#b48e7b", "#d8b6a2", "#ecd3c2"), 0.62, 0.06, (1.0, 1.0), 2.5),
    "horn": (("#8a7557", "#c4ad82", "#e6d6ae", "#f5ecd0"), 0.70, 0.08, (1.0, 1.0), 3),
    "horntip": (("#3b2e26", "#5b4a3c"), 0.50, 0.10, (1.0, 1.0), 3),
    "hoof": (("#241a16", "#3a2a22", "#4f3a2e"), 0.50, 0.10, (1.0, 1.0), 1.5),
    "hare": (("#8f7353", "#b3966f", "#d0b48a", "#e6cda2", "#f5e3bd"), 0.55, 0.22, (1.0, 1.0), 1),
    "cream": (("#b9a482", "#d8c7a4", "#efe3c6", "#fbf5e4"), 0.62, 0.10, (1.0, 1.0), 1.5),
    "ear": (("#5a4232", "#6e5340", "#84664f"), 0.55, 0.05, (1.0, 1.0), 4),
    "eartip": (("#1a1411", "#261d18"), 0.50, 0.10, (1.0, 1.0), 3),
    "scut": (("#d9cfbb", "#f4eedf", "#ffffff"), 0.75, 0.05, (1.0, 1.0), 2.5),
    "eye": (("#15100e", "#221a17"), 0.40, 0.00, (1.0, 1.0), 4),
    "meat": (("#5a1513", "#8a211c", "#b0332a", "#c95246"), 0.50, 0.30, (1.0, 1.0), 1),
    "rot": (("#2d231d", "#43352b", "#5a493b", "#6f5c4a"), 0.50, 0.30, (1.0, 1.0), 1),
    "bone": (("#9c8c6c", "#cdbf9c", "#ece2c4", "#faf5e2"), 0.65, 0.12, (1.0, 1.0), 2.5),
}


def rgb(code):
    return tuple(int(code[i:i+2], 16) for i in (1, 3, 5))


def noise(a, b, seed=0):
    n = (a * 374761393 + b * 668265263 + seed * 362437) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 0x7FFF - 1


class Blob:
    """A dome over an ellipse; a higher power makes the outline boxier."""

    def __init__(self, material, centre, along, across, top, power=2.0, shag=0.0):
        self.material = material
        self.f, self.s = centre
        self.along, self.across = along, across
        self.top = top
        self.power = power
        self.shag = shag

    def height(self, f, s):
        across = self.across
        if self.shag:
            # Long hair hangs unevenly, so each pixel row of the flank ends a little differently.
            across += self.shag * noise(round(f), 1 if s > self.s else 2)
        d = abs((f - self.f) / self.along) ** self.power + abs((s - self.s) / across) ** self.power
        if d > 1:
            return None
        return self.top * (0.45 + 0.55 * sqrt(1 - d))


class Limb:
    """A rounded tube along a line of points."""

    def __init__(self, material, points, radius, top):
        self.material = material
        self.points = points
        self.radius = radius
        self.top = top

    def height(self, f, s):
        nearest = None
        for (af, a_s), (bf, bs) in zip(self.points, self.points[1:]):
            df, ds = bf - af, bs - a_s
            t = ((f - af) * df + (s - a_s) * ds) / (df * df + ds * ds)
            t = min(1, max(0, t))
            d = hypot(f - af - t * df, s - a_s - t * ds)
            if nearest is None or d < nearest:
                nearest = d
        if nearest > self.radius:
            return None
        return self.top * (0.6 + 0.4 * sqrt(1 - (nearest / self.radius) ** 2))


def highland(state, young):
    laying, eating = state == "laying", state == "eating"
    step = {"walk1": 1, "walk2": -1}.get(state, 0)
    coat = "calf" if young else "coat"
    top = 3.0 if laying else 5.0
    parts = []

    if laying:
        for side in (-1, 1):
            parts.append(Limb(coat, [(3.6, side*3.4), (5.4, side*5.6)], 1.0, 1.6))
            parts.append(Blob("hoof", (5.8, side*6.0), 1.0, 1.0, 1.7))
            parts.append(Limb(coat, [(-4.4, side*3.6), (-6.2, side*5.8)], 1.1, 1.6))
            parts.append(Blob("hoof", (-6.6, side*6.2), 1.0, 1.0, 1.7))
    elif step:
        parts.append(Blob("hoof", (4.6, step*4.1), 1.4, 1.1, 1.5))
        parts.append(Blob("hoof", (1.2, -step*4.3), 1.2, 1.0, 1.5))
        parts.append(Blob("hoof", (-3.6, -step*4.2), 1.4, 1.1, 1.5))
        parts.append(Blob("hoof", (-6.8, step*4.1), 1.2, 1.0, 1.5))

    # Broad shoulders, a barrel body and a shaggy outline.
    wide = 5.0 if laying else 4.5
    shag = 0.0 if young else 0.55
    parts.append(Blob(coat, (-2.4, 0), 6.4, wide, top, 2.8, shag))
    parts.append(Blob(coat, (1.4, 0), 3.2, wide + 0.3, top + 0.5, 2.0, shag))
    parts.append(Blob(coat, (-5.8, 0), 2.8, wide - 0.2, top + 0.2))

    head = 6.0 + (1.3 if eating else 0)
    turn = 1.5 if laying else step * 0.4
    crown = top - (2.0 if eating else 0.4)
    long, wide = (3.0, 2.9) if young else (2.9, 3.1)
    parts.append(Blob(coat, (head - 2.4, turn*0.5), 2.8, 3.3, crown + 0.2))
    parts.append(Blob(coat, (head, turn), long, wide, crown, 2.6))
    parts.append(Blob("muzzle", (head + long - 0.5, turn), 1.5, 2.2, crown - 1.4, 2.6))
    parts.append(Blob("fringe", (head - 0.4, turn), 2.1, wide - 0.5, crown + 0.5))
    for side in (-1, 1):
        if young:
            horn = [(head - 0.6, turn + side*2.4), (head - 0.2, turn + side*3.8)]
            parts.append(Limb("horn", horn, 1.0, crown + 0.6))
            continue
        horn = [(head - 0.9, turn + side*2.6), (head - 1.0, turn + side*5.0),
                (head + 0.4, turn + side*6.8), (head + 2.2, turn + side*7.4)]
        parts.append(Limb("horn", horn, 0.8, crown + 0.6))
        parts.append(Blob("horntip", (head + 2.6, turn + side*7.4), 0.9, 0.8, crown + 0.8))
    return parts


def jackrabbit(state, young):
    laying, eating = state == "laying", state == "eating"
    stretch = {"walk1": 0.7, "walk2": -0.7}.get(state, 0)
    top = 2.6 if laying else 3.6
    parts = []

    # The long hind feet trail behind the hare at full stretch.
    if stretch > 0:
        for side in (-1, 1):
            parts.append(Limb("hare", [(-5.0, side*1.9), (-7.4, side*2.3)], 0.8, 1.2))

    # Pear-shaped from above: wide haunches, narrow shoulders, round head.
    plump = 0.4 if laying else 0
    haunch = -2.2 - stretch * 0.7
    parts.append(Blob("scut", (haunch - 3.3 - stretch*0.3, 0), 1.3, 1.5, 2.7))
    parts.append(Blob("hare", (haunch, 0), 3.1 + stretch*0.5, 3.7 - stretch*0.3 + plump, top + 0.4))
    parts.append(Blob("hare", (0.4, 0), 2.8 + stretch*0.8, 3.0 - stretch*0.2 + plump*0.5, top, 2.4))

    head = 3.2 + stretch * 1.0 + (0.9 if eating else 0)
    crown = top - (1.0 if eating else 0)
    long, wide = (2.7, 2.7) if young else (2.6, 2.6)
    parts.append(Blob("hare", (head, 0), long, wide, crown + 0.1))
    parts.append(Blob("cream", (head + long - 0.5, 0), 1.0, 1.1, crown - 1.0))
    for side in (-1, 1):
        parts.append(Blob("eye", (head + 0.5, side*(wide - 0.15)), 0.6, 0.55, crown))

    # Seen from above the ears stand up past the head in a V, the way a hare is drawn from behind:
    # laid back along the body they vanish into its outline once the game tints the sprite.
    length = 3.4 if young else 4.2
    if laying:
        reach, spread = length * 0.8, 2.8
    elif eating:
        reach, spread = length * 0.7, 3.2
    else:
        reach, spread = length * (1 + stretch * 0.1), 2.3 - stretch * 0.4
    thick = 0.8 if young else 0.75
    for side in (-1, 1):
        root = (head + 1.1, side*1.0)
        tip = (head + 1.1 + reach, side*spread)
        parts.append(Limb("ear", [root, tip], thick, crown + 1.0))
        parts.append(Blob("eartip", tip, thick + 0.15, thick + 0.15, crown + 1.4))
    return parts


def remains(state, cattle):
    """Carcass pieces, a rotten carcass and bones, sized to the animal."""
    half = 6.6 if cattle else 4.0
    wide = 4.4 if cattle else 2.6
    parts = []
    if state in ("bodypart1", "bodypart2"):
        flip = 1 if state == "bodypart1" else -1
        parts.append(Blob("meat", (flip*half*0.35, -flip*0.5), half*0.55, wide*0.8, 2.0))
        parts.append(Blob("meat", (-flip*half*0.5, flip*wide*0.5), half*0.3, wide*0.5, 1.6))
        parts.append(Limb("bone", [(flip*half*0.1, -wide*0.4), (flip*half*0.7, wide*0.3)], 0.6, 2.3))
        parts.append(Blob("coat" if cattle else "hare", (flip*half*0.75, -flip*wide*0.3), half*0.3, wide*0.55, 2.2))
        return parts

    skull = half + (1.6 if cattle else 1.0)
    if state == "rotten":
        parts.append(Blob("rot", (-half*0.2, 0), half*0.95, wide, 2.0, 2.6))
        parts.append(Blob("rot", (skull - 0.8, 0.6), wide*0.6, wide*0.55, 1.8))
        for i in range(3):
            f = -half*0.5 + i * half*0.4
            parts.append(Limb("bone", [(f, -wide*0.55), (f + 0.4, wide*0.55)], 0.5, 2.2))
    else:
        parts.append(Limb("bone", [(-half, 0), (half, 0)], 0.6, 1.4))
        for i in range(5 if cattle else 3):
            f = half*0.6 - i * (2.2 if cattle else 1.9)
            parts.append(Limb("bone", [(f, -wide*0.85), (f + 0.6, 0), (f, wide*0.85)], 0.5, 1.6))
        parts.append(Blob("bone", (skull, 0), wide*0.55, wide*0.42, 2.0))
    if cattle:
        for side in (-1, 1):
            horn = [(skull - 0.8, side*1.8), (skull - 0.8, side*4.6), (skull + 1.2, side*6.6)]
            parts.append(Limb("horn", horn, 0.7, 2.2))
    return parts


def sample(parts, direction, scale):
    """Return per-pixel (material, height, forward, side) seen from above, or None."""
    fx, fy = direction
    cells = [[None] * FRAME for _ in range(FRAME)]
    for py in range(FRAME):
        for px in range(FRAME):
            votes, covered, total = {}, 0, 0.0
            for sy in range(SAMPLES):
                for sx in range(SAMPLES):
                    dx = px + (sx + 0.5) / SAMPLES - FRAME / 2
                    dy = py + (sy + 0.5) / SAMPLES - FRAME / 2
                    f = (dx * fx + dy * fy) / scale
                    s = (dy * fx - dx * fy) / scale
                    best, high = None, 0.0
                    for part in parts:
                        h = part.height(f, s)
                        if h is not None and h > high:
                            best, high = part.material, h
                    if best:
                        covered += 1
                        total += high
                        votes[best] = votes.get(best, 0) + MATERIALS[best][4]
            if covered / SAMPLES ** 2 < COVERAGE:
                continue
            dx, dy = px + 0.5 - FRAME / 2, py + 0.5 - FRAME / 2
            cells[py][px] = (max(votes, key=votes.get), total / covered * scale,
                             (dx * fx + dy * fy) / scale, (dy * fx - dx * fy) / scale)
    return cells


def paint(cells):
    """Colour the sampled cells and build the matching normal map."""
    diffuse = Image.new("RGBA", (FRAME, FRAME))
    normal = Image.new("RGBA", (FRAME, FRAME))

    def height(x, y):
        inside = 0 <= x < FRAME and 0 <= y < FRAME and cells[y][x]
        return cells[y][x][1] if inside else 0.0

    for y in range(FRAME):
        for x in range(FRAME):
            if not cells[y][x]:
                continue
            material, _, f, s = cells[y][x]
            nx = -(height(x+1, y) - height(x-1, y)) / 2 * SLOPE
            ny = -(height(x, y+1) - height(x, y-1)) / 2 * SLOPE
            length = sqrt(nx*nx + ny*ny + 1)
            nx, ny, nz = nx / length, ny / length, 1 / length
            normal.putpixel((x, y), (round(128 + 127*nx), round(128 + 127*ny), round(128 + 127*nz), 255))

            ramp, base, grit, grain, _ = MATERIALS[material]
            rim = not all(height(x+i, y+j) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            tone = base + 0.9 * (nx*LIGHT[0] + ny*LIGHT[1] + nz*LIGHT[2] - LIGHT[2])
            tone += grit * noise(round(f * grain[0]), round(s * grain[1]), len(ramp))
            tone -= 0.14 if rim else 0
            index = min(len(ramp) - 1, max(0, round(tone * (len(ramp) - 1))))
            diffuse.putpixel((x, y), rgb(ramp[index]) + (255,))
    return diffuse, normal


def frame(animal, state, young, direction):
    if state in ("bodypart1", "bodypart2", "rotten", "bones"):
        parts, scale = remains(state, animal is highland), 1.0
    else:
        parts = animal(state, young)
        if animal is highland:
            scale = 0.66 if young else 0.94
        else:
            scale = 0.85 if young else 1.25
    return paint(sample(parts, direction, scale))


class Portrait:
    """Paint an icon large, then shrink it to 32 px with hard edges."""

    ZOOM = 8

    def __init__(self, seed):
        size = FRAME * self.ZOOM
        self.image = Image.new("RGBA", (size, size))
        self.draw = ImageDraw.Draw(self.image)
        self.random = Random(seed)

    def scaled(self, points):
        return [(x * self.ZOOM, y * self.ZOOM) for x, y in points]

    def shape(self, colour, *points):
        self.draw.polygon(self.scaled(points), fill=colour)

    def oval(self, colour, centre, rx, ry):
        (x, y), = self.scaled([centre])
        self.draw.ellipse((x - rx*self.ZOOM, y - ry*self.ZOOM, x + rx*self.ZOOM, y + ry*self.ZOOM), fill=colour)

    def stroke(self, colour, width, *points):
        self.draw.line(self.scaled(points), fill=colour, width=round(width * self.ZOOM), joint="curve")

    def hair(self, colours, box, count, length, lean=0.0, width=0.5):
        """Scatter short strands inside box, clipped to what is already painted."""
        mask = self.image.getchannel("A")
        x1, y1, x2, y2 = box
        for _ in range(count):
            x, y = self.random.uniform(x1, x2), self.random.uniform(y1, y2)
            if not mask.getpixel((min(255, int(x * self.ZOOM)), min(255, int(y * self.ZOOM)))):
                continue
            reach = length * self.random.uniform(0.6, 1.2)
            end = (x + lean * reach + self.random.uniform(-0.4, 0.4), y + reach)
            ex, ey = min(31.9, max(0, end[0])), min(31.9, max(0, end[1]))
            if not mask.getpixel((int(ex * self.ZOOM), int(ey * self.ZOOM))):
                continue
            self.stroke(self.random.choice(colours), width, (x, y), end)

    def finish(self):
        small = self.image.resize((FRAME, FRAME), Image.BOX)
        alpha = small.getchannel("A").point(lambda a: 255 if a >= 128 else 0)
        # Un-premultiply the edge pixels that BOX blended with empty space.
        solid = Image.new("RGBA", small.size)
        for y in range(FRAME):
            for x in range(FRAME):
                r, g, b, a = small.getpixel((x, y))
                if alpha.getpixel((x, y)):
                    grit = round(5 * noise(x, y, 7))
                    solid.putpixel((x, y), tuple(min(255, max(0, c + grit)) for c in (r, g, b)) + (255,))
        bump = alpha.filter(ImageFilter.GaussianBlur(2.2))
        normal = Image.new("RGBA", small.size)
        for y in range(FRAME):
            for x in range(FRAME):
                if not alpha.getpixel((x, y)):
                    continue
                def at(i, j):
                    return bump.getpixel((min(31, max(0, i)), min(31, max(0, j)))) / 255
                nx, ny = -(at(x+1, y) - at(x-1, y)) * 0.7, -(at(x, y+1) - at(x, y-1)) * 0.7
                length = sqrt(nx*nx + ny*ny + 1)
                normal.putpixel((x, y), (round(128 + 127*nx/length), round(128 + 127*ny/length),
                                         round(128 + 127/length), 255))
        return solid, normal


def highland_icon():
    p = Portrait(71)
    dark, rust, copper, gold, pale = "#5c2c18", "#8e4a25", "#b56a33", "#d68c49", "#efb872"
    horn, horn_shade, tip = "#eadbb4", "#b9a279", "#4a3a2e"
    for side in (-1, 1):
        def m(x, y):
            return (16 + side * x, y)
        p.shape(horn_shade, m(5, 9.5), m(9, 11.5), m(12.5, 10.5), m(14.6, 6.5), m(15, 2), m(13.4, 5.6), m(11.4, 8), m(8.6, 8.4), m(5.5, 7))
        p.shape(horn, m(5, 8.8), m(9, 10.2), m(11.8, 9.2), m(13.6, 6.2), m(14.6, 3), m(13, 5.4), m(11.2, 7.4), m(8.6, 7.8), m(5.5, 7))
        p.shape(tip, m(14.2, 5), m(15, 1.6), m(13.6, 4.4))
        p.shape(dark, m(6.5, 12.5), m(11.5, 12), m(12.8, 14.5), m(10.5, 17), m(7, 16.5))
        p.shape(rust, m(7, 13), m(11, 12.8), m(11.6, 14.6), m(9.8, 16), m(7.4, 15.6))
    p.shape(rust, (8.2, 12), (9.5, 7.5), (13, 5.2), (16, 4.6), (19, 5.2), (22.5, 7.5), (23.8, 12),
            (24.2, 19), (22.6, 25), (20, 29), (16, 30.4), (12, 29), (9.4, 25), (7.8, 19))
    p.shape(copper, (9.6, 12), (10.6, 8), (13.4, 6), (16, 5.4), (18.6, 6), (21.4, 8), (22.4, 12),
            (22.6, 18), (21, 22), (16, 23.5), (11, 22), (9.4, 18))
    p.oval("#b8917c", (16, 25.6), 5.0, 3.9)
    p.oval("#d2ae98", (16, 24.8), 4.3, 2.8)
    for side in (-1, 1):
        p.oval("#4a2f28", (16 + side*2.3, 25.6), 0.9, 0.75)
        p.oval("#1c1412", (16 + side*4.6, 18.2), 0.95, 0.95)
        p.oval("#f5ecd0", (16 + side*4.3, 17.8), 0.3, 0.3)
    p.stroke("#7c5a4c", 0.45, (13.6, 27.9), (16, 28.4), (18.4, 27.9))
    # The fringe falls from the poll over the eyes in pointed locks.
    p.shape(gold, (9.8, 9), (12.4, 6.2), (16, 5.2), (19.6, 6.2), (22.2, 9), (22.8, 15.5), (21.4, 19.5),
            (20.2, 16.5), (19.2, 20.8), (17.6, 17.5), (16, 21.8), (14.4, 17.5), (12.8, 20.8), (11.8, 16.5),
            (10.6, 19.5), (9.2, 15.5))
    p.hair((copper, gold, pale, pale), (9.5, 5.5, 22.5, 16), 90, 4.2)
    p.hair((dark, rust, copper), (8, 14, 24, 27), 70, 3.2)
    p.hair((rust, copper), (8.5, 6, 23.5, 12), 26, 2.6)
    return p.finish()


def jackrabbit_icon():
    p = Portrait(72)
    dark, umber, sand, tan, cream = "#5d4735", "#86694e", "#a98b68", "#c6aa82", "#f1e6ca"
    # Far ear, then near ear with its pink lining, both black-tipped.
    p.shape(umber, (19.5, 15), (20.4, 8), (22.6, 2.6), (24.8, 1.2), (25.6, 4), (24.6, 10), (22.6, 15.5))
    p.shape("#2a211d", (22.9, 2.4), (24.8, 1.2), (25.6, 4), (25.2, 6.2), (22.2, 5))
    p.shape(sand, (14.6, 14.8), (14.2, 7.5), (15.6, 2), (17.8, 0.4), (19.4, 2.4), (20.2, 8), (19.6, 15.4))
    p.shape("#d3a08e", (15.8, 13.6), (15.6, 7.6), (16.6, 3.6), (17.9, 2.6), (18.6, 5), (18.8, 9.6), (18.2, 14))
    p.shape("#2a211d", (15.8, 2.6), (17.8, 0.4), (19.4, 2.4), (19.7, 4.6), (15.2, 4.4))
    # Neck and chest, then the head with its long muzzle.
    p.shape(umber, (15, 22), (22, 16.5), (27.5, 21), (30, 31.9), (11, 31.9), (11.6, 26))
    p.shape(sand, (16.5, 22.5), (22, 18), (26, 22), (27.6, 31.9), (13.5, 31.9), (13.2, 27))
    p.shape(umber, (3.2, 22.4), (4.2, 19.4), (8.6, 15.6), (13.6, 13.4), (19, 13.4), (22.8, 15.6), (24.2, 19.5),
            (23, 24), (19, 27.4), (13, 28), (7.6, 26.8), (4.2, 24.8))
    p.shape(sand, (4.6, 21.4), (8.8, 16.6), (13.6, 14.4), (18.8, 14.4), (22, 16.4), (23, 19.6),
            (21.6, 23), (18, 25.4), (12.8, 25.6), (8, 24.4), (5, 23.4))
    p.shape(tan, (6.4, 19.6), (10, 16.4), (14, 15.2), (18.2, 15.4), (20.4, 17), (18, 18.4), (12.4, 18.6), (8.2, 20.6))
    p.shape(cream, (3.6, 22.8), (5.4, 21.6), (9.4, 22.4), (13, 24.6), (13.4, 27.2), (9, 27), (5.2, 25.4))
    p.shape("#c98d80", (3, 21.8), (4.4, 20.6), (5.6, 21.6), (4.6, 23), (3.4, 23))
    p.oval(cream, (13.4, 19.6), 2.7, 2.3)
    p.oval("#1a1310", (13.4, 19.6), 2.0, 1.8)
    p.oval("#6b4a33", (13.8, 20.0), 1.2, 1.0)
    p.oval("#1a1310", (13.5, 19.7), 0.9, 0.9)
    p.oval("#fffbee", (12.7, 18.8), 0.5, 0.5)
    p.stroke(dark, 0.4, (4.6, 23.6), (7.4, 24.4))
    p.hair((dark, umber, tan), (6, 14, 24, 26), 60, 1.8, lean=0.9)
    p.hair((dark, sand, tan), (12, 22, 29, 31.5), 50, 2.4, lean=0.3)
    for y in (23.2, 24.4):
        p.stroke("#f6eeda", 0.3, (6.4, 23.4), (1.4, y + 1.2))
    return p.finish()


def export(file, rows, columns, background, guide):
    """V71 sources pair diffuse and normal panels with 6 px gutters."""
    panel_width = MARGIN + STEP * columns
    image = Image.new("RGBA", (panel_width * 2, MARGIN + STEP * len(rows)), background)
    for row, frames in enumerate(rows):
        for column, (diffuse, normal) in enumerate(frames):
            x, y = MARGIN + STEP * column, MARGIN + STEP * row
            for offset, layer in ((0, diffuse), (panel_width, normal)):
                ImageDraw.Draw(image).rectangle((offset+x-5, y-5, offset+x+36, y+36), fill=guide)
                image.paste(layer, (offset+x, y))
    file.parent.mkdir(parents=True, exist_ok=True)
    image.save(file, optimize=True)


def main():
    diagonal = sqrt(0.5)
    directions = ((0, -1), (diagonal, -diagonal))
    animals = (("CutenessJackrabbit", jackrabbit, jackrabbit_icon),
               ("CutenessHighlandCattle", highland, highland_icon))
    for name, animal, icon in animals:
        poses = [[frame(animal, state, young, direction) for direction in directions]
                 for state, young in ROWS]
        export(ASSETS / "animal" / f"{name}.png", poses, 2, BLUE, RED)
        export(ASSETS / "icon/32/animal" / f"{name}.png", [[icon()]], 1, RED, "#000084")


if __name__ == "__main__":
    main()
