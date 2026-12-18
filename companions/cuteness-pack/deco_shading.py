"""Shared shading helpers for the decoration generators (mosaic, lantern, chimes).

The generators paint a material map (one id per pixel) at each native size, build a
height field from it, and derive three things from that height field:

* the normal map, in the game's convention, read from snake2d's light shaders
  (``normal = texture(Tnormal).rgb * 2 - 1``, dotted with ``light - pixel`` in screen
  pixels, whose y axis points down) and confirmed on the vanilla monument sheets:
  ``R = 128 + 127 * nx`` (x to the sprite's right), ``G = 128 + 127 * ny`` (y DOWN the
  sprite), ``B = 128 + 127 * nz`` (toward the viewer);
* cavity occlusion, so crevices and contact edges go dark as on vanilla sprites;
* a mild baked key light, so the form still reads under flat ambient light.

Colour comes from hand-picked ramps whose dark keys are cooler and less saturated and
whose light keys are warmer. Every random source takes a fixed seed.
"""

import math
import random

# Mild key light baked into the colour: upper left, fairly high (screen y points down).
_KEY = (-0.45, -0.55, 0.70)
_KEY_LEN = math.sqrt(sum(c * c for c in _KEY))
KEY = tuple(c / _KEY_LEN for c in _KEY)


def hex_keys(*pairs):
    """Build ramp keys from (t, "#rrggbb") pairs."""
    return [(t, tuple(int(c[i:i + 2], 16) for i in (1, 3, 5))) for t, c in pairs]


# Shared colour ramps. The game multiplies the sprite by the scene light and lights it again
# from the normal map, so these were judged in captures under neutral temperate daylight, beside
# a vanilla sculpture and stone pool: the rim stone renders about as light as their stone.
STONE = hex_keys((0.0, "#1f1d22"), (0.22, "#433d3c"), (0.48, "#6f675f"),
                 (0.74, "#958b7e"), (1.0, "#bab1a2"))
# Still water in a stone bowl: dark, grey and only faintly blue-green.
STILL_WATER = hex_keys((0.0, "#11171b"), (0.3, "#222e33"), (0.55, "#37474b"),
                       (0.8, "#566a6a"), (1.0, "#8a9c96"))


def clamp(value, low=0.0, high=1.0):
    return low if value < low else high if value > high else value


def ids_from_image(image):
    """Read a mode "L" material image into a flat list of ids."""
    return list(image.get_flattened_data())


def white_noise(seed, size):
    rnd = random.Random(seed)
    return [rnd.uniform(-1.0, 1.0) for _ in range(size * size)]


class ValueNoise:
    """Smooth value noise on a wrapped lattice, sampled at any real coordinates."""

    def __init__(self, seed, period=64):
        rnd = random.Random(seed)
        self.period = period
        self.table = [rnd.uniform(-1.0, 1.0) for _ in range(period * period)]

    def __call__(self, u, v):
        p = self.period
        x0 = math.floor(u)
        y0 = math.floor(v)
        fx = u - x0
        fy = v - y0
        fx = fx * fx * (3 - 2 * fx)
        fy = fy * fy * (3 - 2 * fy)
        x0 %= p
        y0 %= p
        x1 = (x0 + 1) % p
        y1 = (y0 + 1) % p
        t = self.table
        top = t[y0 * p + x0] * (1 - fx) + t[y0 * p + x1] * fx
        bottom = t[y1 * p + x0] * (1 - fx) + t[y1 * p + x1] * fx
        return top * (1 - fy) + bottom * fy


def blur(grid, size, radius, passes=2):
    """Separable box blur, repeated to approximate a gaussian; edges clamp."""
    if radius <= 0:
        return list(grid)
    out = list(grid)
    width = 2 * radius + 1
    for _ in range(passes):
        tmp = [0.0] * (size * size)
        for y in range(size):
            row = y * size
            for x in range(size):
                total = 0.0
                for k in range(-radius, radius + 1):
                    total += out[row + min(size - 1, max(0, x + k))]
                tmp[row + x] = total / width
        for y in range(size):
            for x in range(size):
                total = 0.0
                for k in range(-radius, radius + 1):
                    total += tmp[min(size - 1, max(0, y + k)) * size + x]
                out[y * size + x] = total / width
    return out


