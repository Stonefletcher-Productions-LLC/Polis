# Polis split: making the mod co-op only

> **Rename landed (2026-12-10).** The `sosgsgmp.*` → `polis.*` rename has landed on branch `rename/polis` (commit `eccdf80`); this plan is anchored to `6eae011`, and every `sosgsgmp/…` path in it maps 1:1 to `polis/…`.

Status: proposed plan for a destructive change (2026-12-09). Read with spec §5 "Co-op", [ADR 0013](../decisions/0013-coop-shared-city.md), [ADR 0014](../decisions/0014-coop-from-a-save.md), [ADR 0015](../decisions/0015-coop-leave-and-join.md), `docs/architecture.md`, `docs/hooks.md`, `docs/brand/polis.md`.
The engine (SOSDET) is **not** part of this split: it keeps every mode. Only the mod layer loses separate cities.

---

## 1. The target

Polis is a co-op mod for Songs of Syx: two to eight friends run **one** settlement together, on one shared world, and every PC runs the same city and world in lockstep (SOSDET's default mode, no `Engine.ownCity()`). For a player this means: the Multiplayer button leads to host or join, and a host either founds a new city or starts from a save; the lobby has no world choice, because "one shared city" is the only game; after the host places the landing party (or loads the save) every PC holds the same game at the same step, and every player's clicks in the city, the world, its armies and its diplomacy with NPCs are commands applied on every PC at that step. There is no second player faction, so nothing that needs one exists: no deals, treaties, tariffs or war between players, no other player's faction window, no city viewing, no stationing at a rival's capital, no battle restart vote, no separate-cities resume with missing players frozen or removed, and no disconnect/freeze window — a joining player who quits or drops simply leaves, the city plays on, and they can join again while it runs. What remains is the game itself plus the infrastructure that makes one city shared: the lobby and its same-files check, the map step, the host's faction pick and landing, the co-op resync at the start, the desync resync of the whole game, campaign saves and autosaves, chat, cursors, pause, the loading windows, the playtest log and recorder, the report upload to the host, and join/leave/drop while playing.

---

## 2. Inventory

Verdicts:

- **KEEP** — co-op needs it as it stands, or with cosmetic edits.
- **SHARED** — co-op needs the file, but it carries separate-cities branches that must be cut; it stays in this repository and is trimmed in the slices of §7.
- **REMOVE** — separate cities only; delete the file and every reference.

Paths are repo-relative. "Used by" lists the direct dependents that decide the deletion order; it is what makes the slices in §7 compile-safe.

**Path note (2026-12-09).** This audit read the tree at `HEAD` (`6eae011`), where the module package is `sosgsgmp.*` and the sources sit under `mod/src/main/java/sosgsgmp/`. While the audit ran, another session staged a pure `git mv` of that package to `polis.*` (162 files, zero content change) and began updating `package`/`import` lines. Every `sosgsgmp/…` path below therefore maps 1:1 to `polis/…`, and every `sosgsgmp.X` class reference to `polis.X`; the class names, files and dependencies are unchanged. Rebase this plan onto whichever of the two layouts is current when the first slice starts, and do not run the split and that rename in the same working tree at the same time.

### 2.1 `mod/src/main/java/menu/` (76 files, 26 REMOVE)

Menus and in-game windows live in the game's `menu` package because `SC`, `Menu.switchScreen` and `Menu.start` are package-private (`docs/hooks.md`, "Package-private access").

| File | Class | Verdict | Why | Used by |
| --- | --- | --- | --- | --- |
| `MpMenu.java` | `MpMenu` | KEEP | Entry point, prefs, builds, all screens; hook M1 | `MpScreen*`, `MpInviteWatch` |
| `MpScreenMain.java` | `MpScreenMain` | KEEP | Multiplayer screen: host / load / join | `MpMenu` |
| `MpScreenCreate.java` | `MpScreenCreate` | SHARED | World row becomes the only mode; drop Vanilla / Living world and their tooltips (slice 8) | `MpMenu` |
| `MpScreenCoopSave.java` | `MpScreenCoopSave` | KEEP | "Start from a save": the game's saves list (ADR 0014) | `MpMenu` |
| `MpScreenJoin.java` | `MpScreenJoin` | KEEP | Join by IP | `MpMenu` |
| `MpScreenSteamJoin.java` | `MpScreenSteamJoin` | KEEP | Join through Steam, invites | `MpMenu`, `MpInviteWatch` |
| `MpScreenLobby.java` | `MpScreenLobby` | SHARED | Lobby; drop the resume "Missing: freeze them / remove them" prompt and the resume branch (slice 7), and the frozen-return and hot-join branches (slice 5). `setup.candidate()` stays: the co-op join uses it | `MpMenu` |
| `MpScreenResume.java` | `MpScreenResume` | SHARED | Load Saved Lobby lists co-op campaigns only; the separate-cities resume path and its player-key refusal go (slice 7) | `MpMenu`, `MpAutopilot` |
| `MpGameBuild.java` | `MpGameBuild` | KEEP | Builds the game for the map step | `MpScreenLobby` |
| `MpWorldLoad.java` | `MpWorldLoad` | SHARED | Loads the world/save; drop the living-world carve, `ownCity`, the hot-join newcomer, the rejoin, the missing-player freeze/remove, and the second landing branch (slices 5–7) | `MpScreenLobby`, `MpCoopJoin`, `MpCoopStart`, `MpLog`, `MpFactions` |
| `MpPlay.java` | `MpPlay` | SHARED | The per-frame game loop; drops views (slice 2), the other players' windows/deals (3), the battle and assault windows, ally prompts, the restart vote and spectator/elimination (4), and `MpGone`/`MpHotJoin` (5) | `MpWorldLoad` |
| `MpSessionPanel.java` | `MpSessionPanel` | SHARED | Panel + cursors; drops deals (slice 3), the sally and restart buttons and the siege lines (4), and the separate progress texts (8) | `MpWorldLoad` |
| `MpClosed.java` | `MpClosed` | KEEP | "The session ended" window: host gone, dropped, stream broke — all reachable in co-op (`Refusal.DROPPED`, `OUT_OF_SYNC`) | `MpPlay` |
| `MpMismatch.java` | `MpMismatch` | REMOVE (candidate) | Ends the session on a city-report mismatch; co-op sends no reports (`EnginePlay`: `REPORTS -> coop ? NONE`), so it is dead. The lobby's game-files check stays (§8, item 4) | `MpPlay`, `MpAutopilot` |
| `MpPause.java` | `MpPause` | SHARED | Shared pause; drop `PauseSync.Mode.LOCAL_BATTLE` (slice 4) | `MpPlay`, `MpSessionPanel` |
| `MpLoading.java` | `MpLoading` | SHARED | Loading windows; drop the view kinds (slice 2) and the local-battle kinds (4) | `MpPlay`, `MpAutopilot`, `MpMapStage` |
| `MpLoadingWindow.java` | `MpLoadingWindow` | KEEP | The window itself | `MpLoading` |
| `MpChat.java` | `MpChat` | SHARED | Chat box; drop the "a notice about a player opens their window" link (slice 3) | `MpSessionPanel`, `MpChatBox` |
| `MpChatBox.java` | `MpChatBox` | SHARED | Chat rows; drop `opens(IntConsumer)`, the row's slot and the "Click to open this player's window" tooltip (slice 3) | `MpChat`, `MpScreenLobby` |
| `MpChatField.java` | `MpChatField` | KEEP | One-line chat input | `MpChatBox` |
| `MpCursors.java` | `MpCursors` | KEEP | Other players' cursors on map, city, battle, minimaps | `MpSessionPanel`, `MpFactions`, `MpMapStage` |
| `MpPanelButton.java` | `MpPanelButton` | KEEP | Hook M8's top-bar buttons | `MpChat`, `MpSessionPanel` |
| `MpDrag.java`, `MpWindow.java` | `MpDrag`, `MpWindow` | KEEP | Window plumbing | `MpChat`, `MpSessionPanel`; `MpJoinAsk`, `MpLoadingWindow` |
| `MpPrompt.java` | `MpPrompt` | KEEP | Full-screen prompt, centred buttons | `MpDesync`, `MpExit`, `MpClosed` |
| `MpEscapeMenu.java` | `MpEscapeMenu` | SHARED | Escape column; drop `FREEZE_INFO` and the freeze entry (hook M6's field stays) (slice 5) | `MpSessionPanel`, `MpExit` |
| `MpExit.java` | `MpExit` | SHARED | Save Campaign / Quit / Exit; drop `Leave and freeze`, `freezeOffered`, `freezeRefusal`, `askFreezeOrEnd`, `leaveFrozen`, `saveAndFreeze` and the `quitter` plumbing (slice 5); the battle/assault save refusals go (4) | `MpPlay`, `MpWorldLoad`, `MpSessionPanel` |
| `MpSaves.java` | `MpSaves` | SHARED | Campaign saves; drop view-wait clauses (slice 2), the save-before-battle hold (4, see §8), `saveAndFreeze`/`frozeHere` and the freeze outcome (5) | `MpPlay`, `MpExit`, `MpSessionPanel`, `MpDesync` |
| `MpDesync.java` | `MpDesync` | SHARED | Whole-game resync window; drop the un-carve branch (slice 6) and the own-city drop wording (4, if the per-PC desync drop message changes) | `MpPlay`, `MpCoopJoin`, `MpLog` |
| `MpNotices.java` | `MpNotices` | SHARED | Engine notices → chat; drop `WAR/PEACE/VASSAL/TARIFF/STANCE_PASSED` (slice 3), `STATION_*/ALLY_*/RESTART` and `battleOver` (4) | `MpPlay` |
| `MpLog.java` | `MpLog` | SHARED | Playtest log; drop `MpDiplomacyLog` (slice 3), view and local-battle lines (2, 4), `ReportMismatch` and the assault lines (4) | `MpWorldLoad`, `MpPlay`, `MpCoopStart` |
| `MpEngineRings.java` | `MpEngineRings` | KEEP | Applied/army-decision rings (log only); armies exist in co-op | `MpLog` |
| `MpTransferLog.java` | `MpTransferLog` | KEEP | Goods/money transfers, NPC trade included (log only) | `MpLog` |
| `MpLobbyLog.java` | `MpLobbyLog` | KEEP | Lobby → setup log handover | `MpMenu`, `MpScreenLobby` |
| `MpBuilds.java` | `MpBuilds` | KEEP | Builds + game-files code | `MpMenu` |
| `MpInput.java` | `MpInput` | KEEP | Menu text field | `MpScreenCreate`, `MpScreenJoin`, `MpScreenSteamJoin` |
| `MpInviteWatch.java` | `MpInviteWatch` | KEEP | Accepted Steam invite from the menu | `MpMenu`, `MpScreenSteamJoin` |
| `MpEngineCheck.java` | `MpEngineCheck` | KEEP | Hook M11 (SOSDET missing) | hook only |
| `MpReports.java` | `MpReports` | KEEP | Joiner logs/saves/recorder to the host | `MpPlay`, `MpExit`, `MpSaves`, `MpWorldLoad` |
| `MpWorldVote.java` | `MpWorldVote` | KEEP | Setup vote for a new map (spec §5 Map 3, mode-free) | `MpFactions` |
| `MpRestartAsk.java` | `MpRestartAsk` | KEEP | The Yes/No window the new-world vote uses | `MpWorldVote` |
| `MpSetupLeave.java` | `MpSetupLeave` | KEEP | Leave on every setup screen and the in-game panel | `MpFactions`, `MpMapStage`, `MpSessionPanel` |
| `MpCoopStart.java` | `MpCoopStart` | KEEP | Host's landing → resync → every PC loads (§5 Co-op 3) | `MpPlay`, `MpWorldLoad`, `MpCoopJoin` |
| `MpCoopJoin.java` | `MpCoopJoin` | SHARED | Join-while-running; only light edits, but it must become the only join path once `MpHotJoin` goes (slice 5) | `MpPlay` |
| `MpCoopSave.java` | `MpCoopSave` | KEEP | Settings + save for a co-op lobby | `MpScreenCoopSave`, `MpScreenResume`, `MpAutopilot` |
| `MpJoinAsk.java` | `MpJoinAsk` | SHARED | Host's Accept/Refuse popup; drop the `returning` (frozen player) branch and text (slice 5) | `MpCoopJoin` |
| `MpSieges.java` | `MpSieges` | SHARED | Notice once per siege of the shared capital; "this PC's player's" becomes the one human (slice 4) | `MpSessionPanel` |
| `MpSiegeNotice.java` | `MpSiegeNotice` | KEEP | The siege started, with Sally out at hand | `MpSieges`, `MpSessionPanel` |
| `MpSiegeRow.java` | `MpSiegeRow` | KEEP | Hook M9: the region panel's siege row and Sally out | hook M9 |
| `MpAutopilot.java` | `MpAutopilot` | SHARED | Test tooling; keeps the co-op scenarios (`coop`, `fromsave`, join/leave/drop/desync/save) and loses every separate-cities command; trim it inside each slice, never ahead of the slice that removes the feature | `MpMenu`, `MpPlay`, `MpWorldLoad`, `MpCoop*`, `MpScreen*` |
| `MpAutopilotCommands.java` | `MpAutopilotCommands` | SHARED | The command file: deals, war, stations, views, assaults, hot-join, freeze commands go with their slices | `MpAutopilot` |
| `MpViews.java` | `MpViews` | REMOVE | City viewing, and the approved static `MpViews.current()` (architecture, "Static state") (slice 2) | `MpPlay`, `MpPlayerWindow`, `MpStationFlow`, `MpSaves` |
| `MpViewAsk.java` | `MpViewAsk` | REMOVE | Owner's Allow/Refuse popup (slice 2) | `MpViews` |
| `MpViewBar.java` | `MpViewBar` | REMOVE | Viewer's "Viewing X's city / Close view" bar (slice 2) | `MpViews` |
| `MpViewNotice.java` | `MpViewNotice` | REMOVE | View, assault and elimination message window (slice 4; it outlives `MpViews`, which dies in slice 2) | `MpViews`, `MpPlay`, `MpAssaultTerms` |
| `MpPlayerWindow.java` | `MpPlayerWindow` | REMOVE | Another player's faction window (Realm/Goods/Boosts/Diplomacy/Armies); needs slices 1 and 2 first (slice 3) | `MpPlayers` |
| `MpPlayers.java` | `MpPlayers` | REMOVE | Hooks M2–M5, M7, M12 entry points (open/hover/reachable/depot*/traders). `inGame()` moves to a keeper (slice 3) | `MpChat`, `MpPlayerWindow`, patches |
| `MpPlayerDiplomacy.java` | `MpPlayerDiplomacy` | REMOVE | The Diplomacy tab's terms, Offer/Demand, tariffs (slice 3) | `MpPlayerWindow` |
| `MpDeals.java` | `MpDeals` | REMOVE | Deals to and from this player, as vanilla's deal message (slice 3) | `MpSessionPanel`, `MpDiplomacyLog` |
| `MpDealMessage.java` | `MpDealMessage` | REMOVE | Vanilla `MessageSection` deal message; the approved Java-serialisation exception goes with it (slice 3) | `MpDeals` |
| `MpDiplomacyLog.java` | `MpDiplomacyLog` | REMOVE | Log lines for proposals, treaties, tariffs and realms (slice 3) | `MpLog` |
| `MpStationing.java` | `MpStationing` | REMOVE | The Armies tab: station / call back / give command / supply (slice 1) | `MpPlayerWindow` |
| `MpStationFlow.java` | `MpStationFlow` | REMOVE | Hook M15 (Station on the map) and the invasion Watch/Decline for a stationed army (slice 1) | `MpViews`, hook M15 |
| `MpStationDefend.java` | `MpStationDefend` | REMOVE | The stationed-army invasion window (slice 1) | `MpStationFlow` |
| `MpMessage.java` | `MpMessage` | REMOVE | "Message, click to close"; only a refused station order opens one (slice 1) | `MpStationFlow` |
| `MpDepotMessages.java` | `MpDepotMessages` | REMOVE | Hooks M12/M13 depot problem/warning/hover texts counting player partners (slice 3) | hooks M12, M13 |
| `MpLongNames.java` | `MpLongNames` | REMOVE (candidate) | Long *player* faction names in hooks M4 and M16; with no rival factions nothing needs it (§8, item 5) (slice 3) | hooks M4, M16 |
| `MpGone.java` | `MpGone` | REMOVE | Separate-cities disconnect window (hold, Continue/Return/Freeze, lost player); co-op never holds for a player (§5 Co-op 9, ADR 0015) (slice 5) | `MpPlay` |
| `MpHotJoin.java` | `MpHotJoin` | REMOVE | Own-city hot-join by restart, and a frozen player coming back (slice 5) | `MpPlay` |
| `MpJoinSettle.java` | `MpJoinSettle` | REMOVE | A hot-join newcomer picking a city-state on the host's snapshot (slice 5) | `MpScreenLobby` |
| `MpSettle.java` | `MpSettle` | REMOVE | Living-world settling (carve a city-state) (slice 6) | `MpFactions` |
| `MpAssaultTerms.java` | `MpAssaultTerms` | REMOVE | An attacker's Sack/Vassalage terms on another player's capital (slice 4) | `MpPlay`, `MpAssaultOutcome` |
| `MpAssaultOutcome.java` | `MpAssaultOutcome` | REMOVE | Assault outcome and terms windows; `invasionText` moves to its remaining caller in `MpPlay` if NPC invasions still notify in co-op (§8, item 1) (slice 4) | `MpPlay` |
| `MpBattleOutcome.java` | `MpBattleOutcome` | REMOVE | The loser's window after a battle between players (slice 4) | `MpPlay` |
| `MpAllyJoin.java` | `MpAllyJoin` | REMOVE | An ally asked to join a battle within reach (slice 4) | `MpPlay` |
| `MpRestartVote.java` | `MpRestartVote` | REMOVE | Battle restart by vote (hidden in co-op, ADR 0013). The new-world vote keeps `MpRestartAsk` + `sosgsgmp.session.RestartVotes` (slice 4) | `MpPlay`, `MpSessionPanel` |

### 2.2 `mod/src/main/java/sosgsgmp/campaign`, `lobby`, `setup`

| File | Class | Verdict | Why | Used by |
| --- | --- | --- | --- | --- |
| `campaign/AutosaveClock.java` | `AutosaveClock` | KEEP | Autosave timing; co-op autosaves as today | `MpSaves` |
| `campaign/Campaign.java` | `Campaign` | SHARED | The record's payload; `coop` becomes always true; `removing/freezing/eliminating/thawing` go in slice 7, and `Player.removed/eliminated/frozen` in slice 10, together with the record keys that write them; `coopJoining/nameOfSave/seedOf/idOf` stay | `CampaignRecord`, `CampaignStore`, `Protocol` |
| `campaign/CampaignRecord.java` | `CampaignRecord` | SHARED | Text record; format 8 drops the unused keys, `fromText` still reads 1–7, `coop=false` records refused (slice 10) | `CampaignStore`, `MpSaves`, `MpCoopSave`, `Protocol` |
| `campaign/CampaignStore.java` | `CampaignStore` | KEEP | Records folder, rotation, recorder copies | `MpSaves`, `DataLayout` |
| `campaign/DataLayout.java` | `DataLayout` | KEEP | Folder layout and the one-time move; unchanged now (the `sosgsgmp`→`polis` rename is a separate change) | `DataFolders`, `MpMenu`, `MpReports` |
| `campaign/SaveOrder.java` | `SaveOrder` | SHARED | `exit`/`quitter` stay (the host's quit); `freezes()`/`freeze` go (slice 5) | `MpSaves`, `MpExit`, `Message`, `HostedSetup` |
| `lobby/Builds.java` | `Builds` | KEEP | Game/engine/mod hashes + files | `MpBuilds`, `Protocol`, sessions |
| `lobby/GameFiles.java`, `lobby/GameFilesReader.java` | `GameFiles`, `GameFilesReader` | KEEP | Same-files check (spec §5 step 6) | `MpBuilds`, `Protocol` |
| `lobby/Lobby.java` | `Lobby` | SHARED | Drop `settings.resume()` handling, `missing()`, `freezesMissing`, the slot-0 start rule (slice 7) | `HostedLobby` |
| `lobby/LobbyPlayer.java` | `LobbyPlayer` | KEEP | id/name/host | everywhere |
| `lobby/LobbyPrefs.java` | `LobbyPrefs` | KEEP | Name, address, port, difficulty, players, map size, key, reports flag | `MpMenu`, `MpScreenCreate`, `MpScreenJoin` |
| `lobby/LobbySettings.java` | `LobbySettings` | SHARED | Becomes `(difficulty, maxPlayers, titles, fromSave)`; drop `livingWorld`, `resume`/`Resume`, `coop`, `withLivingWorld`, `withCoop`, `resuming` (slices 6–8) | `Protocol`, `Lobby`, `Hosted*/Joined*`, `MpScreen*` |
| `lobby/LobbyState.java` | `LobbyState` | KEEP | CONNECTING/OPEN/STARTED/CLOSED | `MpScreenLobby`, `LobbySession` |
| `lobby/Refusal.java` | `Refusal` | SHARED | Wire ordinals: never delete entries. `STARTED`, `NOT_IN_CAMPAIGN`, `REMOVED`, `FROZEN`, `ELIMINATED`, `DECLINED`, `NO_ROOM`, `JOIN_BUSY` become unused, not removed; append only (§8, item 7) (slice 9) | `Message`, `Protocol`, sessions |
| `setup/FactionPick.java` | `FactionPick` | KEEP | Race, name, ruler, banner, x/y, titles | `Message`, `FactionStep`, `MpFactions` |
| `setup/FactionStep.java` | `FactionStep` | SHARED | Keep `coopHost`, `coopJoiner`, `coopFromSave`, `coopAdd/coopRoom/coopAdded/lateGo`, picks/ready/slots/load/go/titles; drop `host(...)` classic, `joiner(...)` classic, `living/settling/beginSettling/canBuildForSettling/onSettling`, `resumed`, `remove` (slices 5–7) | `HostedSetup`, `JoinedSetup`, `Protocol`, `MpFactions`, `MpWorldLoad` |
| `setup/FactionWorld.java` | `FactionWorld` | SHARED | Drop `buildForCarving`, `carveHumans`, `settleProblem`, `carveLinks`, `addHuman`, `addMissingHumans`, `rejoin*`, `freeze*`, `removeAtStart`, `ownCity*`, `capitalOf` (slices 5–7) | `WorldSetupAdapter`, sessions |
| `setup/MapStep.java`, `setup/MapOptions.java`, `setup/MapStatus.java`, `setup/MapWorld.java` | same | KEEP | The map step is mode-free | sessions, `MpMapStage` |
| `setup/TitlesMode.java` | `TitlesMode` | KEEP | No / Host / Unique titles; Host-Titles still means something with one human | `MpScreenCreate`, `Campaign`, `Protocol` |

### 2.3 `mod/src/main/java/sosgsgmp/game`, `session`, `net`, `log`, `report`, `trade`

| File | Class | Verdict | Why | Used by |
| --- | --- | --- | --- | --- |
| `game/EnginePlay.java` | `EnginePlay` | SHARED | Engine adapter. Drops the view section (slice 2), `reportsOut` (4), `localBattle*`, `allyAsked/allyAnswer`, `battleOutcomeTake`, `restart*`, `removeHuman/freezeHuman/retired/frozen`, `uncarve*`, the world-only `worldResyncSave` branch (4–6). Keeps `battle()/battleIn/Out/battleAhead/battleGo/battleResync*` (co-op battles run on every PC), `desync*`, `resyncSave/Load`, `hold/release`, pace, hashes, rings | `MpPlay`, `MpCoop*`, `MpDesync`, `MpLog`, `MpSaves`, `MpPause`, `MpLoading` |
| `game/WorldSetupAdapter.java` | `WorldSetupAdapter` | SHARED | Keeps `beginSession/endSession/humans/seed/openLanding/landed/landingOpen/save*/worldHash/banner/titles/sessionStartId/sessionSeed`; drops `buildWorld`, `buildWorldForCarving`, `carveHumans`, `carveLinks`, `settleProblem`, `addHuman`, `addMissingHumans`, `saveTemp/rejoinOut/rejoinLoad`, `removeAtStart/freezeAtStart`, `ownCity*`, `capitalOf` (slices 5–7) | `MpWorldLoad`, `MpCoopStart`, `MpPlay`, `MpSessionPanel` |
| `game/WorldGenAdapter.java` | `WorldGenAdapter` | KEEP | Terrain generate/load/hash for the map step | `MpGameBuild`, `MpScreenLobby` |
| `game/PlayerSieges.java` | `PlayerSieges` | SHARED | Keeps `besiegedSince`, `assaultInDays`, `beforeAssault`, `besiegedCapital`, `sallyRefusal`, `sallyOut`; drops `taken/termsRefusal/terms/peopleInCity` (slice 4) | `MpSessionPanel`, `MpSieges`, `MpSiegeRow` |
| `game/PlayerDeals.java` | `PlayerDeals` | REMOVE | Engine deals, tariffs and trade between humans (slice 3) | `MpDeals`, `MpPlayerWindow`, `MpNotices`, `MpTransferLog` |
| `game/PlayerStations.java` | `PlayerStations` | REMOVE | Stationed armies (slice 1) | `MpStationing`, `MpStationFlow`, `MpPlay` |
| `game/DepotTexts.java` | `DepotTexts` | REMOVE | Vanilla's private depot texts for the player-partner messages (slice 3) | `MpDepotMessages` |
| `game/FactionIdentity.java` | `FactionIdentity` | KEEP | Test tooling rename/banner (autopilot) | `MpAutopilot` |
| `game/LauncherSettings.java` | `LauncherSettings` | KEEP | Debug/cheats off, iconify | `MpMenu` |
| `game/LoadedLibraries.java` | `LoadedLibraries` | KEEP | Linux native path for Steam | `SteamMessages` |
| `game/MinimapAdapter.java` | `MinimapAdapter` | KEEP | Minimap handles for cursors | `MpSessionPanel` |
| `game/PlacerCaches.java` | `PlacerCaches` | KEEP | Room-planner cache invalidation | `MpPlay` |
| `game/PromptBox.java`, `game/PromptLayout.java` | same | KEEP | Prompt text sizing | `MpPrompt` |
| `game/SteamMessages.java`, `game/SteamworksPort.java` | same | KEEP | Steam P2P | `SteamNode` |
| `game/WindowWatch.java` | `WindowWatch` | KEEP | Focus/minimise/close for the log | `MpLog` |
| `game/WorldWatch.java` | `WorldWatch` | KEEP | Game listeners → event queue for the log | `MpLog` |
| `session/SetupSession.java` | `SetupSession` | SHARED | Interface; drop `views`, `departures`, hot-join and freeze members, `takeSettleWorld`, `resumed`; `coop()` becomes constant (slices 2, 4–7) | `MpPlay`, `MpWorldLoad`, `MpScreenLobby`, `MpCoop*` |
| `session/HostedSetup.java` | `HostedSetup` | SHARED | Host side; drop living-world build/carve, `candidate` hot-join, `restart*`, freeze/remove, the `View*` cases, `PlayerGone/Back/Lost/GoneChoice`, the un-carve; keep the co-op `coopHello/coopJoinAt/coopEntering*/coopGone/coopDrop/coopCheck`, saves, chat, pause, loading, the new-world vote (slices 2, 4–7) | `HostedLobby` |
| `session/JoinedSetup.java` | `JoinedSetup` | SHARED | Mirror of the above; drop `SettlePart`, `Restart/RejoinPart/JoinPick/JoinPicked`, `Running`'s `returning`, the view cases, lost/gone; keep the co-op join cases (slices 2, 4–7) | `JoinedLobby` |
| `session/HostedLobby.java` | `HostedLobby` | SHARED | Drop resume settings usage; the co-op save stays (slice 7) | `MpScreenCreate`, `MpScreenResume`, `MpCoopSave` |
| `session/JoinedLobby.java` | `JoinedLobby` | SHARED | Drop the resume refusal text and `freezeMissing` (slice 7) | `MpScreenJoin`, `MpScreenSteamJoin` |
| `session/LobbySession.java` | `LobbySession` | SHARED | Drop `start(boolean freezeMissing)` and `freezesMissing` (slice 7) | `MpScreenLobby` |
| `session/EngineLink.java` | `EngineLink` | KEEP | Streams, `late()` (co-op join), `relays()`; the REPORTS stream is simply never made in co-op | `HostedSetup`, `JoinedSetup` |
| `session/EnginePort.java` | `EnginePort` | SHARED | Drop the view, local-battle, ally, restart and remove/freeze methods with their slices | `EnginePlay`, `EngineLink` |
| `session/Chat.java`, `session/Cursors.java`, `session/Pauses.java`, `session/Notes.java` | same | KEEP | Chat, cursors, pause, log notes | sessions, menu |
| `session/PauseSync.java` | `PauseSync` | SHARED | Drop `Mode.LOCAL_BATTLE` (slice 4) | `MpPause` |
| `session/Loading.java` | `Loading` | SHARED | Drop the view kinds (slice 2) and the local-battle kinds (4); keep world generate/init and battle start/end | `MpLoading`, sessions |
| `session/SaveRound.java` | `SaveRound` | SHARED | Drop the freeze outcome wording (slice 5) | `HostedSetup` |
| `session/RestartVotes.java`, `session/RestartTally.java` | same | SHARED | Keep only the host's `NEW_WORLD` vote; the battle subject, allies and spectator counting go (slice 4) | `HostedSetup`, `JoinedSetup`, `MpWorldVote` |
| `session/WorldResync.java` | `WorldResync` | KEEP | Step + state + save transfer | `MpDesync`, `MpCoop*` |
| `session/CoopSave.java`, `session/CoopDrops.java` | same | KEEP | Co-op save and drops (`LOST_MS` moves in from `Departures`, slice 5) | `HostedLobby`, `HostedSetup` |
| `session/BattleSaves.java` | `BattleSaves` | KEEP | Battle save on the BATTLE stream; every PC loads it in co-op too | `EnginePlay` |
| `session/PlayGate.java` | `PlayGate` | KEEP | Stops the frame once this PC's engine ended | `MpPlay` |
| `session/ViewRequests.java` | `ViewRequests` | REMOVE | View asks/answers/city/tape/hashes routing (slice 2) | `MpViews`, sessions, `MpSaves` |
| `session/DealInbox.java` | `DealInbox` | REMOVE | Which deals to show this PC (slice 3) | `MpDeals` |
| `session/PlayerTerms.java` | `PlayerTerms` | REMOVE | The terms of a deal between players (slice 3) | `MpPlayerDiplomacy` |
| `session/TariffSteps.java` | `TariffSteps` | REMOVE | Tariff slider steps (slice 3) | `MpPlayerDiplomacy` |
| `session/Departures.java` | `Departures` | REMOVE | Own-city disconnect/lost holds; `LOST_MS` moves to `CoopDrops` (slice 5) | `MpGone`, sessions, `CoopDrops` |
| `net/Message.java` | `Message` | SHARED | Records deleted with their feature (§4 lists them) | `Protocol`, sessions, menu |
| `net/Protocol.java` | `Protocol` | SHARED | Dead cases removed, `VERSION` 43, the Welcome/Start/Running encodings follow `LobbySettings` (§4) (slice 9) | everything |
| `net/Node`, `TcpNode`, `SteamNode`, `SteamPort`, `SteamLease`, `Resend`, `Liveness`, `Pieces`, `ConditionedNode`, `DelayLine`, `NetConditions`, `RecordingNode`, `StreamKind`, `LobbyMember` | same | KEEP | Transport, reliability, pacing, test conditions, recording; no mode knowledge | sessions, menu |
| `log/*` (9 files) | `EventQueue`, `IncidentCopies`, `NewEntries`, `PlayLog`, `Recorder`, `RecorderStream`, `SameLine`, `SessionCopy`, `SessionLog` | KEEP | Logging and recorder; mode-free | `MpLog`, `MpReports`, sessions |
| `report/*` (4 files) | `CrashCopies`, `HsErr`, `ReportOutbox`, `ReportStore` | KEEP | Reports to the host; mode-free | `MpReports`, `HostedSetup` |
| `trade/DepotMessages.java` | `DepotMessages` | REMOVE | Depot messages with player partners (slice 3) | `MpDepotMessages` |
| `trade/DepotPrice.java` | `DepotPrice` | REMOVE | Price of a market sale between players (slice 3) | `MpPlayers`, `MpPlayerWindow`, `MpDepotMessages` |

### 2.4 `mod/src/main/java/view/` (12 files, 4 REMOVE)

These sit in the game's `view.*` packages for package-private access (`docs/hooks.md`); none of them may call a stage's `set()`.

| File | Class | Verdict | Why | Used by |
| --- | --- | --- | --- | --- |
| `view/world/generator/MpMapStage.java` | `MpMapStage` | KEEP | Map step panel | `MpGameBuild` |
| `view/world/generator/MpFactions.java` | `MpFactions` | SHARED | Factions step; drop `f.living()`, `beginSettling`, "Place your city-state", `settle()`. The location screen is already host-only because `coopJoiner()` returns true for everyone but the host (slice 6) | `MpMapStage`, `MpLocationStage`, `MpFactionStage` |
| `view/world/generator/MpFactionScreens.java` | `MpFactionScreens` | SHARED | Interface; the `MpJoinScreens` implementor goes (slice 6) | `MpFactions`, `MpFactionStage` |
| `view/world/generator/MpFactionStage.java` | `MpFactionStage` | KEEP | Race and Customize Faction screens | `MpFactions` |
| `view/world/generator/MpLocationStage.java` | `MpLocationStage` | SHARED | Place Capital for the host's single pick; drop the `MpSpotNotice` placer interface and the `others/otherX/...` accessors (slice 6) | `MpFactions` |
| `view/world/generator/MpSpotMarks.java` | `MpSpotMarks` | SHARED | Draws the picked spots; trimmed to the host's own pick (slice 6) | `MpLocationStage` |
| `view/world/generator/MpMinimapCursors.java` | `MpMinimapCursors` | KEEP | Other players' cursors on the setup minimap | `MpFactions` |
| `view/world/generator/MpJoinScreens.java` | `MpJoinScreens` | REMOVE | Hot-join and living-world location screen on a built world (slice 6, after both users are gone) | `MpJoinSettle` (slice 5), `MpSettle` (6) |
| `view/world/generator/MpSpotPlacer.java` | `MpSpotPlacer` | REMOVE | 3×3 city-state placer on a built world (slice 6) | `MpJoinScreens`, `MpSettle`, `MpJoinSettle` |
| `view/world/generator/MpSpotNotice.java` | `MpSpotNotice` | REMOVE | "Guaranteed connection to X" and the road-link notice: both describe rival picks (slice 6) | `MpLocationStage`, `MpJoinScreens`, `MpSpotPlacer` |
| `view/world/generator/MpRegionLines.java` | `MpRegionLines` | REMOVE | Region outlines while settling a city-state (slice 6) | `MpJoinScreens` |
| `view/sett/ui/minimap/MpCityMinimap.java` | `MpCityMinimap` | KEEP | City minimap body for cursors | `MpSessionPanel` |

**Totals.** 188 Java files under `mod/src/main/java`: **40 REMOVE** (26 `menu`, 10 `sosgsgmp`, 4 `view`), the remaining 148 KEEP, of which the SHARED rows are trimmed by the slices of §7. Tests: 62 files (two, `net/FakeSteam` and `log/RecorderReader`, are helpers). **Seven go entirely** — `ViewRequestsTest`, `DealInboxTest`, `PlayerTermsTest`, `TariffStepsTest`, `DeparturesTest`, `DepotMessagesTest`, `DepotPriceTest` — and these shrink: `FactionStepTest` (classic and living cases), `LoopbackSetupTest` (the separate-cities half), `CampaignTest`, `CampaignStoreTest`, `ProtocolTest`, `RestartVotesTest` (new-world vote only). Every test that builds a `LobbySettings` (`CursorsTest`, `LoopbackLobbyTest`, `LoopbackSetupTest`, `SteamLobbyTest`, `ProtocolTest`) needs its constructor updated in slice 7.

---

## 3. Entry points

### 3.1 How the menu flows today

1. Hook M1 (`mod/patches/M1-multiplayer-button.patch`, `menu/ScMain.java`) inserts `MpMenu.button(menu)`. On click `MpMenu` is built once (prefs, builds, all screens, the autopilot) and `MpScreenMain` is shown; `MpInviteWatch` keeps Steam open while any screen draws.
2. `MpScreenMain`: Create Lobby → `MpScreenCreate`; Load Saved Lobby → `MpScreenResume`; Join by IP → `MpScreenJoin`; Join through Steam → `MpScreenSteamJoin`.
3. `MpScreenCreate`: name, port, players, difficulty, **world row** (Vanilla / Living world / **Co-op (shared city)**), titles, then "Create (Direct IP)", "Create Steam lobby" and "Co-op from a save" (active only with Co-op chosen). It builds `LobbySettings` via `withLivingWorld/withTitles/withCoop` and opens a `HostedLobby` (TCP or Steam).
4. `MpScreenCoopSave` lists `SaveFile.list()`; Host calls `MpCoopSave.ofGameSave(...).host(...)`, which builds `LobbySettings…withFromSave(name)`, opens a `HostedLobby` and calls `lobby.startFrom(CoopSave)`.
5. `MpScreenResume` lists this PC's `CampaignRecord`s. A co-op record → `hostCoop` → `MpCoopSave.ofCampaign`; a separate-cities record → `LobbySettings.resuming(new Resume(campaign, number))` and a lobby only the campaign's players can join.
6. `MpScreenJoin` / `MpScreenSteamJoin` open a `JoinedLobby`; the Steam screen also handles an accepted invite (`joinInvite`).
7. `MpScreenLobby` pumps the `LobbySession`, shows roster/settings/status, Start Lobby (with the freeze/remove question when a resume is missing players), Invite, Leave. On STARTED it creates `WorldGenAdapter`/`WorldSetupAdapter` and calls `session.handOver(...)` → `HostedSetup` or `JoinedSetup`. It then branches: `candidate && coop` → `MpWorldLoad`; `candidate && returning` → `comeBack`; `candidate` → `MpJoinSettle`; `fromSave` → `MpWorldLoad(save)`; `resumed` → `MpWorldLoad(record)`; else `MpGameBuild`.
8. `MpGameBuild` → `MpMapStage` (map step) → `MpFactions` (race, Customize Faction, `MpLocationStage`, or `MpSettle` for a living world) → Initialize World → `MpWorldLoad` → `MpSessionPanel` + `MpPlay`. `MpCoopStart` runs the host's landing resync before Go.
9. In game `MpPlay.frame()` fans out to `MpDesync`, `MpGone`, `MpViews`, `MpSaves`, `MpHotJoin`/`MpCoopJoin`, `MpExit`, `MpClosed`, `MpPause`, `MpRestartVote`, `MpNotices`, `MpReports`, `MpLoading` and `MpMismatch`.

### 3.2 The co-op-only flow

```
Multiplayer
 ├─ Host a game ────────────► MpScreenCreate (name, port, players, difficulty, titles)
 │                             ├─ Create (Direct IP) / Create Steam lobby → HostedLobby (new city)
 │                             └─ Start from a save… → MpScreenCoopSave → MpCoopSave → HostedLobby.startFrom
 ├─ Load a saved city ──────► MpScreenResume (co-op records only) → MpCoopSave.ofCampaign → HostedLobby.startFrom
 ├─ Join by IP ─────────────► MpScreenJoin → JoinedLobby
 └─ Join through Steam ─────► MpScreenSteamJoin → JoinedLobby   (also an accepted invite, MpInviteWatch)
```

Then, in one shape only:

- `MpScreenLobby`: roster, difficulty/players/titles (and "from the save X" when it starts from one), Start Lobby (2+ players, always; no freeze/remove question and no "Missing:" line), Invite, Leave.
- Start: no map step when `fromSave` (the save *is* the world); otherwise `MpGameBuild` → `MpMapStage` → `MpFactions`.
- `MpFactions`: every player sees the roster and the status line; only the host gets race, titles, Customize Faction, Place Capital and Ready; everyone else sees "waiting for the host" and Leave (`coopJoiner()` already does this). Initialize World needs only the host's Ready.
- `MpWorldLoad`: every PC loads the host's built world or the co-op save. The host lands (`openLanding`) only for a new city; nobody lands for a save.
- `MpCoopStart`: host's landing → `Engine.resyncSave` → `Resync` at step 0 → every PC `resyncLoad` → each reports `StartSpot` → the host's `Go`.
- In game: `MpSessionPanel` (players, step, pace, saves, leave; cursors), `MpChat`, `MpPlay` (desync, saves, co-op join, exit, closed, pause, notices, reports, loading), `MpCoopJoin` for a mid-game join, `MpCoopStart`'s idle state, `MpSieges`/`MpSiegeNotice`/`MpSiegeRow` for an NPC siege of the shared capital, `MpEscapeMenu`/`MpExit` (Save Campaign, Quit to menu, Exit, and "Leave the game" for a joining player).
- `MpScreenResume` for a co-op campaign: any player hosts from their own save of it, and anyone joins (§5 Co-op 8).

What disappears from the menu: the world row and "Living world", the separate-cities resume (player keys, slot 0 must be present, freeze/remove), hot-join ("The game is under way. The host is asked whether you can join it with a city-state of your own."), the frozen player's return, and the "Missing: …" status.

---

## 4. Protocol

`Protocol.VERSION` is **42** today. This split changes encodings, so it becomes **43**: a separate-cities build and a Polis build must not join each other, and the version short is the only guard (`docs/architecture.md`, "Versions").

### 4.1 Message types that become dead

Deleted from `Message`, from `Protocol.encode`/`decode` and from every switch (`HostedSetup.received`, `JoinedSetup.received`, `HostedLobby`, `JoinedLobby`). Numbers are never reused: leave the `private static final int` slots empty with a comment, as `25` already is.

| # | Type | Feature | Verdict |
| --- | --- | --- | --- |
| 32–36, 39 | `ViewAsk`, `ViewAnswer`, `ViewClose`, `ViewCity`, `ViewHashes`, `ViewTape` | City viewing | delete |
| 29, 30 | `PlayerGone`, `GoneChoice` | Own-city disconnect hold | delete |
| 43, 44 | `PlayerLost`, `PlayerBack` | Own-city lost-connection hold | delete |
| 55 | `FreezeAsk` | Leave and freeze | delete |
| 51, 52 | `JoinPick`, `JoinPicked` | Hot-join pick | delete |
| 53, 54 | `Restart`, `Restarted` | Hot-join and freeze-rejoin restart | delete |
| 56 | `RejoinPart` | Freeze rejoin files | delete |
| 49 | `SettlePart` | Living-world settling snapshot | delete |
| 5 | `Start(freezeMissing)` | message stays, the field goes (always false) | shrink |
| 50 | `Running(boolean returning)` | stays — co-op's `coopHello` sends `Running(false)` to say "the game is under way"; only the field goes | shrink |

Kept with their feature: `Hello`, `Welcome`, `Roster`, `Refused`, `Leave`, `Map*` (7–13), `Pick/Picks/Ready/SlotMap/WorldPart/Loaded/StartSpot/Go/WorldPlayers` (14–21), `Cursor`, `Stream`, `Resync`, `SaveAt/Saved/SaveDone`, `QuitAsk`, `Chat`, `Pause`, `Report`, `Loading`, `Heartbeat`, `Sequenced`, `Resume`, `Resumed`, `CoopJoin`, `CoopEnter`, `Notice`, and `RestartCall/RestartVote/RestartAnswer` (57–59) **only** for the setup's new-world vote (`RestartCall.NEW_WORLD`).

### 4.2 Encodings that change

- `Welcome`: `LobbySettings` keeps `difficulty`, `maxPlayers`, `titles`, `fromSave`; drops `livingWorld`, `coop` and the `Resume` block. Both `writeSettings`/`readSettings` change.
- `Start`: one byte fewer.
- `Running`: one byte fewer.
- `Campaign` inside `SaveAt`, `CoopEnter`, `Restart` (`writeCampaign`/`readCampaign`): `coop` becomes implicit and the encoder omits it.
- `Refusal` ordinals: append-only; the dead values stay so no ordinal shifts.

### 4.3 Same-files code

`GameFiles.code()` hashes the mod's script jar, so every Polis build already differs from a separate-cities build. The protocol bump makes the refusal explicit (`Refusal.WRONG_VERSION`) instead of a mysterious file difference.

---

## 5. Persistence

### 5.1 The campaign record (`CampaignRecord`, format 7 today)

Keys written by `toText()`: `format`, `campaign`, `name`, `seed`, `difficulty`, `titles`, **`coop`**, `players`, then per player `key`, `name`, `slot`, **`removed`**, **`eliminated`**, **`frozen`**, then `number`, `kind`, `time`, `slot`, `file`, `worldHash`, `lastReports`.

- **Stays:** `format`, `campaign`, `name`, `seed`, `difficulty`, `titles`, `players.*` (`key`, `name`, `slot`), `number`, `kind`, `time`, `slot`, `file`, `worldHash`, `lastReports`.
- **Dead:** `coop` (always true), `removed`, `eliminated`, `frozen` (never set in co-op; `Campaign.removing/freezing/eliminating/thawing` go).
- **Format:** write **`FORMAT = 8`** without the dead keys. `fromText` must still read 1–7, because a co-op campaign saved by the pre-split build must open; it must **refuse** a format ≤ 7 record whose `coop` is false with a named reason ("this campaign is from the separate-cities version, which this build doesn't play"). Refusing at load beats playing a half-shaped campaign.
- `CampaignRecord`'s constructor requires `slot` to be one of the campaign's players; in co-op a leaver's PC number is rewritten by `Campaign.coopJoining`, so the invariant holds. Assert it in `CampaignTest`.

### 5.2 Saves

- Multiplayer saves stay in `sosgsgmp/saves` (`DataLayout.saves()`), each record naming its file. A co-op campaign saves the **whole game** once per PC, so every PC's file holds the shared city; that does not change in the split.
- A co-op campaign's save is what `MpCoopSave.ofCampaign` sends to joiners; no per-player city save exists.
- `sosgsgmp/reports/<campaign>/<slot>-<name>/` on the host keeps the joining PCs' saves; still needed.
- Pre-split **separate-cities** saves (`coop=false`) are greyed in `MpScreenResume` with the reason, never deleted.

### 5.3 Data folders and settings

Unchanged by this split: `sosgsgmp/{saves,campaigns,logs,reports,recorder,autopilot,engine}`, `layout.txt` (version 2), `sosgsgmp/lobby.properties`. The `sosgsgmp` → `polis` folder rename is a later, separate change (`docs/brand/polis.md`).

Dead in the wire/record sense (not in the prefs file): `LobbySettings.livingWorld`, `LobbySettings.resume` (`Resume`), `LobbySettings.coop`, `Lobby.freezesMissing`, `SaveOrder.freezes()/freeze`. `LobbyPrefs` keeps every field it has (name, address, port, difficulty, maxPlayers, mapSize, playerKey, reports) — all still used.

### 5.4 What a migration must do for existing co-op campaigns

1. Read format ≤ 7 records; `coop=true` ones are presented and play exactly as before; `coop=false` ones are greyed as unsupported.
2. Do **not** rewrite record files at startup: `CampaignStore` is read on the menu, and a write failure must not hide a save. Rewrite a record as format 8 only when that save is next written by `MpSaves` (the record already follows the save), so conversion is lazy and lossless.
3. Keep the recorder copies and log folders addressed by campaign id — the id does not change, so nothing moves.
4. A co-op campaign's `fromSave` name is only the lobby's label; nothing to migrate.
5. Leave separate-cities campaigns' files on disk untouched; a player who wants them back installs the pre-split build. Say so in the release notes.
6. `layout.txt` stays at version 2 (no folder move), so no `DataLayout.VERSION` bump is needed.

---

## 6. Engine API the mod stops calling

SOSDET keeps all of it. This is the list a later engine cleanup may consider; the mod simply stops calling these (`Engine` = `sosdet.Engine`).

**City viewing and observers**
`Engine.viewing`, `Engine.viewingHere`, `Engine.view(int)`, `Engine.viewOpen`, `Engine.viewRefusal`, `Engine.viewBegin`, `Engine.viewEnd`, `Engine.viewOut`, `Engine.viewIn`, `Engine.viewRejoin`, `Engine.viewRejoinDue`, `Engine.viewLoading`, `Engine.viewHashOut`, `Engine.viewHashIn`, `Engine.viewTapeOut`, `Engine.viewTapeIn`, `Engine.viewDesync`, `Engine.viewDesyncReport`, `Engine.viewDesyncParts`, `Engine.viewLimit`, `Engine.viewCaughtUpSeconds`, `Engine.lastViewLoadMs`, `Engine.hashedDivisions`, `Engine.spectating`, `Engine.spectator`, `Engine.spectatorLeft`, `Engine.lastHuman`.
Callers today: `EnginePlay`, `ViewRequests`, `MpViews`, `MpSaves`, `MpPlay`, `MpLoading`, `MpLog`, `MpAutopilot`.

**Deals, treaties, tariffs and trade between humans**
`Engine.deals`, `Engine.dealAnswers`, `Engine.dealRefusal`, `Engine.dealPropose`, `Engine.dealAcceptRefusal`, `Engine.dealAnswer`, `Engine.dealCancelRefusal`, `Engine.dealCancel`, `Engine.dealRegionRefusal`, `Engine.warRefusal`, `Engine.declareWar`, `Engine.tariff`, `Engine.tariffRefusal`, `Engine.setTariff`, `Engine.tariffRevenue`, `Engine.tributePercent`, `Engine.dealSpare`, `Engine.tradeReaches`, `Engine.transferred`/`Engine.traded`, `Engine.reportedPrice`, `Engine.reportedDepot`, `Engine.reportedStock`, `Engine.reportedTollDivisor`, `Engine.transfers`, `Engine.lastTransfer`; types `DealBook`, `TradeTally`, `TariffBook`, `txn.TransferLog`.
Callers today: `PlayerDeals`, `MpDeals`, `MpPlayerDiplomacy`, `MpPlayerWindow`, `MpPlayers`, `MpDepotMessages`, `MpNotices`, `MpDiplomacyLog`, `MpTransferLog`, `PlayerTerms`, `TariffSteps`.

**Stationing**
`Engine.stationedCount`, `Engine.stationedArmy`, `Engine.stationedOwner`, `Engine.stationedHost`, `Engine.stationedDivOwner`, `Engine.stationGranted`, `Engine.stationFights`, `Engine.stationRefusal`, `Engine.station`, `Engine.stationMoveRefusal`, `Engine.stationAttackRefusal`, `Engine.stationDivisions`, `Engine.stationCampState`, `Engine.stationCamp`, `Engine.stationEndRefusal`, `Engine.stationEnd`, `Engine.stationSupplyRefusal`, `Engine.stationSupply`, `Engine.stationGrantRefusal`, `Engine.stationGrant`; type `station.StationBook`.
Callers today: `PlayerStations`, `MpStationing`, `MpStationFlow`, `MpNotices`, `MpPlay`.

**Sieges and assaults of a player's city, and battles between players**
`Engine.assault`, `Engine.assaultTaken`, `Engine.assaultTermsTake`, `Engine.assaultTerms`, `Engine.assaultTermsRefusal`, `Engine.assaultOutcomeTake`, `Engine.assaultPeopleInCity`, `Engine.assaultInDays`, `Engine.lastAssault`, `Engine.besiegedSince`, `Engine.battleOutcomeTake`, `Engine.allyAsked`, `Engine.allyAnswer`, `Engine.localBattle`, `Engine.localBattleOf`, `Engine.localBattleRunning`, `Engine.localBattles`, `Engine.removeHuman`, `Engine.removeRefusal`, `Engine.removeHumanAtStart`, `Engine.retired`, `Engine.freezeHuman`, `Engine.freezeRefusal`, `Engine.frozen`, `Engine.freezeAtStartRefusal`, `Engine.freezeHumanAtStart`, `Engine.thawHuman`, `Engine.rejoinOut`, `Engine.rejoinLoad`, `Engine.uncarveDue`, `Engine.uncarve`, `Engine.uncarveGone`, `Engine.worldEditHold`, `Engine.takeRestartAsked`, `Engine.restartRefusal`, `Engine.restartBattle`; types `Assault`, `AssaultTerms`, `LocalBattle`, `BattleOutcome`, `BattleKey`, `DesyncHold.edit()`, `OwnBattle`.
Callers today: `MpAssaultOutcome`, `MpAssaultTerms`, `MpBattleOutcome`, `MpAllyJoin`, `PlayerSieges` (terms only), `MpGone`, `MpHotJoin`, `MpJoinSettle`, `MpRestartVote`, `MpSessionPanel`, `MpDesync` (un-carve), `EnginePlay`, `MpAutopilot`.

**Separate-city setup and world carving**
`Engine.buildWorld`, `Engine.buildWorldForCarving`, `Engine.carveHumans`, `Engine.carveLinks`, `Engine.settleProblem`, `Engine.locationProblem` (the multi-pick rule; the host's single pick keeps whichever overload serves it — check before deleting), `Engine.joinSlot`, `Engine.addHuman`, `Engine.addMissingHumans`, `Engine.ownCity`, `Engine.ownCityAt`.
Callers today: `WorldSetupAdapter`, `FactionStep`, `MpWorldLoad`, `MpJoinSettle`, `MpSettle`.

**City reports**
`Engine.reportsOut` (already suppressed in co-op: `REPORTS -> coop ? NONE`), `Engine.reportsIn`, `Engine.reportMismatch`; type `report.ReportMismatch`.
Callers today: `EnginePlay`, `MpMismatch`.

**World-only resync** (co-op resyncs the whole game)
`Engine.worldResyncSave` in its world-only form and `Engine.worldResyncLoad`; `Engine.resyncSave`/`Engine.resyncLoad` stay (co-op's path).

---

## 7. Ordered slices

Rules for every slice: `gradlew.bat compileJava compileTestJava` must pass at its end (Java is all-or-nothing, so a slice deletes a feature's UI, domain and call sites together); `gradlew.bat test` must stay green; and run `gradlew.bat build` before merging, because only `applyPatches` + `compileGamePatches` prove that a deleted hook patch is really gone. The protocol is untouched until slice 9, so every intermediate build still joins itself.

Verification vocabulary: **C** = `gradlew.bat compileJava compileTestJava`; **T** = `gradlew.bat test`; **B** = `gradlew.bat build` (includes `checkJar`); **L** = the named `LoopbackSetupTest` cases; **A** = an autopilot run (`MpAutopilot` with `coop=1`, `fromsave=…`, `steps=…`, `ondesync=…`) through `tools\twopc.py`.

**Why this order and not "menu first":** three files are mutually referenced — `MpPlayerWindow` → `MpViews` and `MpStationing`; `MpViews` → `MpStationFlow` (it owns it) and `MpPlayerWindow` (the View city button); `MpStationFlow` → `MpViews.current()`. Deleting any one first breaks the other two. Stationing (1) removes itself and the Armies tab; viewing (2) then removes itself and the View city button; only then can the window and `MpPlayers` go (3). Everything after that is a clean leaf each time.

### Slice 1 — Stationing (hook M15)

- **Files:** delete `menu/MpStationing.java`, `MpStationFlow.java`, `MpStationDefend.java`, `MpMessage.java`, `sosgsgmp/game/PlayerStations.java`, `mod/patches/M15-station-on-map.patch`; in `menu/MpPlayerWindow.java` remove the Armies tab (`new MpStationing(...)`); in `menu/MpViews.java` remove the `stations` field and its `stations()` accessor; in `menu/MpPlay.java` remove the `PlayerStations.fights(...)`/`views.defend(...)` branch of `invasions()`; in `menu/MpNotices.java` drop the `STATIONED/STATION_ENDED/STATION_SUPPLIED/STATION_GRANT` cases; in `menu/MpAutopilotCommands.java` drop the station commands; in `docs/hooks.md` remove row M15.
- **Breaks:** `MpViews` loses `defend(...)`, `MpPlayerWindow` loses a tab; both are edited in place so the build stays whole.
- **Verify:** C, T, B, L (a co-op game with a stationed army is impossible afterwards; no test covers stationing).
- **Safe because:** the engine keeps the stationing book; only the mod's buttons and notices go, and the one remaining caller (`MpPlay.invasions`) loses a branch that could not fire in co-op.

### Slice 2 — City viewing

- **Files:** delete `menu/MpViews.java`, `MpViewAsk.java`, `MpViewBar.java`, `sosgsgmp/session/ViewRequests.java` (`MpViewNotice` stays until slice 4, where its last users go); remove the `MpViews.current()` static from `docs/architecture.md` "Static state"; cut the whole view section from `game/EnginePlay.java` and the view methods from `session/EnginePort.java`; cut `SetupSession.views()`, the `views` field and every `View*` case in `session/HostedSetup.java` and `session/JoinedSetup.java`; cut the view kinds from `session/Loading.java`, `menu/MpLoading.java`, the view lines from `menu/MpLog.java`; cut `MpSaves`'s `viewOpen`/`viewingHere`/`canSaveToExit` closing (`canSave()` keeps its other clauses); cut `MpPlay`'s `views.frame()` and the `if (!setup.coop())` guard around it; in `menu/MpPlayerWindow.java` remove the View city button (the three `MpViews.current()` call sites); drop the view commands from `MpAutopilot{,Commands}`.
- **Breaks:** `Message.View*` records stay in the enum (numbers unused) until slice 9; `MpViews`' `hostHold` window and `MpSaves`' `ViewRequests` use go with them; `MpSaves.canSaveToExit()` becomes an alias of `canSave()` (its only remaining reason to differ was a view), or its two callers (`MpExit`, `MpDesync`) are switched to `canSave()`; `MpPlay`'s "Assault" notice still uses `MpViewNotice`, which is why that file waits for slice 4.
- **Verify:** C, T (`ViewRequestsTest` deleted), L (`aCoopPlayerWhoLeavesGoesOffEveryRosterAndNobodyHolds` and the co-op join cases pass), B, A.
- **Safe because:** a view needs two cities; `MpPlay` already skipped `views.frame()` in co-op.

### Slice 3 — Other players as factions: windows, diplomacy, deals, trade, depots

One slice because `MpPlayers` is the single entry point for hooks M2–M5, M7 and M12, and `MpPlayerWindow` is the only UI for deals, stationing (already gone), tariffs, the Goods tab and the depot prices.

- **Files:** delete `menu/MpPlayerWindow.java`, `MpPlayerDiplomacy.java`, `MpDeals.java`, `MpDealMessage.java`, `MpDiplomacyLog.java`, `menu/MpPlayers.java` (move `inGame()` into a new small `menu/MpInGame.java`), `sosgsgmp/game/PlayerDeals.java`, `sosgsgmp/session/PlayerTerms.java`, `DealInbox.java`, `TariffSteps.java`, `menu/MpDepotMessages.java`, `sosgsgmp/trade/DepotMessages.java`, `DepotPrice.java`, `sosgsgmp/game/DepotTexts.java`, `mod/patches/M2-map-click-player.patch`, `M3-region-banner-player.patch`, `M4-faction-list-players.patch`, `M5-player-hover.patch`, `M7-economy-players.patch`, `M12-depot-players.patch`, `M13-depot-messages.patch`, `M16-long-region-names.patch`; repoint `M10-no-resettle.patch` and `M14-map-divisions.patch` at `MpInGame.inGame()`; cut `MpChat`'s `MpPlayers.open` line, `MpChatBox`'s `opens` callback/row slot/tooltip, `MpSessionPanel`'s `deals` field and its status line, `MpLog`'s `MpDiplomacyLog`, `MpNotices`'s `WAR/PEACE/VASSAL/TARIFF/STANCE_PASSED` cases and `passedText`, `MpAutopilot{,Commands}`'s deal/war/peace/diplo/depot commands; update `docs/hooks.md` (M2–M5, M7, M12, M13, M16 gone; M10/M14 now name `MpInGame`).
- **Breaks:** the eight deleted patches stop applying, so `compileGamePatches` fails until they are removed; `MpPlayerWindow`'s deletion is what makes `MpPlayers`' depot methods unreferenced.
- **Verify:** C, T (`PlayerTermsTest`, `DealInboxTest`, `TariffStepsTest`, `DepotMessagesTest`, `DepotPriceTest` deleted), B, and a manual check that the faction list, Economy & Trade and the depots show NPCs only.
- **Safe because:** every remaining caller is inside this slice; `inGame()` is the only method two other hooks need.

### Slice 4 — Battles between players, assaults on player cities, the restart vote, allies

- **Files:** delete `menu/MpAllyJoin.java`, `MpAssaultOutcome.java`, `MpAssaultTerms.java`, `MpBattleOutcome.java`, `MpRestartVote.java`, `MpViewNotice.java` (its last users are `MpPlay`'s "Assault"/"Eliminated" notices and `MpAssaultTerms`); trim `MpPlay` (`outcome`, `assaultOutcome`, `assaultTerms`, `assaultStart`, `battles`, `allyPrompt`, `spectator`, the last-player-standing line) and move `MpAssaultOutcome.invasionText` there first if NPC invasions still notify (§8, item 1); trim `MpSessionPanel` (restart and sally buttons, siege status lines) and `PlayerSieges` (`taken/terms*`); trim `EnginePlay`/`EnginePort` (`localBattle*`, `ally*`, `battleOutcomeTake`, `restart*`, `removeHuman/freezeHuman/retired/frozen/uncarve*`, `reportsOut`/`reportsIn`); trim `RestartVotes`/`RestartTally` to `NEW_WORLD`; trim `MpNotices` (`battleOver`, `ALLY_*`, `RESTART`), `MpPause`/`PauseSync` (`LOCAL_BATTLE`), `MpLoading` (local-battle kinds), `MpLog` (assault, local-battle and mismatch lines), `MpSaves` (the save-before-battle hold, if §8 item 6 says it goes), `MpExit` (the battle/assault save refusals), `MpAutopilot{,Commands}` (battle, assault, restart and mismatch commands); delete `MpMismatch.java`.
- **Breaks:** `MpSaves.frame()` loses `battleAhead()`/`battleGo()`; `MpExit.quit`'s refusal chain becomes "no save needed to leave" for a joining player; `MpDesync`'s battle branch stays only if a battle desync can still happen (it can — co-op battles run on every PC — so keep it).
- **Verify:** C, T (`RestartVotesTest` reduced to the new-world vote), L (`theEngineStreamsReachTheirTakersOnceEach` and `aJoinersBattleSaveReachesEveryOtherPcWhole` still pass, since `BattleSaves` is kept), B, A (a co-op game with an NPC battle and an NPC siege).
- **Safe because:** every deleted window needs a second human faction; the shared pause, battle loads, battle saves and battle hashes are untouched.

### Slice 5 — Own-city disconnects, freeze and hot-join

- **Files:** delete `menu/MpGone.java`, `MpHotJoin.java`, `MpJoinSettle.java`, `sosgsgmp/session/Departures.java` (move `Departures.LOST_MS` into `sosgsgmp/session/CoopDrops.java` first); cut `MpPlay`'s `gone.frame()`, `hotJoin.frame()`/`ended()` and the `hotJoin` branch (keep `coopJoin.frame()`); cut `SetupSession`'s hot-join and freeze members and the `sendSnapshot`/`takeJoinPick`/`answerJoinPick`/`joinReturning`/`restart*`/`rejoinFiles` defaults (keep `candidate()`, `takeJoinPicked()` is hot-join only and goes), `HostedSetup`/`JoinedSetup`'s frozen-return and rejoin paths, `FreezeAsk`, `PlayerGone/Lost/Back/GoneChoice`, `frozenGone`, `dropLost`, `spectatorGone`, the `rejoin`/`thaw`/`remove`/`freezeAtStart` paths; cut `Message.PlayerGone/GoneChoice/PlayerLost/PlayerBack/FreezeAsk/Restart/Restarted/RejoinPart/JoinPick/JoinPicked`; cut `MpExit`'s freeze paths, `MpEscapeMenu`'s freeze entry, `MpSaves`'s `saveAndFreeze`/`frozeHere`, `SaveOrder.freezes()`, `MpJoinAsk.returning`; cut `MpScreenLobby`'s `returning`, `restarted`, `comeBack`, the `candidate && returning` and plain `candidate` → `MpJoinSettle` branches (keep `candidate && coop` → `MpWorldLoad`); cut `MpWorldLoad`'s `addNewcomer`, `addMissedJoins`, `rejoin`, `freezeAtStart`, `removeAtStart`.
- **Breaks:** `MpScreenLobby.updateSetup` shrinks from five branches to three by slice 7 (`candidate && coop` → `MpWorldLoad`; `fromSave`; the map build); `view/world/generator/MpJoinScreens.java` loses one user but keeps `MpSettle`'s, so it is deleted in slice 6.
- **Verify:** C, T (delete `DeparturesTest`; in `LoopbackSetupTest` delete the player-gone, lost, freeze, rejoin, remove, hot-join and restart-vote cases; keep every `aCoop*` case), L, B, A.
- **Safe because:** ADR 0015 already makes co-op never hold and never send these messages; the slice deletes the code only they reached.

### Slice 6 — Living world

- **Files:** delete `menu/MpSettle.java`, then `view/world/generator/MpJoinScreens.java`, `MpSpotPlacer.java`, `MpSpotNotice.java`, `MpRegionLines.java` (in that order: `MpJoinScreens` outlives `MpJoinSettle` but not `MpSettle`); trim `MpFactions` (`f.living()`, `beginSettling`, "Place your city-state", `settle()`), `MpLocationStage` (the `MpSpotNotice.Spots` implementation, `others/otherX/otherY/otherName`, the `notice`), `MpSpotMarks` (own pick only), `FactionStep` (`living/settling/beginSettling/canBuildForSettling/onSettling`), `FactionWorld`/`WorldSetupAdapter` (`buildWorldForCarving`, `carveHumans`, `carveLinks`, `settleProblem`, `capitalOf`), `SetupSession`/`HostedSetup`/`JoinedSetup` (`takeSettleWorld`, `SettlePart`, the two-press Initialize), `MpWorldLoad` (the living carve), `LobbySettings.livingWorld`, `MpScreenCreate`'s world row entry.
- **Breaks:** `Message.SettlePart` and `Protocol.SETTLE_PART` survive until slice 9; `HostedSetup.initialize` loses its first press.
- **Verify:** C, T (`FactionStepTest`'s living cases and `LoopbackSetupTest.aLivingWorldIsBuiltAndEveryPlayerSettlesOnIt` deleted), L, B.
- **Safe because:** the living world is a separate setup path with a separate message, and co-op never set `livingWorld`.

### Slice 7 — Separate-cities resume

- **Files:** trim `LobbySettings` (drop `resume`/`Resume`, `coop`, `withLivingWorld`, `withCoop`, `resuming`; add `withFromSave` only), `Lobby` (`missing`, `freezesMissing`, the slot-0 rule), `LobbySession`/`HostedLobby`/`JoinedLobby` (`start(boolean)`, `freezesMissing`), `Message.Start`, `HostedSetup`/`JoinedSetup` (`freezesMissing` and the `Start` field), `Campaign` (`removing/freezing/eliminating/thawing`; keep `Player`'s three flags, which the record still writes until slice 10), `SaveRound`, `MpScreenLobby` (the freeze/remove prompt, `missing`, `resumed`, `resumeProblem`, `findResumed`), `MpScreenResume` (the separate-cities host path and the player-key refusal), `MpWorldLoad` (`resumed`), `MpAutopilot` (`resume=1`/`oldest` must drive the co-op resume instead); update every `new LobbySettings(...)` call (screens, `ProtocolTest`, `Loopback*`, `SteamLobbyTest`, `CursorsTest`).
- **Breaks:** the Welcome `Resume` block and every `settings.resume()` call; the `MpScreenResume` list shows only `coop=true` records.
- **Verify:** C, T (rewrite the resume cases as co-op resume — `aCoopCampaignResumesFromTheHostsSaveWithAnyPlayers` already exists — and delete the separate-cities ones), L, B, A (host a co-op save, then resume it).
- **Safe because:** `Resume` has exactly one consumer, and the co-op resume already runs through `fromSave`.

### Slice 8 — Pin the mode and finish the screens

- **Files:** `MpScreenCreate` (delete the world row, `worldButton` and its tooltips; Co-op is implicit; rename the buttons per `docs/brand/polis.md`), `LobbySettings` (drop `coop`), `SetupSession`/`HostedSetup`/`JoinedSetup`/`FactionStep` (drop `coop()` or make it a documented constant), `MpPlay`/`MpCoopStart`/`MpCoopJoin`/`MpWorldLoad` (the `setup.coop()` guards become unconditional; `new EnginePlay(setup.coop())` → `new EnginePlay()`), `MpSessionPanel`/`MpFactions` (the co-op status texts become the only ones; the "Co-op:" prefix may go).
- **Breaks:** about forty `setup.coop()` call sites; the compiler finds them all.
- **Verify:** C, T (whole suite), L (the co-op subset), B, A (new city and from-a-save).
- **Safe because:** it removes the last behavioural branch, and every remaining path is the branch co-op already took.

### Slice 9 — Protocol bump and dead messages

- **Files:** `Protocol` (`VERSION = 43`; delete the dead cases and constants with a comment, renumber nothing), `Message` (delete the dead records), `Refusal` (keep the dead ordinals, comment them), `writeSettings`/`readSettings`, `writeCampaign`/`readCampaign`, `Start`/`Running` fields, `ProtocolTest` (drop the deleted messages, add "a version-42 message decodes as `Unsupported`").
- **Breaks:** a Polis PC can no longer join a pre-split build, by design.
- **Verify:** C, T (`ProtocolTest.everyMessageRoundTrips` is the assertion that matters), B, A between two Polis PCs.
- **Safe because:** it is a pure wire change; every message that survives has already stopped being written.

### Slice 10 — Persistence: record format and refusals

- **Files:** `CampaignRecord` (`FORMAT = 8`, stop writing `coop/removed/eliminated/frozen`, read 1–7, refuse `coop=false` with a named reason), `Campaign.Player` (drop the three flags, now that nothing writes them), `MpScreenResume` (grey an unsupported record and say why), `MpCoopSave`/`MpSaves` (write 8), `DataLayout` (unchanged; comment the decision), tests `CampaignTest` and `CampaignStoreTest` (add: a format-7 co-op record loads; a format-7 separate-cities record is refused).
- **Breaks:** this build writes format 8; the pre-split build cannot read it (a one-way upgrade — acceptable).
- **Verify:** C, T, B, A (start a co-op save made by the pre-split build and play it).
- **Safe because:** it touches only the text format, with a round-trip test per AGENTS.md "Persistence".

### Slice 11 — Name, strings and docs

- **Files:** `build.gradle.kts` (`modInfo`: `NAME: "Polis"`, the `DESC:` one shared city; task names and `modDir` may stay `SOSGSGMP` until the folder rename), `README.md` (drop the "still carries the older separate-cities mode" note), `docs/spec.md` (§1, §2, §5, §6–§11, §15), `docs/architecture.md` (core-rule table, the Co-op paragraph, "Static state" now only `SteamLease`), `docs/hooks.md` (the surviving hooks rewritten), `docs/plan/HANDOFF.md`, a new ADR 0016 "Polis is co-op only" (what was removed, the record and protocol breaks), and `docs/brand/polis.md`'s "internal names still to change" list.
- **Verify:** B (`_Info.txt`), a manual launch that the mod list says Polis, and `tools\twopc.py` between two PCs with the new `_Info.txt`.
- **Safe because:** no code behaviour changes.

---

## 8. Risks and open questions

**Spec sections to rewrite.** §1 Overview and §2 Scope promise separate city-states. §5 "Co-op" must become the whole lobby section; its Map/Factions/Titles text assumes every player picks, and now only the host does. §6 Diplomacy, §7 Trade, §9's player-on-player sieges, §10 City viewing and most of §11 (resume with missing players, freezing, removing, hot-join, the disconnect choices, elimination and spectators) describe features that no longer exist. §15's acceptance criteria for diplomacy, trade, field battles between players, sieges, city viewing and "saves and resume" need replacing with co-op criteria. §16's open questions lose most of their subjects.

**ADRs.** Add "Polis is co-op only" (what was removed, why, what the record and protocol breaks mean). Mark ADR 0011 (stationing) superseded and narrow ADR 0006 (city viewing and assaults) to the engine's side. ADR 0013/0014/0015 remain the co-op design.

**Ambiguities to settle before slicing:**

1. **Battles against NPCs and NPC invasions in co-op.** ADR 0013 removes own-city mode, so `Engine.localBattles(true)` is never called and a battle runs on every PC. But spec §8/§9 describe an NPC battle and an NPC invasion of a capital as "on the fighting/defending player's PC only". Which is it in co-op? If the engine runs them in lockstep, this plan's keep-list is right (`BattleSaves`, the battle loading windows, the shared pause in a battle) but `Engine.assault()` may or may not fire for the shared city — check in a co-op session before deleting `MpAssaultOutcome`/`MpAssaultTerms`, and check whether `Engine.invasionNoticeTake()` still produces the "capital invaded" line.
2. **The sally in co-op.** ADR 0013 says only the *panel's* Sally out is hidden and the region panel's row (hook M9) still shows. A sally against an NPC besieger is a real co-op action, so `MpSiegeRow`/`MpSiegeNotice`/`PlayerSieges.sallyOut` should stay. Confirm that `sallyRefusal`/`sallyOut` mean something without own-city mode, and that `Engine.local()` (used by `PlayerSieges`) is the human slot (0), not the PC number, in co-op.
3. **Spectating and elimination in co-op.** Can the shared city be "eliminated"? If not, `MpPlay.spectator()`, the last-player-standing line and the "Eliminated" window go. If the engine can put every PC into spectator state, they must stay, and §11 needs a co-op rule.
4. **A runtime mismatch check in co-op.** `MpMismatch` is dead because no city reports are sent. Is the lobby's game-files code enough, or does Polis want a runtime check of the mod jars (the `Hello` already carries `GameFiles`)? Decide before deleting `MpMismatch`.
5. **`MpLongNames` and hook M16.** They exist for long *player* faction names. With one human faction the name is the host's, and vanilla already handles its own length. Removing M16 changes a game file for no co-op gain; keeping it is one dead hook. Recommended: remove both, but the owner may want to keep M16 for the host's own long name.
6. **Does a co-op player need the save-before-battle rule?** With one city there is no rival's city to protect, but a battle still changes the world. If the rule stays, `MpSaves`'s battle hold stays and slice 4 must not delete it.
7. **`Refusal` and `MapStatus` ordinals** are wire values. `Refusal` will grow dead entries; do not "tidy" them, or an old refusal becomes a wrong one.
8. **The internal renames.** The data-folder rename (`sosgsgmp` → `polis`), the mod folder and the `_Info.txt` name change the same-files code, every path and the migration, so they are not in this plan's slices (slice 11 changes only `_Info.txt`'s text). The Java package rename `sosgsgmp.*` → `polis.*` is already staged in the working tree as this plan was written (see the path note in §2): it is a mechanical, content-free move, but it touches every file the slices touch. Land it first (or after) the split — not interleaved with it — and re-run `compileJava` after rebasing either one.
9. **Test coverage of the co-op-only build.** The loopback tests carry both modes. After the slices, the co-op subset must still cover: start from a save, the host's landing resync, a join while running, leave and drop, a desync resync, a campaign save and a resume. Anything only a separate-cities test covered must be re-expressed or dropped knowingly.
10. **The autopilot.** It is test tooling, but it is what proves co-op in `tools\twopc.py`. Trim it inside each slice, never ahead of the slice that removes the feature, and keep `coop`, `fromsave`, `steps`, `save`, `corrupt`, `ondesync`, `quit`, `join`, `leave`.

---

## 9. Do not touch

- **The engine repository (SOSDET).** No file under it changes. The mod keeps compiling against `SOSDET.jar` (`build.gradle.kts` `engineJar()`, ADR 0007), and the engine keeps both modes and every API listed in §6. Do not "clean up" engine classes, patches or docs.
- **The co-op flows.** Do not rewrite `MpCoopStart`, `MpCoopJoin`, `CoopDrops`, `CoopSave`, `EnginePlay`'s resync/pace/hash paths, `EngineLink.late`/`relays`, or the landing → resync → `Go` sequence. The split removes what surrounds them; their behaviour must stay byte-for-byte, and their tests (`LoopbackSetupTest.aCoop*`, `CoopDropsTest`, `LoopbackLobbyTest`) must pass untouched except where an assertion names a removed mode.
- **The build's patch mechanism.** `mod/patches/*.patch`, `applyPatches`, `compileGamePatches`, `isModClass`, `checkJar` and `modInfo`'s plumbing stay as they are. Slices may **delete** individual patch files and their `docs/hooks.md` rows; they must not change how patches are applied, compiled or shipped (ADR 0010), and must not add a patch for anything a deletion can achieve.
- **`DataLayout`'s folder layout and `layout.txt` version.** Slice 10 only adds a refusal message; the `polis` rename is out of scope.
- **`GameFiles`/`GameFilesReader` and the same-files check**, `SteamworksPort`/`SteamLease` (ADR 0012), the recorder and reports (`sosgsgmp.log`, `sosgsgmp.report`), `LauncherSettings`, and `PlacerCaches`.
- **The game's source and jar.** Nothing under the game folder is copied, patched or committed.
