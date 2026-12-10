# Uploading Polis and SOSDET to the Steam Workshop

Runbook for the two Workshop items. App **1162750** (Songs of Syx). The mod item and the engine item are separate because the game treats each Workshop item as one mod folder.

Work from `E:\Other_DevWork\SoSMP\SOSGSGMP\docs\workshop\`. The two `.vdf` files are the upload templates; the two `-item.txt` files hold the text to paste on the item pages.

## Before the first upload

- [ ] Both mods are built from the commits you mean to ship, in this order: engine, then mod.
- [ ] The engine build is at `E:\GameModding\Songs-of-Syx-Deterministic-Engine\build\mod\SOSDET` (`_Info.txt`, `V71\script\SOSDET.jar`).
- [ ] The mod build is at `E:\Other_DevWork\SoSMP\SOSGSGMP\build\mod\Polis` (`_Info.txt`, `V71\script\Polis.jar`).
- [ ] The mod is the co-op-only build. The old separate-city lobby choice is gone before this item is published.
- [ ] `docs\assets\polis-workshop.jpg` and `docs\assets\sosdet-workshop.jpg` exist. Steam needs a real preview file; the Workshop preview is normally square. `docs\assets\polis-hero.jpg` exists as source art, so make the square image from it. Point the engine template at the same image if you only make one.
- [ ] Both descriptions carry the open-source line and both repository links: `https://github.com/Stonefletcher-Productions-LLC/Polis` and `https://github.com/Stonefletcher-Productions-LLC/Songs-of-Syx-Deterministic-Engine`.
- [ ] The Polis item page names the SOSDET item as a required item. That is set on the item page, not in the VDF.
- [ ] You know which Steam account owns both items. It should be the account that will keep them; a Workshop item is tied to the account that created it.

## 1. Install steamcmd

SteamCMD is Steam app **1007**. Valve distributes it as a zip:

1. Download `https://steamcdn-a.akamaihd.net/client/installer/steamcmd.zip`.
2. Extract it to a tools folder on `F:`, for example `F:\SteamCMD`. Do not put it under the repository.
3. Run `steamcmd.exe` once so it updates itself. If you already have a SteamCMD install, `steamcmd.exe +app_update 1007 validate +quit` updates the tool.

## 2. Log in

```
cd /d F:\SteamCMD
steamcmd.exe
```

At the `Steam>` prompt, log in:

```
login <owner-account>
```

SteamCMD then asks for the password and, if Steam Guard is on, a code. Type the password at the prompt. **Never print it, put it on the command line, save it in a script, or paste it into an issue or chat.** If someone else runs this step, take the password from the local credential vault and type it at the prompt.

Keep this SteamCMD console open for both uploads and type `quit` when you are done. If you prefer one command per upload, `steamcmd.exe +login <owner-account> +workshop_build_item "<vdf>" +quit` works, but it asks for the password again each time.

## 3. Build the engine, then the mod

Engine first:

```
cd /d E:\GameModding\Songs-of-Syx-Deterministic-Engine
gradlew.bat build
```

The result is `build\mod\SOSDET`. Check that its `_Info.txt` says `NAME: "SOSDET"` and that `V71\script\SOSDET.jar` is newer than the last upload.

Then the mod, pointing at that engine build:

```
cd /d E:\Other_DevWork\SoSMP\SOSGSGMP
set SOS_GAME_DIR=D:\SteamLibrary\steamapps\common\Songs of Syx
set SOSDET_DIR=E:\GameModding\Songs-of-Syx-Deterministic-Engine
gradlew.bat build
```

