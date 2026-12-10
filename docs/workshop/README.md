# Polis Workshop package

One Workshop item for Songs of Syx V71, build 71.94 (Steam app **1162750**).

**Status:** the item text describes the co-op-only release. The co-op split is in [the GitHub beta](https://github.com/Stonefletcher-Productions-LLC/Polis/releases/tag/v1.0.0-beta.1). The Workshop item is unlisted pending the two-PC checks below. The mod folder is now `build\mod\Polis` and the data folder is `polis`, with the old `sosgsgmp` folder moved once at the main menu.

| Item | Workshop title | Content folder | Published file id |
| --- | --- | --- | --- |
| Mod | Polis - Co-op Multiplayer for Songs of Syx [0.71.94] (proposed) | `build\mod\Polis` | [`3853740725`](https://steamcommunity.com/sharedfiles/filedetails/?id=3853740725) (recorded as unlisted) |

The first upload ran on 2026-12-10 at 00:56. SteamCMD wrote the ID into `workshop_build.mod.vdf`. The co-op-only build and page metadata were later updated through Steamworks. The page copy now names 0.71.94. The release gate in [UPLOAD.md §6a](UPLOAD.md#6a-hold-public-until-the-rework-is-complete) keeps the item unlisted.

## Page review, 2026-12-10

- The [item page](https://steamcommunity.com/sharedfiles/filedetails/?id=3853740725) returned HTTP 200 signed out. It showed the title `[0.71.94] SoS: Polis — A Lockstep Multiplayer Mod` and the previous description, including 2–8 players and an open-source link below the introduction. No tags, additional screenshots or required items were displayed. A removal banner was present in the HTML with `display: none`. Direct-link access is consistent with the VDF's unlisted setting (3), but the signed-out page does not expose the exact setting.
- The 1280×720 Steam preview matched `docs/assets/polis-workshop.jpg` byte for byte. Keep it. Add current-build screenshots of two named player cursors in the shared settlement, the shared world map, and an NPC battle if available. There are no current gallery screenshots to replace.
- Keep the tag list empty for now. The [Songs of Syx catalog](https://steamcommunity.com/workshop/browse?appid=1162750&l=english&section=home) has no multiplayer filter. If a category is needed for discovery, the closest existing choice is **Tweaks and Balance → Overhauls**. The proposed title spells out co-op multiplayer and preserves the exact build number.
- The [origin repository](https://github.com/Stonefletcher-Productions-LLC/Polis) returned HTTP 200 without authentication. Steam renders its Workshop links through `steamcommunity.com/linkfilter/`. The [Steam formatting guide](https://steamcommunity.com/comment/Recommendation/formattinghelp) documents `[url=...]`, and [Steam Support](https://help.steampowered.com/en/faqs/view/628C-E332-BD8C-4D36) describes when community links may be hidden.
- The draft uses 2–16 total players, matching [the lobby limits](../../mod/src/main/java/polis/lobby/LobbySettings.java), the lobby admission checks and [spec §3](../spec.md#3-players-and-platform). The root README still says 2–8. The prior Steam playtest claim does not establish two-PC acceptance for 0.71.94. The current draft keeps that validation pending.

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
