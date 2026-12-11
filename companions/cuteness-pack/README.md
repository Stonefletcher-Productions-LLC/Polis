# Cuteness Pack

A standalone animal pack for Songs of Syx V71.94. It adds two wild species, original pixel sprites and icons, and a pasture for each species.

| Animal | Wild habitat | Pasture output |
| --- | --- | --- |
| Jackrabbit | Dry, open ground in hot and temperate climates | Modest meat and livestock |
| Highland cattle | Cold, open terrain | Meat, leather, and livestock |

Stock the pastures with the game's normal Livestock resource. Herders deliver it to the pasture, where young animals appear and mature through the native pasture system. Soil fertility affects capacity. Highland cattle occupy more pasture space per animal than aurochs and have a stronger cold-climate production bonus.

## Install

Copy the [CutenessPack](CutenessPack) folder, including its `_Info.txt` and `V71` directory, into the game's `mods` folder. Enable **Cuteness Pack** in the launcher and start a new settlement so the wild animals can spawn during map generation. Keep the pack enabled for that save. Polis is optional. In a Polis campaign, every player needs the same pack version and mod load order. Polis's regular third-party mod warning still applies.

| Platform | Mods folder |
| --- | --- |
| Windows | `%APPDATA%\songsofsyx\mods` |
| Linux and Steam Deck | `~/.local/share/songsofsyx/mods` |
| macOS | `~/Library/Application Support/songsofsyx/mods` |

## Art source

The checked-in PNGs are ready to use. To regenerate them, run `python companions/cuteness-pack/draw_animals.py` from the repository root with Pillow installed. The game expands each northern and northeastern frame into all eight directions. Each sheet includes juvenile and adult movement, resting, grazing, remains, and bones.
