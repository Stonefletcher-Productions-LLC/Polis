"""Generate the Rain Chimes sprites and original mono bell sound."""

from array import array
from math import exp, pi, sin
from pathlib import Path
import sys
import wave

from PIL import Image, ImageDraw


def draw_chimes(count):
    image=Image.new("RGBA",(48,48))
    p=ImageDraw.Draw(image)
    p.polygon([(10,12),(34,12),(42,22),(39,37),(33,43),(14,43),(6,35),(5,22)],fill="#615749")
    p.polygon([(11,14),(33,14),(40,23),(37,36),(32,41),(15,41),(8,34),(7,23)],fill="#a18e75")
    p.polygon([(13,17),(31,17),(37,24),(34,34),(30,38),(16,38),(11,33),(10,24)],fill="#526c70")
    p.polygon([(14,19),(30,19),(35,25),(32,33),(29,36),(17,36),(13,32),(12,25)],fill="#6a8c8c")
    p.line([(10,33),(16,39),(31,39),(36,34)],fill="#bdad8e",width=2)
    p.line([(16,31),(20,29),(27,29),(31,31)],fill="#8eaaa4",width=2)
    p.line([(21,33),(26,33)],fill="#9bb3ac")
    p.line([(20,26),(24,25),(29,26)],fill="#789c98")
    p.line([(8,15),(19,10),(30,10),(38,15)],fill="#55483b",width=5)
    p.line([(9,13),(20,9),(30,9),(38,13)],fill="#8c7155",width=2)
    for x,y in ((8,15),(38,15)):
        p.rectangle((x-2,y-2,x+2,y+3),fill="#60503e")
        p.rectangle((x-1,y-2,x+1,y),fill="#ae9169")
    bells={1:[(23,12,6,11)],2:[(17,13,4,8),(29,12,5,10)],3:[(14,14,3,7),(23,11,5,9),(32,14,3,7)]}
    for x,y,w,h in bells[count]:
        p.line([(x,y-2),(x,y+5)],fill="#4e4036",width=2)
        p.polygon([(x-2,y+4),(x+2,y+4),(x+w,y+h),(x+w,y+h+2),
                   (x-w,y+h+2),(x-w,y+h)],fill="#65503a")
        p.polygon([(x-1,y+5),(x+1,y+5),(x+w-1,y+h),(x+w-1,y+h+1),
                   (x-w+1,y+h+1),(x-w+1,y+h)],fill="#b99153")
        p.line([(x-w+1,y+h),(x+w-1,y+h)],fill="#d4ac70")
        p.point((x,y+h+3),fill="#544538")
    return image

def save_sprite(sprite, size, output):
    side = size * 16
    gutter = 3 if size == 1 else 6
    panel = side + 2 * gutter
    atlas = Image.new("RGBA", (panel * 2, panel))
    normal = Image.new("RGBA", sprite.size, (128, 128, 255, 0))
    normal.putalpha(sprite.getchannel("A"))
    atlas.paste(sprite, (gutter, gutter))
    atlas.paste(normal, (panel + gutter, gutter))
    atlas.save(output, optimize=True)


def save_sound(output):
    rate = 22050
    duration = 1.6
    # Inharmonic partials and progressively shorter upper modes give the bell its strike and tail.
    partials = ((487, 0.33, 2.4), (966, 0.20, 3.5), (1313, 0.13, 5.7),
                (2131, 0.08, 9.5), (3069, 0.05, 21.0))
    samples = array("h")
    for index in range(int(rate * duration)):
        time = index / rate
        envelope = min(1.0, time / 0.004, (duration - time) / 0.08)
        signal = sum(amplitude * exp(-decay * time) * sin(2 * pi * frequency * time)
                     for frequency, amplitude, decay in partials)
        samples.append(round(24000 * envelope * signal))
    if sys.byteorder != "little":
        samples.byteswap()
    output.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(output), "wb") as wav:
        wav.setparams((1, 2, rate, 0, "NONE", "not compressed"))
        wav.writeframes(samples.tobytes())


def main():
    assets = Path(__file__).resolve().parent / "CutenessPack/V71/assets"
    for size in (1, 2, 3):
        side = size * 16
        sprite = draw_chimes(size).resize((side, side), Image.Resampling.NEAREST)
        save_sprite(sprite, size, assets / f"sprite/game/{size}x{size}/CUTENESS_RAIN_CHIMES.png")
    save_sound(assets / "audio/mono/cuteness/RainBell.wav")


if __name__ == "__main__":
    main()
