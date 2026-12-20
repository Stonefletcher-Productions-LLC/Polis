# Cuteness Pack

A standalone content pack for Songs of Syx V71. It adds three wild animals, two of them with their own pastures, pets that subjects keep, and five decorations, including two walkable flower plantings.

| Animal | Wild habitat | Pasture output |
| --- | --- | --- |
| Jackrabbit | Dry, open ground in hot and temperate climates | High livestock output and a little meat |
| Highland cattle | Cold, open terrain | Modest amounts of meat, leather, and cloth |
| Kakapo | Forest in hot and temperate climates | No pasture. Hunters get a little meat. |

Use jackrabbit pastures to supply Livestock for expanding either herd. Highland cattle provide finished cloth through the game's Fabric resource. Stock the pastures with the game's normal Livestock resource. Herders deliver it to the pasture, where young animals appear and mature through the native pasture system. Soil fertility affects capacity. Highland cattle occupy more pasture space per animal than aurochs and have a stronger cold-climate production bonus.

## Pets and the Kennel

Build a Kennel from the Crafting menu. It is a workshop: keepers turn Livestock into Pets, four Pets for each head of Livestock. One full-size jackrabbit pasture supplies Pets for roughly 350 to 450 subjects.

Pets are a resource that subjects keep, the way they wear Jewelry. Open the Access tab and raise the Pets target for the classes and species that may keep one. Subjects then collect a Pet from a market or a warehouse on their next shopping trip. A Pet lasts about four years, so a city keeps using a small, steady amount of Livestock.

At settlement zoom, a pet owner outdoors is followed by a young jackrabbit, Highland calf or kakapo. When you update from 0.3.1, about a quarter of jackrabbit owners and a quarter of calf owners get a kakapo. The rest keep their old companion. Each owner keeps the same kind of companion across saves. The follower is cosmetic and uses no animal jobs, feed, or pathfinding.

A Pet makes its owner happier, and a subject without one loses nothing. Tilapi value Pets the most. Garthimi and Argonosh get nothing from them. Other players and factions can trade Pets.

## Stained-Glass Mosaic

Build the walkable glass rosette from the Decorations menu using cut stone and gems. While placing it, hold Ctrl and scroll to choose a 1?1, 2?2, or 3?3 footprint. It has its own monument fulfillment entry. Humans, Dondorians, Cantors, and Amevias get the strongest preference. Cretonians and Tilapi get a smaller benefit. Argonosh and Garthimi are neutral.

## Root Lantern

Build it from wood and stone in the Decorations menu. Hold Ctrl and scroll during placement to choose 1?1, 2?2, or 3?3. The larger sizes spread the lantern's light environment and monument influence farther. Tilapi and Cretonians prefer it to the regular Torch. Argonosh get a small benefit, while Humans favor the regular Torch.

The lantern is a light monument with a flickering sprite. At night it casts real light on the ground around it, warm like a torch: a candle's glow at 1x1 and a torch's at 2x2 and 3x3. Lanterns already standing in a settlement light up within a few seconds after the update, without rebuilding. Hearths still provide the warming service.

## Rain Chimes

Build Rain Chimes from stone and metal in the Decorations menu. Ctrl-scroll chooses one, two, or three bells. Amevias have the strongest preference, while Humans and Dondorians get smaller benefits. During rain, nearby chimes periodically ring with a lower pitch for larger sizes. Their sound uses the game's effects volume.

## Flower plantings

In the Decorations menu, choose **Poppy and Cornflower Verge** for a field edge or path border. Each planting costs wood. Rotate the flowering edge toward the path and mix sizes to taper the border. Four flower arrangements vary the spacing along long runs.

Choose **Bluebell and Wood Anemone Drift** for a woodland clearing or a patch beside a Root Lantern. These plantings cost wood and stone. Turn the patches in different directions and leave grass between them for a loose, irregular bed.

Both plantings are walkable. Hold Ctrl and scroll during placement to switch between 1x1, 2x2, and 3x3 footprints. They are optional decorations with zero base standing for citizens, nobles, and slaves.

## Install

We tested 0.3.1 on V71.94 and 0.3.2 on V71.95. Both use the V71 content folder.

To build from source, set `SOS_GAME_DIR` to the game folder and use JDK 21. Run `gradlew.bat assembleCutenessPack` from the repository root for the pinned V71.94 build. For V71.95, run `gradlew.bat assembleCutenessPack -x verifyGameJar` to skip the repository's V71.94 check for this build. Copy the built `build/mod/CutenessPack` folder into the game's `mods` folder. Enable **Cuteness Pack** in the launcher and start a new settlement so the wild animals can spawn during map generation. Keep the pack enabled for that save. Our 0.3.1 test settlement loaded with 0.3.2. The game places wild animals when it makes the map, so start a new settlement for a chance to see wild kakapo. The Pet resource of 0.2.0 changes the resource list, so a settlement started with an earlier version of the pack needs a new start. Before updating a settlement from an earlier build of the pack, empty the output storage at existing Highland cattle pastures to preserve the old Livestock stock. Polis is optional. In a Polis campaign, every player needs the same pack version and mod load order. Polis's regular third-party mod warning still applies.

| Platform | Mods folder |
| --- | --- |
| Windows | `%APPDATA%\songsofsyx\mods` |
| Linux and Steam Deck | `~/.local/share/songsofsyx/mods` |
| macOS | `~/Library/Application Support/songsofsyx/mods` |

## Art source

The checked-in PNGs are ready to use. To regenerate them, run `python companions/cuteness-pack/draw_animals.py` from the repository root with Pillow installed. The game expands each northern and northeastern frame into all eight directions. Each sheet includes juvenile and adult movement, resting, grazing, remains, and bones. The script draws the jackrabbit, Highland cattle and kakapo, and the output is the same byte for byte on every run.

Regenerate the Pet resource sprite and icon with `python companions/cuteness-pack/draw_pet.py`.

Regenerate the stained-glass monument sheet with `python companions/cuteness-pack/draw_mosaic.py`.

Regenerate the Root Lantern sheets with `python companions/cuteness-pack/draw_root_lantern.py`.

Regenerate the Rain Chimes sheets and bell sound with `python companions/cuteness-pack/generate_rain_chimes.py`.

Regenerate the flower sheets with `python companions/cuteness-pack/draw_poppy_verge.py` and `python companions/cuteness-pack/draw_bluebell_drift.py`.

The mosaic, Root Lantern and Rain Chimes generators share the shading helpers in `deco_shading.py` (normal maps, cavity shading and colour ramps); it is imported, not run. Rebuild the Workshop cover with `python companions/cuteness-pack/workshop/make_cover.py`, which adds the title band to the in-game capture `workshop/cover_capture.png` and writes `workshop/cover.png`.
