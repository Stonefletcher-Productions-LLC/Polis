# Polis Workshop package

One Workshop item for Songs of Syx V71, build 71.44 (Steam app **1162750**).

**Status:** the item text describes the co-op-only release. The repository's split is still landing ([split plan](../plan/polis-split.md)); do not publish until the split is in the build, or the description will promise a game the build does not yet deliver. The mod folder is now `build\mod\Polis` and the data folder is `polis`, with the old `sosgsgmp` folder moved once at the main menu.

| Item | Workshop title | Content folder | Published file id |
| --- | --- | --- | --- |
| Mod | SoS: Polis — A Lockstep Multiplayer Mod | `build\mod\Polis` | [`3853740725`](https://steamcommunity.com/sharedfiles/filedetails/?id=3853740725) (unlisted) |

The first upload ran on 2026-12-10 00:56; SteamCMD wrote the id into `workshop_build.mod.vdf`. Its title, description and content were set and replaced the same night through the Steamworks API (the first attempt was rejected with `InvalidParam` because the text was 8,016 characters; Steam's limit is 8,000). The item now carries the co-op-only build (protocol 43, record format 8, engine included, Mod-Commit 0464924, 4.313 MB) and is **unlisted** until the gate in `UPLOAD.md` §6a is met. GitHub carries the same build as the pre-release v1.0.0-beta.1.

## One item, one jar

**Polis** is the mod, and it carries the deterministic engine inside it. SOSDET's classes and patched game classes are merged into the Polis jar at build time ([ADR 0017](../decisions/0017-single-jar-framework.md)), so a player subscribes once, enables one entry in the launcher, and holds one version. The jar has one `_Info.txt`, one version and one game-files code, which is what stops the mismatched engine and mod pair the 9 December playtest ran.

The engine lives in the same repository as the mod, as the `engine/` Gradle subproject ([ADR 0018](../decisions/0018-polis-is-one-repository.md)). Polis's build runs it and merges its jar in; there is no sibling checkout and no `SOSDET_DIR`. The engine stays a general engine other mods may build against, under its MIT licence — Polis is the framework, and mods for multiplayer are built on top of it later.

Two engine copies must never be on the class path: if the launcher's mod list holds a separate SOSDET item as well as Polis, the game refuses to start multiplayer and says so.

## Publishing

1. Upload the mod item (`workshop_build.mod.vdf`) — the engine is inside it.
2. On the Polis item page, set no required items: there is no second item to require.
3. Test on two PCs, unlisted. Subscribe on the second PC from the item link, compare the lobby's game-files code and the play logs, and run a save, a quit and a resumed campaign.
4. Set the item public only when every condition in `UPLOAD.md` §6a is met — the finished co-op split, final docs, a passing two-PC session, the depot check and a final item page.

An engine change means republishing Polis; every release is a framework release.

## Ownership

Published by **Stonefletcher Productions**.

The engine inside the mod is our fork, not a re-upload of FighterX2500's item. It carries the shared-city hash and the co-op pacing work that upstream does not have, and Polis needs that fork. The upstream project is credited on the item page, and its MIT copyright notice is kept. Songs of Syx and the game's own source lines remain Gamatron AB's, under its modding licence. The item is not affiliated with Gamatron AB.

## Files here

| File | Use |
| --- | --- |
| `polis-item.txt` | Title, short description and long description for the item, ready to paste |
| `polis-description.txt` | The long description on its own (BBCode, UTF-8), the text the Steamworks updater sends |
| `workshop_build.mod.vdf` | SteamCMD template for the item |
| `UPLOAD.md` | Runbook: build, upload, item-page settings, verification and rollback |
| `engine-item.txt` | **Archived.** The old standalone SOSDET item text: the engine now ships inside Polis and its source is `engine/` |
| `workshop_build.engine.vdf` | **Archived.** The old standalone SOSDET upload template; only Polis is published |
