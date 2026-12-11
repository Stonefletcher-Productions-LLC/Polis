# Cuteness Pack

A standalone content pack for Songs of Syx V71.94. It adds two wild animals with their own pastures and two decorations, a stained-glass floor mosaic and the Root Lantern.

| Animal | Wild habitat | Pasture output |
| --- | --- | --- |
| Jackrabbit | Dry, open ground in hot and temperate climates | Modest meat and livestock |
| Highland cattle | Cold, open terrain | Meat, leather, and livestock |

Stock the pastures with the game's normal Livestock resource. Herders deliver it to the pasture, where young animals appear and mature through the native pasture system. Soil fertility affects capacity. Highland cattle occupy more pasture space per animal than aurochs and have a stronger cold-climate production bonus.

## Stained-Glass Mosaic

Build the walkable glass rosette from the Decorations menu using cut stone and gems. While placing it, hold Ctrl and scroll to choose a 1?1, 2?2, or 3?3 footprint. It has its own monument fulfillment entry. Humans, Dondorians, Cantors, and Amevias get the strongest preference. Cretonians and Tilapi get a smaller benefit. Argonosh and Garthimi are neutral.

## Root Lantern

Build it from wood and stone in the Decorations menu. Hold Ctrl and scroll during placement to choose 1?1, 2?2, or 3?3. The larger sizes spread the lantern's light environment and monument influence farther. Tilapi and Cretonians prefer it to the regular Torch. Argonosh get a small benefit, while Humans favor the regular Torch.

The lantern is a light monument with a flickering sprite. Hearths still provide the warming service.

## Install

Copy the [CutenessPack](CutenessPack) folder, including its `_Info.txt` and `V71` directory, into the game's `mods` folder. Enable **Cuteness Pack** in the launcher and start a new settlement so the wild animals can spawn during map generation. Keep the pack enabled for that save. Polis is optional. In a Polis campaign, every player needs the same pack version and mod load order. Polis's regular third-party mod warning still applies.

| Platform | Mods folder |
| --- | --- |
| Windows | `%APPDATA%\songsofsyx\mods` |
| Linux and Steam Deck | `~/.local/share/songsofsyx/mods` |
| macOS | `~/Library/Application Support/songsofsyx/mods` |

## Art source

The checked-in PNGs are ready to use. To regenerate them, run `python companions/cuteness-pack/draw_animals.py` from the repository root with Pillow installed. The game expands each northern and northeastern frame into all eight directions. Each sheet includes juvenile and adult movement, resting, grazing, remains, and bones.

Regenerate the stained-glass monument sheet with `python companions/cuteness-pack/draw_mosaic.py`.

Regenerate the Root Lantern sheets with `python companions/cuteness-pack/draw_root_lantern.py`.
