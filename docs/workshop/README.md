# Polis Workshop package

One Workshop item for Songs of Syx V71, build 71.44 (Steam app **1162750**).

**Status:** the item text describes the co-op-only release. The repository's split is still landing ([split plan](../plan/polis-split.md)); do not publish until the split is in the build, or the description will promise a game the build does not yet deliver. The mod folder is now `build\mod\Polis` and the data folder is `polis`, with the old `sosgsgmp` folder moved once at the main menu.

| Item | Workshop title | Content folder | Published file id |
| --- | --- | --- | --- |
| Mod | SoS: Polis — A Lockstep Multiplayer Mod | `SOSGSGMP\build\mod\Polis` | `PUBLISHEDFILEID_POLIS` |

The id is a placeholder until the first upload. SteamCMD writes the real id into `workshop_build.mod.vdf`; copy it into this table.

## One item, one jar

**Polis** is the mod, and it carries the deterministic engine inside it. SOSDET's classes and patched game classes are merged into the Polis jar at build time ([ADR 0017](../decisions/0017-single-jar-framework.md)), so a player subscribes once, enables one entry in the launcher, and holds one version. The jar has one `_Info.txt`, one version and one game-files code, which is what stops the mismatched engine and mod pair the 9 December playtest ran.

The engine keeps its own repository, its own build and its own MIT licence. Polis still compiles against the engine jar; the merge is a packaging step. Other mods may still build against the engine on its own — Polis is the framework, and mods for multiplayer are built on top of it later.

Two engine copies must never be on the class path: if the launcher's mod list holds a separate SOSDET item as well as Polis, the game refuses to start multiplayer and says so.

## Publishing

1. Upload the mod item (`workshop_build.mod.vdf`) — the engine is inside it.
2. On the Polis item page, set no required items: there is no second item to require.
3. Test on two PCs, unlisted. Subscribe on the second PC from the item link, compare the lobby's game-files code and the play logs, and run a save, a quit and a resumed campaign.
4. Set the item public.

An engine change means republishing Polis; every release is a framework release.

## Ownership

Published by **Stonefletcher Productions**.

The engine inside the mod is our fork, not a re-upload of FighterX2500's item. It carries the shared-city hash and the co-op pacing work that upstream does not have, and Polis needs that fork. The upstream project is credited on the item page, and its MIT copyright notice is kept. Songs of Syx and the game's own source lines remain Gamatron AB's, under its modding licence. The item is not affiliated with Gamatron AB.

## Files here

| File | Use |
| --- | --- |
| `polis-item.txt` | Title, short description and long description for the item |
| `workshop_build.mod.vdf` | SteamCMD template for the item |
| `UPLOAD.md` | Runbook: build, upload, item-page settings, verification and rollback |
| `engine-item.txt` | **Retired for players.** The old standalone SOSDET item text, kept for modders |
| `workshop_build.engine.vdf` | **Retired for players.** The old standalone SOSDET upload template, kept for modders |