def distance_inside(mask, size):
    """Chamfer distance (pixels) from each True pixel to the nearest False pixel.

    Pixels beyond the grid count as False, so a shape touching the border still bevels.
    """
    big = 1e9
    d = [big if m else 0.0 for m in mask]
    diagonal = math.sqrt(2.0)

    def at(x, y):
        if 0 <= x < size and 0 <= y < size:
            return d[y * size + x]
        return 0.0

    for y in range(size):
        for x in range(size):
            i = y * size + x
            if d[i]:
                d[i] = min(d[i], at(x - 1, y) + 1, at(x, y - 1) + 1,
                           at(x - 1, y - 1) + diagonal, at(x + 1, y - 1) + diagonal)
    for y in range(size - 1, -1, -1):
        for x in range(size - 1, -1, -1):
            i = y * size + x
            if d[i]:
                d[i] = min(d[i], at(x + 1, y) + 1, at(x, y + 1) + 1,
                           at(x + 1, y + 1) + diagonal, at(x - 1, y + 1) + diagonal)
    return d


def bevel(distance, width):
    """Rounded (quarter-circle) profile rising from 0 at an edge to 1 at ``width``."""
    if width <= 0:
        return 1.0
    s = clamp(distance / width)
    return math.sqrt(1.0 - (1.0 - s) * (1.0 - s))


def surface_normals(height, size, opaque, strength, max_step=None):
    """Unit normals from a height field (pixels); ground outside the sprite is height 0.

    ``max_step`` caps each one-pixel height difference. Seen from above, a part standing
    well over what lies beside it (a beam over a basin) shows its rounded top, not a
    vertical wall, so its edge should tilt like a bevel rather than lie on its side.
    """
    def h(x, y):
        if 0 <= x < size and 0 <= y < size and opaque[y * size + x]:
            return height[y * size + x]
        return 0.0

    def step(a, b):
        d = a - b
        if max_step is not None:
            d = clamp(d, -max_step, max_step)
        return d

    normals = []
    for y in range(size):
        for x in range(size):
            if not opaque[y * size + x]:
                normals.append((0.0, 0.0, 1.0))
                continue
            here = height[y * size + x]
            dx = (step(h(x + 1, y), here) + step(here, h(x - 1, y))) * 0.5
            dy = (step(h(x, y + 1), here) + step(here, h(x, y - 1))) * 0.5
            nx = -dx * strength
            ny = -dy * strength
            length = math.sqrt(nx * nx + ny * ny + 1.0)
            normals.append((nx / length, ny / length, 1.0 / length))
    return normals


def encode_normal(normal):
    return tuple(int(round(128 + 127 * clamp(c, -1.0, 1.0))) for c in normal)


def key_light(normal):
    """Baked key light relative to a flat surface: 0 when flat, + toward the key."""
    return (normal[0] * KEY[0] + normal[1] * KEY[1] + normal[2] * KEY[2]) - KEY[2]


def cavity(height, size, radius):
    """How far each pixel sits below its surroundings (positive in crevices)."""
    around = blur(height, size, radius)
    return [a - h for a, h in zip(around, height)]


def ramp(keys, t):
    """Interpolate a colour ramp given as [(t, (r, g, b)), ...] sorted by t."""
    t = clamp(t)
    for (t0, c0), (t1, c1) in zip(keys, keys[1:]):
        if t <= t1:
            f = 0.0 if t1 == t0 else (t - t0) / (t1 - t0)
            return tuple(int(round(a + (b - a) * f)) for a, b in zip(c0, c1))
    return keys[-1][1]