The result is the mod folder in `build\mod\`. Check its `_Info.txt` says `NAME: "Polis"` and its version matches the one you will put in the changenote.

## 4. Upload

Upload the engine first. Its first upload creates the item and writes its id into `workshop_build.engine.vdf`. At the SteamCMD prompt:

```
workshop_build_item "E:\Other_DevWork\SoSMP\SOSGSGMP\docs\workshop\workshop_build.engine.vdf"
```

Open `workshop_build.engine.vdf` and note the `publishedfileid` that SteamCMD wrote back. Use that item when you set the mod's required item in step 5. Do not set the id to 0 again on an update.

Upload the mod:

```
workshop_build_item "E:\Other_DevWork\SoSMP\SOSGSGMP\docs\workshop\workshop_build.mod.vdf"
```

Both templates start at `visibility "3"` (unlisted). That is deliberate: the second PC can subscribe from the item link while the item is not public, and it keeps a half-published pair out of the Workshop lists. Private (`2`) would not work for that second account, because only the owner can see a private item.

## 5. Set the item pages

On each item page (Steam may take a minute to show a new item). If Steam says the account must accept the Workshop Legal Agreement, accept it on the item page before the item can go public:

**Both items**

- Title and description: paste from `polis-item.txt` or `engine-item.txt`. Steam BBCode works in the description.
- Preview image: confirm the one the VDF uploaded, or replace it.
- Visibility: keep unlisted until the verification below passes, then set public.
- Language: English.
- Tags: pick what the item page offers for Songs of Syx. At least **Mod**; add **Multiplayer** if it is offered. Check on the item page rather than guessing a tag that the game does not define.
- Change note: the first entry in the changelog below.

**Polis item only**

- **Required items:** add the SOSDET item. This cannot be set in the `.vdf`; the Workshop build file has no key for it. Set it on the item page.
- Confirm the description's open-source line and both repository links are present.

**SOSDET item only**

- No required items of its own. Polis requires SOSDET, not the other way round.

## 6. Verify with two PCs

Do this before changing visibility.

1. On both PCs, subscribe to both items from their item links and wait for Steam to finish downloading. Restart Steam or the game if the launcher does not list them.
2. In the launcher, enable **SOSDET first**, then **Polis**. Both must be ticked; the order matters.
3. Start the game. If SOSDET is off, or the two PCs have different builds, the game says so at start-up or the lobby refuses the joining PC.
4. On one PC choose Multiplayer, create lobby, choose the difficulty and map options, then create Steam lobby, or create (Direct IP) for an IP game. On the other, choose join through Steam or join by IP.
5. In the lobby, compare the **Game files** code: the four characters after `Game files:` must be the same on both PCs. The joining PC is refused, with the difference named, if the code differs.
6. On both PCs, open the newest play log in `%APPDATA%\songsofsyx\polis\logs` (on an upgraded install, `%APPDATA%\songsofsyx\sosgsgmp\logs` until the main menu moves it) and compare:
   - the `system:` line: the game build and `mods: SOSDET <version>, Polis <version>` must match, in that order;
   - the `game files <code>, mods: ...` line: the code and the mod list must match;
   - there must be no `unsupported mods:` line;
   - the `mod ...` / `jar of <timestamp>` lines, where the build prints them, must match. A different jar timestamp means one PC is still on an old jar: unsubscribe, delete the item folder in the game's `mods` folder, and subscribe again.
7. Play for a few minutes and place the landing party. The host saves with Save Campaign and ends the session with Quit to menu, then hosts Load Saved Lobby; the other PC joins the resumed campaign. No desync window should appear, and the resumed city should be the same on both PCs.

Only then set both items to public.

## 7. Rollback

The Workshop has no per-build rollback button. Keep the previous build before every upload:

- Copy the mod's `build\mod\Polis` and the engine's `build\mod\SOSDET` to a dated folder outside `build\` (for example `F:\Workshop-builds\2026-12-09\`), or zip them.
- Keep the pair together: a mod build and an engine build that were tested together. Do not roll one back without the other.
- To roll back, put the old folder back in place, set `contentfolder` to it, and run the same `workshop_build_item` command with the old changenote and the **same** `publishedfileid`. Never set the id back to 0 on an update; that creates a second item.
- Tell players in the change note that the older build is being restored, and that both mods update together.

## 8. First changelog entry

Use this as the first change note on the Polis item (and a matching one on the engine item):

```
First release — Polis.
- Renamed from SoS GSG MP to Polis.
- Split to co-op only: two to eight players run one shared city, tick for tick.
- The separate-city game is not part of this item.
- Needs SOSDET, enabled before Polis in the launcher.
```

Engine item:

```
First release of the Stonefletcher engine fork.
- Shared-city hash and co-op pacing for Polis.
- No visible feature on its own; enable it before Polis.
```
