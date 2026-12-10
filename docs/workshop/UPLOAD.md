# Uploading Polis to the Steam Workshop

Runbook for the one Workshop item. App **1162750** (Songs of Syx). The engine is merged into the mod at build time ([ADR 0017](../decisions/0017-single-jar-framework.md)), so there is one item, one jar and one upload.

Work from `E:\Other_DevWork\SoSMP\SOSGSGMP\docs\workshop\`. `workshop_build.mod.vdf` is the upload template; `polis-item.txt` holds the text to paste on the item page.

## Before the first upload

- [ ] The working tree is clean at the commit you mean to ship, and `gradlew.bat build` passes: it builds the engine subproject, runs both test suites, merges the two halves and records `Engine-Commit` and `Mod-Commit` in the jar's manifest.
- [ ] The mod builds to `E:\Other_DevWork\SoSMP\SOSGSGMP\build\mod\Polis` (`_Info.txt`, `V71\script\Polis.jar`). That jar holds both halves.
- [ ] The build's conflict check passed: no entry appears in both the engine jar and the mod's own classes with different bytes, and neither side brings a game class the other replaces.
- [ ] The mod is the co-op-only build. The old separate-city lobby choice is gone before this item is published.
- [ ] `docs\assets\polis-workshop.jpg` exists and matches the approved preview.
- [ ] The description opens with the contributor invitation and repository link, followed by where to find the contribution guide and project docs.
- [ ] There is **no** upstream SOSDET item to require. Leave the item page's required items empty.
- [ ] You know which Steam account owns the item. It should be the account that will keep it; a Workshop item is tied to the account that created it.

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

Keep this SteamCMD console open for the upload and type `quit` when you are done. If you prefer one command, `steamcmd.exe +login <owner-account> +workshop_build_item "<vdf>" +quit` works, but it asks for the password again.

## 3. Build the one repository

The engine is the `engine/` subproject, so one command builds both halves and merges them:

```
cd /d E:\Other_DevWork\SoSMP\SOSGSGMP
set SOS_GAME_DIR=D:\SteamLibrary\steamapps\common\Songs of Syx
gradlew.bat build
```

There is no `SOSDET_DIR` and no sibling engine checkout any more ([ADR 0018](../decisions/0018-polis-is-one-repository.md)). The build runs the engine's tests, packages `engine/build/mod/SOSDET/V71/script/SOSDET.jar`, and merges it into the mod's jar, failing if the two bring the same class with different bytes.

The result is the mod folder in `build\mod\`. Check its `_Info.txt` says `NAME: "Polis"` and its version matches the one you will put in the changenote. Its jar must contain both `sosdet/` and `polis/` classes; a jar with only one is a packaging failure, so do not upload it.

## 4. Upload

At the SteamCMD prompt:

```
workshop_build_item "E:\Other_DevWork\SoSMP\SOSGSGMP\docs\workshop\workshop_build.mod.vdf"
```

The template updates existing item `3853740725` with `visibility "3"` (unlisted). Check both values before uploading. That is deliberate: the second PC can subscribe from the item link while the item is not public, and it keeps a half-published item out of the Workshop lists. Private (`2`) would not work for that second account, because only the owner can see a private item.

## 4a. Replacing the content without SteamCMD

Once the item exists, the Steamworks API can replace its content, preview, title and description through the running Steam client, which needs no password and no Steam Guard code. It is how the co-op-only build was published on 2026-12-10:

- start an update on the item ([`ISteamUGC::StartItemUpdate`](https://partner.steamgames.com/doc/api/ISteamUGC)),
- `setItemContent` to the absolute path of `build\mod\Polis` (the folder, not the jar),
- `setItemPreview` to `docs\assets\polis-workshop.jpg`,
- `setItemTitle` from the title in `polis-item.txt` and `setItemDescription` from the matching UTF-8 body in `polis-description.txt`,
- `submitItemUpdate` and wait for `onSubmitItemUpdate` to report `OK`.

The item's visibility is not touched, so it stays unlisted. SteamCMD is still the way to create a new item, and the account must own the item for either route.

## 5. Set the item page

On the item page (Steam may take a minute to show a new item). If Steam says the account must accept the Workshop Legal Agreement, accept it on the item page before the item can go public:

- Title and description: paste from `polis-item.txt`, or set them from this PC (§5a). Steam BBCode works in the description.
- Preview image: confirm the one the VDF uploaded, or replace it.
- **Required items:** leave empty. There is no engine item any more.
- Visibility: keep unlisted until the verification below passes, then set public.
- Language: English.
- Tags: the Songs of Syx catalog offered no multiplayer category on 10 December 2026. The beta uses an empty tag list. Recheck the available categories before public release.
- Change note: the first entry in the changelog below.

### 5a. Setting the title and description from this PC

The checked-in content VDF omits the title and description. For text-only changes, the owner can use **Edit title & description** on the item page and save the title from `polis-item.txt` and the long description from `polis-description.txt`. Keep the item unlisted.

Valve also documents a [SteamCMD metadata-only update](https://partner.steamgames.com/doc/features/workshop/implementation#SteamCmd). After approval, run this PowerShell block from the repository root as one command. It uses the same `workshop_build_item` flow with only the existing app ID, item ID, title and description. SteamCMD prompts for sign-in as needed.

```powershell
& {
    $folder = (Resolve-Path 'docs/workshop').Path
    $template = Get-Content -LiteralPath (Join-Path $folder 'workshop_build.mod.vdf') -Raw
    $appId = [regex]::Match($template, '(?m)^\s*"appid"\s+"(\d+)"').Groups[1].Value
    $itemId = [regex]::Match($template, '(?m)^\s*"publishedfileid"\s+"([1-9]\d*)"').Groups[1].Value
    $title = (Get-Content -LiteralPath (Join-Path $folder 'polis-item.txt') -Encoding UTF8 -TotalCount 2)[1]
    $description = (Get-Content -LiteralPath (Join-Path $folder 'polis-description.txt') -Encoding UTF8 -Raw).TrimEnd()
    if (!$appId -or !$itemId -or !$title -or !$description -or $description.Length -gt 8000 -or
        $title -match '["\\]' -or $description -match '["\\]') {
        throw 'Check the Workshop IDs, title and description before generating the VDF.'
    }
    $vdf = Join-Path $folder ("polis-metadata-{0}.vdf" -f [guid]::NewGuid())
    try {
        $metadata = @"
"workshopitem"
{
    "appid" "$appId"
    "publishedfileid" "$itemId"
    "title" "$title"
    "description" "$description"
}
"@
        [IO.File]::WriteAllText($vdf, $metadata, [Text.UTF8Encoding]::new($false))
        & 'F:\SteamCMD\steamcmd.exe' +login '<owner-account>' +workshop_build_item $vdf +quit
        if ($LASTEXITCODE -ne 0) { throw "SteamCMD exited with code $LASTEXITCODE." }
    } finally {
        if (Test-Path -LiteralPath $vdf) { Remove-Item -LiteralPath $vdf }
    }
}
```

Replace `<owner-account>` with the item's owning Steam account and adjust the SteamCMD executable path if needed. Check SteamCMD's result, then reload the item and confirm the title, formatting and visibility. The command's exit code alone does not confirm a successful update.

The existing **Steamworks API** route uses a small Java program compiled against the game's own `SongsOfSyx.jar` (which contains steamworks4j and the native libraries). It opens the item, sets the title and description, and submits. It needs:

   - the working directory set to the game folder, so the game's `steam_appid.txt` (`1162750`) is found;
   - the Steam client logged in as the account that owns the item (the same account SteamCMD uploaded with);
   - the item id from `workshop_build.mod.vdf` (**3853740725**);
   - the description file read as UTF-8, kept under Steam's **8000-character** limit;
   - no visibility change: the program sets the title and the description only, and the item stays unlisted.

   The submission is complete when `onSubmitItemUpdate` returns `OK`; a successful `setItemDescription` return value is not proof. Verify by reading the item details back (`createQueryUGCDetailsRequest` and `getQueryUGCResult`) or by reloading the page while signed in as the owner. The jar's manifest lines `Engine-Commit` and `Mod-Commit` are what make a report traceable to the uploaded build.

## 6. Verify with two PCs

Do this before changing visibility.

1. On both PCs, subscribe to the item from its link and wait for Steam to finish downloading. Restart Steam or the game if the launcher does not list it.
2. In the launcher, enable **Polis**. It is the only entry: there is no engine mod to enable, and enabling a separate SOSDET item as well would make the game refuse multiplayer.
3. Start the game. If the two PCs have different builds, the game says so at start-up or the lobby refuses the joining PC.
4. On one PC choose Multiplayer → create lobby, then **host a game on Steam** or **host a game (direct IP)**. On the other, choose **join through Steam** or **join by IP**.
5. In the lobby, compare the **Game files** code: the four characters after `Game files:` must be the same on both PCs. The joining PC is refused, with the difference named, if the code differs.
6. On both PCs, open the newest play log in `%APPDATA%\songsofsyx\polis\logs` (on an upgraded install, `%APPDATA%\songsofsyx\sosgsgmp\logs` until the main menu moves it) and compare:
   - the `system:` line: the game build and `mods: Polis <version>` must match;
   - the `game files <code>, mods: ...` line: the code and the mod list must match;
   - there must be no `unsupported mods:` line;
   - the `mod ...` / `jar of <timestamp>` lines, where the build prints them, must match. A different jar timestamp means one PC is still on an old jar: unsubscribe, delete the item folder in the game's `mods` folder, and subscribe again;
   - the `Engine-Commit` and `Mod-Commit` lines: the first must name the engine commit you built, the second the mod commit. They identify the one jar, so quote them when reporting a problem.
7. Play for a few minutes and place the landing party. The host saves with Save Campaign and ends the session with Quit to menu, then hosts Load Saved Lobby; the other PC joins the resumed campaign. No desync window should appear, and the resumed city should be the same on both PCs.

Only then set the item public — and only once the rework is finished.

## 6a. Hold public until the rework is complete

The owner's rule (2026-12-10): **the item stays unlisted (visibility 3) until the final version is complete.** Do not set it public because a build uploads, or because one session passes. All of these must be true first:

- the co-op-only split is finished (slices 1–11 of `docs/plan/polis-split.md` merged);
- the README and Workshop text describe the final build, with no "in progress" notes;
- the final build passes a two-PC session (host + join, a save, a resume, a desync resync). Record both PCs' lobby codes and logs. Have the guest pan, open a panel and place a shared order, and record which actions feel delayed;
- both players can open the shared city's import and export depots and observe the same price after one player changes it (the former M12 overlap);
- the item page carries the final title, description, preview and tags.

Until then, keep `visibility "3"` in the build file and on the item page. The second PC can still subscribe from the item link while it is unlisted.

## 7. Rollback

The Workshop has no per-build rollback button. Keep the previous build before every upload:

- Copy the mod's `build\mod\Polis` to a dated folder outside `build\` (for example `F:\Workshop-builds\2026-12-09\`), or zip it. One folder is the whole product now, because the engine is inside it.
- To roll back, put the old folder back in place, set `contentfolder` to it, and run the same `workshop_build_item` command with the old changenote and the **same** `publishedfileid`. Never set the id back to 0 on an update; that creates a second item.
- Tell players in the change note that the older build is being restored.

## 8. First changelog entry

Use this as the first change note on the item:

```
First release — Polis.
- Renamed from SoS GSG MP to Polis.
- Split to co-op only: two to eight players run one shared city, tick for tick.
- The separate-city game is not part of this item.
- The deterministic engine (SOSDET) ships inside this item: one subscription, one enable.
```
