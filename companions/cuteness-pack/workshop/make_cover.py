"""Build the Cuteness Pack Workshop cover from a real in-game capture. Run with Python and Pillow.

cover_capture.png, beside this script, is a frame of the running game (V71.94 with this pack):
16 x 12 tiles at the settlement view's closest zoom, where every game pixel is drawn as a
4 x 4 block of screen pixels, in late-morning light. It is pasted unscaled, so the scene keeps
the game's own pixel grid; nothing in it is painted or retouched.

Above it sits a title band in the look of the main Polis Workshop image: wide-tracked serif
capitals in a soft gold on near-black. The type is Palatino Linotype, which ships with Windows.

Output: cover.png, 1024 x 1024 PNG.
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
SIZE = 1024
BAND = 256
FONTS = Path("C:/Windows/Fonts")
TITLE_FONT = FONTS / "palab.ttf"
SMALL_FONT = FONTS / "pala.ttf"

INK = (14, 12, 10)
GOLD_TOP = (236, 210, 150)
GOLD_BOTTOM = (170, 124, 62)
GOLD_SOFT = (196, 170, 120)


def tracked_width(draw, text, font, tracking):
    widths = [draw.textlength(ch, font=font) for ch in text]
    return sum(widths) + tracking * (len(text) - 1)


def draw_tracked(draw, x, y, text, font, tracking, fill):
    for ch in text:
        draw.text((x, y), ch, font=font, fill=fill)
        x += draw.textlength(ch, font=font) + tracking


def gold_text(canvas, centre_x, top, text, font, tracking):
    """Tracked capitals filled with a vertical gold gradient, over a soft dark drop shadow."""
    probe = ImageDraw.Draw(canvas)
    width = tracked_width(probe, text, font, tracking)
    ascent, descent = font.getmetrics()
    mask = Image.new("L", canvas.size, 0)
    draw_tracked(ImageDraw.Draw(mask), centre_x - width / 2, top, text, font, tracking, 255)
    shadow = Image.new("L", canvas.size, 0)
    shadow.paste(mask, (3, 4))
    canvas.paste((0, 0, 0), mask=shadow.point(lambda v: v * 7 // 10))
    gradient = Image.new("RGB", canvas.size)
    gd = ImageDraw.Draw(gradient)
    span = ascent + descent
    for y in range(canvas.height):
        f = min(1.0, max(0.0, (y - top) / span))
        gd.line([(0, y), (canvas.width, y)],
                fill=tuple(round(a + (b - a) * f) for a, b in zip(GOLD_TOP, GOLD_BOTTOM)))
    canvas.paste(gradient, mask=mask)
    return width


def band():
    image = Image.new("RGB", (SIZE, BAND), INK)
    draw = ImageDraw.Draw(image)
    # A faint warm vignette, lightest behind the title.
    for y in range(BAND):
        lift = max(0.0, 1.0 - abs(y - BAND * 0.45) / (BAND * 0.6))
        draw.line([(0, y), (SIZE, y)], fill=tuple(round(c + 10 * lift) for c in INK))
    title = ImageFont.truetype(str(TITLE_FONT), 84)
    small = ImageFont.truetype(str(SMALL_FONT), 30)
    width = gold_text(image, SIZE / 2, 52, "CUTENESS PACK", title, 11)
    rule_y = 168
    half = width / 2 + 10
    draw.line([(SIZE / 2 - half, rule_y), (SIZE / 2 + half, rule_y)], fill=(150, 116, 64), width=2)
    for x in (SIZE / 2 - half - 12, SIZE / 2 + half + 12):
        draw.polygon([(x, rule_y - 5), (x + 5, rule_y), (x, rule_y + 5), (x - 5, rule_y)], fill=(176, 140, 82))
    sub = "A POLIS MINI MOD"
    sub_width = tracked_width(draw, sub, small, 9)
    draw_tracked(draw, SIZE / 2 - sub_width / 2, 186, sub, small, 9, GOLD_SOFT)
    # A thin gold line where the band meets the scene.
    draw.line([(0, BAND - 2), (SIZE, BAND - 2)], fill=(92, 72, 40), width=2)
    return image


def main():
    scene = Image.open(HERE / "cover_capture.png").convert("RGB")
    if scene.size != (SIZE, SIZE - BAND):
        raise SystemExit(f"cover_capture.png is {scene.size}, expected {(SIZE, SIZE - BAND)}")
    cover = Image.new("RGB", (SIZE, SIZE), INK)
    cover.paste(band(), (0, 0))
    cover.paste(scene, (0, BAND))
    cover.save(HERE / "cover.png", optimize=True)


if __name__ == "__main__":
    main()
