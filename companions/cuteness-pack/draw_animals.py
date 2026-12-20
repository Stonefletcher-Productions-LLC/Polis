"""Draw the original Cuteness Pack animal art. Run with Python and Pillow.

The game's own animals are seen from straight above: a compact body with no
outline, mottled fur, and a normal map that the lighting uses. Each animal here
is a list of rounded parts in animal space (forward, side, height). The sheet
frames sample those parts from above, so the north and north-east frames come
from the same shapes. The icons are head portraits in profile, as vanilla's are, built
by Sculpt at their final size so every pixel stays crisp.
"""
from math import hypot, sqrt
from pathlib import Path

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

# The game multiplies every animal by a random brightness of about 47% to 100% (Animal's colour), so
# features rely on contrast that survives darkening. The cattle sit in the value range of vanilla's
# Auroch, with ramps that cool and deepen into shadow and warm towards the light.
# name: (colour ramp from dark to light, base tone, noise, grain along and across, vote weight)
MATERIALS = {
    # In-game check beside aurochs: the first coat sat a step darker than them and its strong
    # per-pixel noise read as dirt, so the coat is a little lighter and smoother, still redder.
    "coat": (("#2e1610", "#4a2214", "#662e16", "#843f1a", "#a2521f", "#bb6726", "#d07f33", "#e09a48"), 0.62, 0.24, (1.0, 1.0), 1),
    "fringe": (("#7a3c1a", "#9a5622", "#b8702c", "#cf8a38", "#e0a24a", "#ecbb66"), 0.60, 0.22, (1.0, 1.0), 1.6),
    "calf": (("#44221a", "#62321e", "#7e4222", "#9a5628", "#b46a30", "#ca823e", "#dc9c52"), 0.60, 0.24, (1.0, 1.0), 1),
    "muzzle": (("#3c2a26", "#5e463e", "#7e6458", "#9c8072"), 0.62, 0.06, (1.0, 1.0), 2.5),
    "horn": (("#5e5140", "#8e7d60", "#b8a684", "#d6c8a2"), 0.70, 0.08, (1.0, 1.0), 3),
    "horntip": (("#2e241e", "#463a30"), 0.50, 0.10, (1.0, 1.0), 3),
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
    # The kakapo's moss-green plumage: near-black olive in shadow, warming to yellow-green in the
    # light. The sixth entry draws dark feather bars: (period along the body, depth).
    "moss": (("#10180c", "#18250f", "#223413", "#2e4517", "#3b571b", "#4b6a1f", "#5d7e24", "#71922b",
              "#89a637", "#a5b94c", "#c0cc66"), 0.56, 0.10, (1.0, 1.0), 1, (3.2, 0.32)),
    # A juvenile is a little greyer and softer, with fainter bars.
    "chick": (("#141c10", "#202c17", "#2c3d1e", "#3a4f24", "#4a622b", "#5c7633", "#718a3d", "#889e4b",
               "#a2b35f", "#bcc77a"), 0.56, 0.10, (1.0, 1.0), 1, (2.8, 0.12)),
    "disc": (("#45461f", "#64642b", "#838138", "#a19e4a", "#bcb862", "#d5d081"), 0.7, 0.12, (1.0, 1.0), 2),
    "beak": (("#3a3835", "#58554f", "#7a766e", "#9d988e", "#bfbab0", "#dcd8ce"), 0.66, 0.05, (1.0, 1.0), 3),
    "foot": (("#242220", "#38352f", "#4e4a43", "#67625a"), 0.55, 0.08, (1.0, 1.0), 3),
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


def kakapo(state, young):
    laying, eating = state == "laying", state == "eating"
    step = {"walk1": 1, "walk2": -1}.get(state, 0)
    plume = "chick" if young else "moss"
    top = 2.6 if laying else 3.4
    # The waddle: the body rolls towards the foot that carries it.
    sway = step * 0.5
    parts = []

    # Big grey feet show at the sides only in mid-stride, one forward and one back.
    if step:
        parts.append(Blob("foot", (2.0, step*2.9), 1.0, 0.75, 1.0))
        parts.append(Blob("foot", (-0.6, -step*3.2), 0.9, 0.7, 1.0))

    # A heavy, rounded body, folded wings along the back and a short drooping tail.
    wide = 4.0 if laying else 3.6
    if young:
        parts.append(Blob(plume, (-4.8, sway*1.4), 1.4, 1.5, top - 0.9, 1.6))
    else:
        parts.append(Blob(plume, (-6.0, sway*1.4), 2.7, 1.5, top - 0.9, 2.4))
    parts.append(Blob(plume, (-1.6, sway), 3.4, wide, top + 0.2, 2.2))
    for side in (-1, 1):
        parts.append(Blob(plume, (-2.1, sway + side*1.6), 2.5, 1.7, top + 0.5))

    # A large round head with the pale, owl-like facial disc showing round its front and sides,
    # and the short grey beak at the tip. Seen from above, the forward-facing eyes hide in the
    # disc: dark eyes on the crown made it read as a frog.
    head = 2.6 + (1.0 if eating else 0) - (0.5 if laying else 0)
    turn = 0.9 if laying else sway * 0.6
    crown = top - (1.1 if eating else 0) - (0.2 if laying else 0)
    size = 3.1 if young else 2.9
    parts.append(Blob("disc", (head + 0.7, turn), size, size + 0.5, crown - 0.5))
    parts.append(Blob(plume, (head - 0.6, turn), size - 0.4, size - 0.3, crown + 0.2))
    parts.append(Blob("beak", (head + size + 0.9, turn), 1.1, 0.85, crown - 0.3))
    return parts


def remains(state, cattle, hide="hare"):
    """Carcass pieces, a rotten carcass and bones, sized to the animal."""
    half = 6.6 if cattle else 4.0
    wide = 4.4 if cattle else 2.6
    parts = []
    if state in ("bodypart1", "bodypart2"):
        flip = 1 if state == "bodypart1" else -1
        parts.append(Blob("meat", (flip*half*0.35, -flip*0.5), half*0.55, wide*0.8, 2.0))
        parts.append(Blob("meat", (-flip*half*0.5, flip*wide*0.5), half*0.3, wide*0.5, 1.6))
        parts.append(Limb("bone", [(flip*half*0.1, -wide*0.4), (flip*half*0.7, wide*0.3)], 0.6, 2.3))
        parts.append(Blob("coat" if cattle else hide, (flip*half*0.75, -flip*wide*0.3), half*0.3, wide*0.55, 2.2))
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

            ramp, base, grit, grain, _ = MATERIALS[material][:5]
            rim = not all(height(x+i, y+j) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            tone = base + 0.9 * (nx*LIGHT[0] + ny*LIGHT[1] + nz*LIGHT[2] - LIGHT[2])
            tone += grit * noise(round(f * grain[0]), round(s * grain[1]), len(ramp))
            if len(MATERIALS[material]) > 5:
                # Feather bars bend back at the flanks into chevrons and break up a little, so the
                # plumage reads as overlapping feathers rather than stripes.
                period, depth = MATERIALS[material][5]
                phase = (f + 0.5 * abs(s)) / period + 0.22 * noise(round(s * 1.4), round(f * 0.7), 5)
                tone -= depth if phase % 1 < 0.35 else -depth * 0.3
            tone -= 0.14 if rim else 0
            index = min(len(ramp) - 1, max(0, round(tone * (len(ramp) - 1))))
            diffuse.putpixel((x, y), rgb(ramp[index]) + (255,))
    return diffuse, normal


def frame(animal, state, young, direction):
    if state in ("bodypart1", "bodypart2", "rotten", "bones"):
        parts, scale = remains(state, animal is highland, "moss" if animal is kakapo else "hare"), 1.0
    else:
        parts = animal(state, young)
        if animal is highland:
            scale = 0.66 if young else 0.94
        elif animal is kakapo:
            scale = 0.8 if young else 1.1
        else:
            scale = 0.85 if young else 1.25
    return paint(sample(parts, direction, scale))


class Sculpt:
    """Build an icon at its final size, as vanilla's icons are drawn: a hard silhouette, one light
    from the upper left, grain and hair strands in every pixel, and hand-set accents for the eye.

    Shapes are drawn large only to find which material covers each pixel and to raise a height
    field; every pixel is then lit from that field and coloured from its material's ramp, so no
    pixel is a blend of two materials and the edges stay crisp.
    """

    ZOOM = 8
    LIGHT = (-0.55, -0.62, 0.56)

    def __init__(self, size, seed, materials):
        self.size = size
        self.seed = seed
        self.materials = materials
        self.names = []
        self.label = Image.new("L", (size * self.ZOOM,) * 2)
        self.height = [0.0] * (size * size)
        self.accents = {}

    def _add(self, material, paint, lift, soft):
        mask = Image.new("L", self.label.size)
        paint(ImageDraw.Draw(mask))
        if material not in self.names:
            self.names.append(material)
        self.label.paste(self.names.index(material) + 1, mask=mask)
        if lift:
            dome = mask.filter(ImageFilter.GaussianBlur(soft * self.ZOOM)).resize((self.size,) * 2, Image.BOX)
            for i, v in enumerate(dome.get_flattened_data()):
                self.height[i] += lift * v / 255

    def _scaled(self, points):
        return [(x * self.ZOOM, y * self.ZOOM) for x, y in points]

    def shape(self, material, *points, lift=1.0, soft=2.0):
        self._add(material, lambda d: d.polygon(self._scaled(points), fill=255), lift, soft)

    def oval(self, material, centre, rx, ry, lift=1.0, soft=2.0):
        (x, y), = self._scaled([centre])
        box = (x - rx * self.ZOOM, y - ry * self.ZOOM, x + rx * self.ZOOM, y + ry * self.ZOOM)
        self._add(material, lambda d: d.ellipse(box, fill=255), lift, soft)

    def stroke(self, material, width, *points, lift=0.3, soft=0.6):
        self._add(material, lambda d: d.line(self._scaled(points), fill=255, width=round(width * self.ZOOM),
                                              joint="curve"), lift, soft)

    def taper(self, material, points, widths, lift=0.8, soft=0.8):
        """A horn or lock along a line of points, its width going from widths[0] to widths[-1]."""
        count = len(points)
        top, bottom = [], []
        for i, (x, y) in enumerate(points):
            ax, ay = points[max(0, i - 1)]
            bx, by = points[min(count - 1, i + 1)]
            dx, dy = bx - ax, by - ay
            d = hypot(dx, dy)
            half = (widths[0] + (widths[-1] - widths[0]) * i / (count - 1)) / 2
            top.append((x + dy / d * half, y - dx / d * half))
            bottom.append((x - dy / d * half, y + dx / d * half))
        self.shape(material, *(top + bottom[::-1]), lift=lift, soft=soft)

    def dot(self, colour, *pixels):
        for pixel in pixels:
            self.accents[pixel] = rgb(colour)

    def _labels(self):
        """The material of each pixel: the most common one in its block, if the block is half covered."""
        size, zoom = self.size, self.ZOOM
        data = self.label.tobytes()
        out = [0] * (size * size)
        for y in range(size):
            for x in range(size):
                counts = {}
                for j in range(zoom):
                    row = (y * zoom + j) * size * zoom + x * zoom
                    for v in data[row:row + zoom]:
                        counts[v] = counts.get(v, 0) + 1
                if counts.get(0, 0) * 2 > zoom * zoom:
                    continue
                counts.pop(0, None)
                out[y * size + x] = max(counts, key=counts.get)
        return out

    def finish(self):
        size = self.size
        labels = self._labels()
        lx, ly, lz = self.LIGHT
        length = sqrt(lx * lx + ly * ly + lz * lz)
        lx, ly, lz = lx / length, ly / length, lz / length
        diffuse = Image.new("RGBA", (size, size))
        normal = Image.new("RGBA", (size, size))

        def inside(x, y):
            return 0 <= x < size and 0 <= y < size and labels[y * size + x]

        def height(x, y):
            return self.height[min(size - 1, max(0, y)) * size + min(size - 1, max(0, x))]

        for y in range(size):
            for x in range(size):
                label = labels[y * size + x]
                if not label:
                    continue
                name = self.names[label - 1]
                ramp, base, light, grit, hair = self.materials[name]
                nx = -(height(x + 1, y) - height(x - 1, y)) * 0.9
                ny = -(height(x, y + 1) - height(x, y - 1)) * 0.9
                n = sqrt(nx * nx + ny * ny + 1)
                nx, ny, nz = nx / n, ny / n, 1 / n
                normal.putpixel((x, y), (round(128 + 127 * nx), round(128 + 127 * ny), round(128 + 127 * nz), 255))

                tone = base + light * (nx * lx + ny * ly + nz * lz - lz)
                tone += grit * noise(x, y, self.seed + label)
                if hair:
                    # Strands: noise stretched along the hair's direction.
                    (sx, sy), amount = hair
                    along, across = x * sx + y * sy, x * sy - y * sx
                    tone += amount * noise(round(across), int(along // 3 + 50), self.seed + 7 * label)
                # The silhouette catches the light on its upper left and falls into shadow below and right.
                for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if not inside(x + i, y + j):
                        tone += 0.05 if i * lx + j * ly < 0 else -0.16
                colour = blend(ramp, tone)
                jitter = round(3 * noise(x, y, self.seed + 99))
                colour = tuple(min(255, max(0, c + jitter)) for c in colour)
                diffuse.putpixel((x, y), self.accents.get((x, y), colour) + (255,))
        return diffuse, normal


def blend(ramp, tone):
    """The colour at tone (0 dark to 1 light) along a ramp of hex stops."""
    place = min(1.0, max(0.0, tone)) * (len(ramp) - 1)
    low = min(len(ramp) - 2, int(place))
    part = place - low
    a, b = rgb(ramp[low]), rgb(ramp[low + 1])
    return tuple(round(a[i] + (b[i] - a[i]) * part) for i in range(3))


# Icon materials: (ramp dark to light, base tone, light strength, grain, (strand direction, strength)).
# Shadows lean cool and deep, lights warm, as in vanilla's icons.
ICON_MATERIALS = {
    "coat": (("#1e0d0e", "#36160f", "#55220f", "#783313", "#9b4918", "#bb6422", "#d6863a", "#ecad5e"),
             0.55, 0.90, 0.10, ((0.25, 1.0), 0.18)),
    "fringe": (("#3c1a10", "#6a3014", "#98501d", "#bf7229", "#dc9842", "#efbd6c", "#f9dc9a"),
               0.60, 0.80, 0.08, ((-0.2, 1.0), 0.17)),
    "nose": (("#1f1213", "#3a2420", "#5a3a30", "#7a5444", "#986e5a"), 0.45, 0.80, 0.06, None),
    "horn": (("#4a4234", "#7a6c55", "#a89678", "#cdbe98", "#e8dcbb", "#f8f1db"), 0.62, 0.90, 0.04, None),
    "horntip": (("#1d1815", "#34291f", "#4f4031"), 0.45, 0.60, 0.05, None),
    "hare": (("#231b18", "#3b2f27", "#5a4838", "#7c654d", "#9d8363", "#bba17c", "#d4bd97", "#e9d8b5"),
             0.52, 0.95, 0.10, ((0.9, 0.45), 0.12)),
    "cream": (("#6a6258", "#968a78", "#bfb299", "#ddd1b6", "#f1e8d1", "#fcf8ec"), 0.66, 0.70, 0.05, None),
    "earinner": (("#4c2f2e", "#74484a", "#9d6a66", "#c28f85", "#dbb0a2"), 0.55, 0.60, 0.05, None),
    "eartip": (("#100c0b", "#1f1916", "#352b25"), 0.40, 0.60, 0.06, None),
    "moss": (("#0d140a", "#16220e", "#203112", "#2b4216", "#38551a", "#47691e", "#587d24", "#6c912c",
              "#85a63a", "#a3bb52"), 0.56, 0.90, 0.09, ((0.35, 1.0), 0.15)),
    "mossbar": (("#080c06", "#10180b", "#19240f", "#233113"), 0.50, 0.60, 0.05, None),
    "disc": (("#36381a", "#575826", "#7a7935", "#9c9948", "#bab560", "#d3cd7e", "#e8e3a3"),
             0.60, 0.80, 0.06, ((1.0, 0.2), 0.16)),
    "beak": (("#33302d", "#55514c", "#7d7871", "#a49e94", "#c8c2b6", "#e6e1d6"), 0.60, 0.90, 0.04, None),
}


def highland_icon():
    """A Highland cow's head in profile, facing left like vanilla's Auroch."""
    p = Sculpt(FRAME, 71, ICON_MATERIALS)
    # The far horn, behind the head, sweeps back and then up.
    far = [(19.4, 11), (22.4, 10.4), (25, 8.8), (26.8, 6.2), (27.2, 3.4)]
    p.taper("horn", far, (3.6, 1.5), lift=0.5)
    p.taper("horntip", far[-2:], (1.6, 1.1), lift=0.5)
    # Neck and shaggy mane, cut off square at the right as vanilla's heads are.
    p.shape("coat", (16, 11), (22, 8.6), (28, 9), (28, 31.5), (25.5, 30), (24, 31.6), (22, 29.8), (20, 31.4),
            (18, 29), (16.5, 30.6), (15, 27), lift=1.6, soft=3.5)
    # Skull, cheek and the long face down to a broad muzzle.
    p.oval("coat", (14.5, 17), 6.5, 6, lift=1.4, soft=3)
    p.oval("coat", (16.5, 23.5), 6, 4.8, lift=1.2, soft=2.6)
    p.shape("coat", (3.5, 20.5), (6.5, 17), (10, 14.2), (14, 13), (16, 18), (14, 26), (11, 28.4), (8, 28.6), (5, 27.6),
            (3.2, 25.4), lift=1.0, soft=2.2)
    # Long hair hanging under the jaw.
    for x in (9.5, 12, 14.6, 17.2):
        p.shape("coat", (x - 1.3, 27.4), (x + 1.3, 27.4), (x + 0.4, 30.6), (x - 0.2, 31.2), lift=0.4, soft=0.8)
    # The ear sticks out behind the horn, fringed with long hair.
    p.shape("fringe", (19, 13.5), (23, 11.6), (27, 12), (27.6, 13.4), (25.6, 14.6), (26.4, 15.8), (23, 15.8),
            (19.6, 16.4), lift=0.6, soft=1.0)
    # The broad dark muzzle and nostril.
    p.shape("nose", (3, 21.6), (4.4, 20), (6, 20.2), (6.6, 22.4), (6.4, 25.6), (5, 26.8), (3.2, 25.8),
            lift=0.7, soft=1.2)
    # The near horn: out of the poll, forward and then up to a dark tip, as a Highland's horns grow.
    near = [(17.6, 12), (14, 10.8), (10.6, 9.8), (7.8, 8.2), (6.2, 5.6), (6.4, 2.4)]
    p.taper("horn", near, (4.8, 1.8), lift=0.9)
    p.taper("horntip", near[-2:], (2.2, 1.3), lift=0.9)
    # The forelock falls from the poll over the forehead and the top of the eye in pointed locks.
    p.shape("fringe", (9.6, 15.4), (12, 12.6), (15.8, 11.2), (19.8, 11.6), (20.8, 14.4), (19.6, 17.6), (18.6, 15.8),
            (17.8, 19.2), (16.4, 16.2), (15.2, 18.4), (14.2, 15.8), (12.8, 17.2), (11.4, 15.6), (10, 17),
            lift=0.8, soft=1.2)
    # The eye peeks out under the forelock, with a light glint like vanilla's.
    p.dot("#0d0909", (12, 17), (13, 17))
    p.dot("#f4f0e8", (12, 16))
    p.dot("#2a1712", (13, 16))
    p.dot("#0b0707", (4, 21), (4, 22))
    p.dot("#120c0c", (4, 25), (5, 25), (6, 26))
    return p.finish()


def jackrabbit_icon():
    """A hare's head in profile, facing left, with its long black-tipped ears up."""
    p = Sculpt(FRAME, 72, ICON_MATERIALS)
    # Far ear, then the near ear with its pale lining, both black-tipped.
    p.shape("hare", (19.5, 15), (20.4, 8), (22.6, 2.6), (24.8, 1.2), (25.6, 4), (24.6, 10), (22.6, 15.5),
            lift=0.6, soft=1.0)
    p.shape("eartip", (22.7, 2.6), (24.8, 1.2), (25.6, 4), (25.2, 5.6), (22.2, 4.8), lift=0.6, soft=0.8)
    p.shape("hare", (14.6, 14.8), (14.2, 7.5), (15.6, 2), (17.8, 0.4), (19.4, 2.4), (20.4, 8), (19.8, 15.4),
            lift=0.9, soft=1.0)
    p.shape("earinner", (16, 13.6), (15.8, 7.6), (16.6, 4.4), (17.7, 3.6), (18.6, 5.4), (18.9, 9.6), (18.4, 14),
            lift=-0.3, soft=0.8)
    p.shape("eartip", (15.4, 3.2), (17.8, 0.4), (19.4, 2.4), (19.6, 3.8), (15.2, 4.2), lift=0.9, soft=0.8)
    # Neck and chest, then the head with its long muzzle.
    p.shape("hare", (15, 22), (22, 16.5), (27.5, 21), (30, 31.9), (11, 31.9), (11.6, 26), lift=1.4, soft=3.0)
    p.shape("hare", (3.2, 22.4), (4.2, 19.4), (8.6, 15.6), (13.6, 13.4), (19, 13.4), (22.8, 15.6), (24.2, 19.5),
            (23, 24), (19, 27.4), (13, 28), (7.6, 26.8), (4.2, 24.8), lift=1.5, soft=2.6)
    p.oval("hare", (15, 21.5), 5, 4, lift=0.6, soft=2.0)
    p.shape("cream", (3.6, 22.8), (5.4, 21.6), (9.4, 22.4), (13, 24.6), (13.4, 27.4), (9, 27.4), (5.2, 25.6),
            lift=0.4, soft=1.4)
    p.shape("cream", (13.6, 28), (19, 27.2), (20, 31.9), (13, 31.9), lift=0.3, soft=1.4)
    # The pale ring round the eye.
    p.oval("cream", (12.9, 19.4), 2.5, 2.1, lift=0.3, soft=1.0)
    # A big dark eye with a warm iris rim and a glint.
    p.dot("#0e0a09", (12, 19), (13, 19), (12, 20), (13, 20), (11, 19), (14, 20))
    p.dot("#5a3a22", (14, 19), (13, 21), (12, 21))
    p.dot("#f6f1e6", (12, 18))
    p.dot("#e7cdb0", (11, 18), (13, 18))
    # Nose and mouth.
    p.dot("#b47468", (3, 21), (3, 22))
    p.dot("#5a3d33", (4, 23), (5, 24), (6, 24))
    return p.finish()


def kakapo_icon():
    """A kakapo's head in profile, facing left: the barred green crown, the pale facial disc and
    the grey parrot beak."""
    p = Sculpt(FRAME, 73, ICON_MATERIALS)
    # Nape and back, cut off at the right and bottom as vanilla's heads are, then the big round head.
    p.shape("moss", (12, 9.5), (19, 5.6), (26, 5.8), (31.9, 9.4), (31.9, 31.9), (9.6, 31.9), (8.6, 27),
            lift=1.6, soft=3.5)
    p.oval("moss", (15.2, 15), 8.8, 8.4, lift=1.5, soft=3.0)
    # Dark bars across the feathers of the crown, nape and back.
    for points in (((13, 9.4), (16.4, 8), (19.6, 8.2)), ((17.4, 12.2), (21, 10.8), (24.8, 11.2)),
                   ((20.6, 16.4), (24.4, 15), (28.4, 15.4)), ((21.8, 21), (25.8, 19.6), (30, 20)),
                   ((20.2, 25.6), (24.2, 24.2), (28.4, 24.6)), ((23.8, 29.8), (27.6, 28.6), (31.9, 29)),
                   ((22.6, 7.4), (26, 7), (29.2, 8.2)), ((25.4, 12.6), (28.6, 12.4), (31.9, 13.4))):
        p.stroke("mossbar", 1.0, *points, lift=-0.2)
    # The facial disc, a pale ruff of fine feathers round the beak and the eye.
    p.shape("disc", (5.4, 14.6), (8.4, 11.2), (12, 10.6), (14.6, 12.4), (15.6, 16), (15.2, 20.4), (13.6, 24.2),
            (10.6, 26.2), (7.2, 25.6), (5, 22.6), (4.4, 18.4), lift=0.7, soft=1.6)
    # The short, hooked grey beak and its small lower half.
    p.shape("beak", (7.6, 15.6), (5.6, 16.2), (3.8, 17.8), (3.0, 20.4), (3.4, 23.2), (4.2, 22.2),
            (5.2, 20.8), (7.4, 20.4), (8.4, 18), lift=0.9, soft=0.8)
    p.shape("beak", (5.2, 21.2), (7.6, 20.8), (8.0, 22.6), (6.4, 23.8), (5.0, 23.2), lift=0.5, soft=0.8)
    # A dark eye with a glint, set in the disc.
    p.dot("#0c0a08", (11, 15), (12, 15), (11, 16), (12, 16))
    p.dot("#f2efe0", (11, 14))
    p.dot("#3a2c1c", (13, 16))
    # The nostril at the base of the beak.
    p.dot("#2a2724", (7, 16))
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
               ("CutenessHighlandCattle", highland, highland_icon),
               ("CutenessKakapo", kakapo, kakapo_icon))
    for name, animal, icon in animals:
        poses = [[frame(animal, state, young, direction) for direction in directions]
                 for state, young in ROWS]
        export(ASSETS / "animal" / f"{name}.png", poses, 2, BLUE, RED)
        export(ASSETS / "icon/32/animal" / f"{name}.png", [[icon()]], 1, RED, "#000084")


if __name__ == "__main__":
    main()
