# Polis Workshop package

Two Workshop items for Songs of Syx V71, build 71.44 (Steam app **1162750**).

**Status:** the item text describes the co-op-only release. The repository's split is still landing ([split plan](../plan/polis-split.md)); do not publish until the split is in the build, or the description will promise a game the build does not yet deliver. The mod folder is now `build\mod\Polis` and the data folder is `polis`, with the old `sosgsgmp` folder moved once at the main menu.

| Item | Workshop title | Content folder | Published file id |
| --- | --- | --- | --- |
| Engine | SOSDET — Deterministic Engine for Songs of Syx | `Songs-of-Syx-Deterministic-Engine\build\mod\SOSDET` | `PUBLISHEDFILEID_ENGINE` |
| Mod | SoS: Polis — A Lockstep Multiplayer Mod | `SOSGSGMP\build\mod\Polis` | `PUBLISHEDFILEID_POLIS` |

The ids are placeholders until the first upload. SteamCMD writes the real ids into the two `.vdf` files; copy them into this table.

## Which is which

**SOSDET** is the deterministic engine. It has no network code, no menu and no visible feature by itself. It makes the same save, seed and commands produce the same game on every PC.

**Polis** is the co-op mod. It sends the players' commands, runs the lobby, and gives two to eight players one shared settlement, tick for tick. It needs SOSDET; SOSDET does not need it.

The game loads each Workshop item as one mod folder, so they cannot be one item. The launcher must list SOSDET above Polis.

## Order of publishing

1. Upload the engine item first (`workshop_build.engine.vdf`). Its id must exist before the mod can require it.
2. Upload the mod item (`workshop_build.mod.vdf`).
3. On the Polis item page, set the SOSDET item as a **required item**. This is not a VDF field.
4. Test the pair from two PCs, unlisted. Subscribe on the second PC from the item links, compare the lobby's game-files code and the play logs.
5. Set both items public, engine first if you want the mod's required item to resolve for a new subscriber immediately.

Keep both items on the same version. A subscriber who updates one but not the other is refused by the lobby, which is the intended behaviour.

## Ownership

Published by **Stonefletcher Productions**.

The engine item is ours as well, not a re-upload of FighterX2500's item. Our engine fork carries the shared-city hash and the co-op pacing work that upstream does not have, and Polis needs that fork. The upstream project is credited on the item page, and its MIT copyright notice is kept. Songs of Syx and the game's own source lines remain Gamatron AB's, under its modding licence. Neither item is affiliated with Gamatron AB.

## Files here

| File | Use |
| --- | --- |
| `polis-item.txt` | Title, short description and long description for the mod item |
| `engine-item.txt` | The same for the engine item |
| `workshop_build.mod.vdf` | SteamCMD template for the mod |
| `workshop_build.engine.vdf` | SteamCMD template for the engine |
| `UPLOAD.md` | Runbook: build, upload, item-page settings, verification and rollback |
