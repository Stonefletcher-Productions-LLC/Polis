# Release acceptance matrix (SOS-19)

Evidence is for the 71.94 release candidate. A passing Java suite is evidence for the specific behavior it asserts. End-to-end and timing gates require the indicated scenario. Owner identifies the person or project area responsible for verification.

## Specification §15

### Lobby and setup

| Gate | How to test | Needs | Status and evidence | Owner |
| --- | --- | --- | --- | --- |
| A host can create a lobby with chosen difficulty, player count and titles, and a friend can join it by direct IP and through Steam. | Exercise the host and guest paths in the lobby or map step. Compare the resulting state and refusals. | 2 PCs, 300 ms latency, Steam accounts | Not run — scenario-specific verification pending. | Polis |
| The lobby has no world choice: a shared city is the only game. | Exercise the host and guest paths in the lobby or map step. Compare the resulting state and refusals. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Polis |
| After the host generates the map, every player's terrain matches the host's, for every map size offered. | Exercise the host and guest paths in the lobby or map step. Compare the resulting state and refusals. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| Only the host picks a race, faction, location and titles; every other player sees the roster, status line and Leave and picks nothing. | Exercise the host and guest paths in the lobby or map step. Compare the resulting state and refusals. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Polis |
| With Host-Titles, the one human holds the host's titles, as strong, on every PC; with No titles it holds none. A campaign keeps the choice. | Exercise the host and guest paths in the lobby or map step. Compare the resulting state and refusals. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| Initialize World stays greyed until the host is ready, and a ready host's capital can't be moved. | Exercise the host and guest paths in the lobby or map step. Compare the resulting state and refusals. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| A global event that fires on the city starts on every PC at the same step. | Exercise the host and guest paths in the lobby or map step. Compare the resulting state and refusals. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| The lobby list shows every joined player within 2 seconds of them joining. | Exercise the host and guest paths in the lobby or map step. Compare the resulting state and refusals. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Polis |
| A joining PC with an extra mod, a missing mod, another version of a mod or a changed `assets/init` file is refused, and the refusal names it; two PCs with the same game files and mods join, whatever their languages. | Exercise the host and guest paths in the lobby or map step. Compare the resulting state and refusals. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| A location that breaks the start location rules can't be confirmed, and the reason is shown. | Exercise the host and guest paths in the lobby or map step. Compare the resulting state and refusals. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| The host's vote for a new world sends every player back to the map step only with more than half of all players for it; a tie keeps the world, and the host's race and faction stay. | Exercise the host and guest paths in the lobby or map step. Compare the resulting state and refusals. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| The host's location stays drawn while the mouse is over the side panel or the minimap. | Exercise the host and guest paths in the lobby or map step. Compare the resulting state and refusals. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Polis |
| Every player starts with the same resources and difficulty. | Exercise the host and guest paths in the lobby or map step. Compare the resulting state and refusals. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| Only the host lands, the world has one human, the host's landing reaches every PC as a resync at step 0, and the game starts once every PC has loaded it; the state hashes then stay equal on every PC. | Exercise the host and guest paths in the lobby or map step. Compare the resulting state and refusals. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| In a game from a save, every PC loads the host's save, nobody lands, and the state hashes stay equal on every PC; a campaign's save resumes the same way, with any players. | Run `tools/twopc.py --here --coop --from-save SAVE --save 331`, then run with `--resume`. Check both load-ready events and hashes. | 1 PC | Pass — packaged loopback loaded River Kings and resumed campaign save 1 with matching step-600 hashes. | Polis |
| The host can set the lobby limit from two through eight including the host. An eight-player lobby refuses a ninth player. | Run the lobby settings and loopback admission tests. In game, confirm the host selector has the same endpoints. | 1 PC | Pass for admission and validation in `LoopbackLobbyTest` and `LobbyTest`. The in-game selector was checked in code. | Polis |

### World sync

| Gate | How to test | Needs | Status and evidence | Owner |
| --- | --- | --- | --- | --- |
| An army move ordered by one player appears on every other player's map within 1 second. | Run `tools/twopc.py` and compare hashes or time the requested result in both logs. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Playtest |
| After 2 hours of play, every client's world and city hash matches the host's at every check. | Run `tools/twopc.py` and compare hashes or time the requested result in both logs. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Playtest |
| A deliberately corrupted client game stops every player's game within 2 seconds, with the desync window naming that client; after the host chooses Resync, every game is identical to the host's again within 10 seconds. | Run `tools/twopc.py --corrupt STEP --on-desync resync` and measure to matched hashes from the actual resync choice. | 1 PC for behavior, 2 PCs and 300 ms for timing | Not run at reference conditions — loopback injection at 350 was reported at 360. Both held at 397 and matched after resync. The host logged a 10.2 s hold. | Playtest |
| After the host chooses Save and exit at a desync, every player's game is the host's again, every player's campaign save is written, and the session ends; the save resumes like any campaign save. | Run `tools/twopc.py` and compare hashes or time the requested result in both logs. | 1 PC | Not run — scenario-specific verification pending. | Playtest |

### Pause and speed

| Gate | How to test | Needs | Status and evidence | Owner |
| --- | --- | --- | --- | --- |
| Any player can pause and unpause a normal pause, and every player sees who paused. | Apply the indicated input or load to one peer. Compare both pause state and agreed speed. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Polis |
| Only the host can unpause a priority pause. | Apply the indicated input or load to one peer. Compare both pause state and agreed speed. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| The host can choose only 1×, 5×, 25× or 250×; 0.25× is never offered. | Apply the indicated input or load to one peer. Compare both pause state and agreed speed. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| Debug mode and cheat tools can't be opened in multiplayer. | Apply the indicated input or load to one peer. Compare both pause state and agreed speed. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| When one PC falls behind, game speed drops for everyone, and no city runs ahead of world time. | Apply the indicated input or load to one peer. Compare both pause state and agreed speed. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| While a player has a menu, window, notification popup or prompt open, the city and the world keep running and the game speed doesn't drop. | Apply the indicated input or load to one peer. Compare both pause state and agreed speed. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Polis |
| A slow PC never takes the speed below 0.5×; a PC that can't hold 0.5× stops the game for everyone until it catches up. | Apply the indicated input or load to one peer. Compare both pause state and agreed speed. | 1 PC | Fail — `Pacer.MIN_SPEED` is 0.25x, spec requires 0.5x. | Alex |
| Another player's press of a speed button changes no PC's speed, their buttons show the speed every PC runs at, and the chat shows their request. | Apply the indicated input or load to one peer. Compare both pause state and agreed speed. | 1 PC | Not run — scenario-specific verification pending. | Polis |

### Military

| Gate | How to test | Needs | Status and evidence | Owner |
| --- | --- | --- | --- | --- |
| When the city's army meets an NPC army, every PC runs the battle in lockstep, and the battle's hash matches on every PC. | Run the field or map-battle scenario and compare orders, steps, results and hashes across copies. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Engine |
| A battle with 2,000 units per side runs 30 minutes with every PC's battle state identical to the host's. | Run the field or map-battle scenario and compare orders, steps, results and hashes across copies. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Engine |
| The same battle save, seed and orders give an identical battle state on two runs, compared every step. | Run the recorded field replay and compare every step across copies and each recorded checkpoint. | 1 PC | Pass — three copies matched through step 3,000 and all 11 recorded hashes. | Engine |
| Orders from any player in a battle apply at their step on every PC, and one order given by two players at once applies once. | Run the field or map-battle scenario and compare orders, steps, results and hashes across copies. | 1 PC | Not run — scenario-specific verification pending. | Engine |
| A slow PC in a battle slows it for everyone. | Run the field or map-battle scenario and compare orders, steps, results and hashes across copies. | 1 PC | Not run — scenario-specific verification pending. | Engine |
| The result of a battle applies on every PC at the same step, exactly once; a repeated result changes nothing. | Run the field or map-battle scenario and compare orders, steps, results and hashes across copies. | 1 PC | Not run — scenario-specific verification pending. | Engine |
| After a battle the world resumes as it was when the battle began, and receives what the world sent during it. | Run the field or map-battle scenario and compare orders, steps, results and hashes across copies. | 1 PC | Not run — scenario-specific verification pending. | Engine |
| A forced battle desync is detected within 2 seconds, recovered from the host's battle state within 10 seconds, and writes a report. | Run the field or map-battle scenario and compare orders, steps, results and hashes across copies. | 1 PC for behavior, 2 PCs and 300 ms for timing | Not run — scenario-specific verification pending. | Engine |
| While a world-battle prompt is open, only that battle's armies wait; with no answer within 30 seconds, every PC applies the default answer at the same step. | Run the field or map-battle scenario and compare orders, steps, results and hashes across copies. | 1 PC | Not run — scenario-specific verification pending. | Engine |

### Sieges

| Gate | How to test | Needs | Status and evidence | Owner |
| --- | --- | --- | --- | --- |
| The attacker can't assault before the waiting period for the city's population band ends. | Start an NPC siege in a shared capital. Exercise the indicated attack path or condition and compare both copies. | 1 PC | Not run — scenario-specific verification pending. | Engine |
| The attacker can't assault while any player is in a battle. | Start an NPC siege in a shared capital. Exercise the indicated attack path or condition and compare both copies. | 1 PC | Not run — scenario-specific verification pending. | Engine |
| The besieged city receives no trade from NPCs. | Start an NPC siege in a shared capital. Exercise the indicated attack path or condition and compare both copies. | 1 PC | Not run — scenario-specific verification pending. | Engine |
| Any player can order the sally out against the besiegers at any time during a siege of the capital, and the popup at the siege's start says so; it starts a field battle run on every PC. | Start an NPC siege in a shared capital. Exercise the indicated attack path or condition and compare both copies. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Engine |
| An NPC invasion of the shared capital runs in the city, which every PC simulates, and doesn't pause the world; every player sees the same assault. | Start an NPC siege in a shared capital. Exercise the indicated attack path or condition and compare both copies. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Engine |
| Any player can attack the besiegers before their assault; the world keeps running and stays in sync. | Start an NPC siege in a shared capital. Exercise the indicated attack path or condition and compare both copies. | 1 PC | Not run — scenario-specific verification pending. | Engine |

### Saves and resume

| Gate | How to test | Needs | Status and evidence | Owner |
| --- | --- | --- | --- | --- |
| A host autosave makes every player save at the same world tick; each PC resumes once its own save's state is taken, and the host confirms every save afterwards. A save that ends the session resumes only when all saves are confirmed. | Use the campaign save and resume flow. Compare the save tick, result and loaded hashes on every copy. | 1 PC | Not run for autosave or exit — the packaged manual save was taken at step 391 on both copies and both reported completion. | Polis |
| A campaign save waits while a battle, an assault or a desync window is under way, then every player saves. | Use the campaign save and resume flow. Compare the save tick, result and loaded hashes on every copy. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| A campaign saved under one host can be resumed with a different host. | Use the campaign save and resume flow. Compare the save tick, result and loaded hashes on every copy. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Polis |
| A co-op campaign saved by the pre-split build (record format 7) opens; a record of the separate-cities version is refused with the reason and its files are left on the PC. | Use the campaign save and resume flow. Compare the save tick, result and loaded hashes on every copy. | 1 PC | Not run in game — `CampaignStoreTest` opens a format 7 co-op record and refuses separate cities while preserving the files. | Polis |
| After a session the host has every joining player's playtest log and campaign saves, and a joiner whose game froze or crashed has its log on the host up to its last lines. | Use the campaign save and resume flow. Compare the save tick, result and loaded hashes on every copy. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Polis |
| A campaign saved from the escape menu's Save Campaign resumes. The host's Exit makes every PC save the campaign before the session ends, and that save resumes too. | Use the campaign save and resume flow. Compare the save tick, result and loaded hashes on every copy. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| A new player joins two playing PCs: every PC loads the same game with the newcomer, and every hash matches after it. | Use the campaign save and resume flow. Compare the save tick, result and loaded hashes on every copy. | 2 PCs, 3 game instances | Not run — scenario-specific verification pending. | Polis |
| A refused join changes nothing for the players in the game. | Use the campaign save and resume flow. Compare the save tick, result and loaded hashes on every copy. | 1 PC | Not run — scenario-specific verification pending. | Polis |

### Leaving, dropping and joining

| Gate | How to test | Needs | Status and evidence | Owner |
| --- | --- | --- | --- | --- |
| A joining player's Quit to menu or Exit leaves without saving, and the others play on. | Run the stated join, exit or outage during a shared-city session. Record peer states and messages. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| A player whose PC is silent for 5 seconds is dropped, the chat says so on every PC, and the city plays on. | Run the stated join, exit or outage during a shared-city session. Record peer states and messages. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| A player who falls far behind, or desyncs three times, is dropped instead of holding or resyncing every PC again. | Run the stated join, exit or outage during a shared-city session. Record peer states and messages. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| A dropped player can join the running game again, and plays the same city. | Run the stated join, exit or outage during a shared-city session. Record peer states and messages. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| The host's Quit and Exit save the campaign on every PC and end the session. | Run the stated join, exit or outage during a shared-city session. Record peer states and messages. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| When the host's connection breaks, alone or inside an outage of up to 60 seconds, every player's game connects again by itself and play goes on with nothing lost; meanwhile each player can leave from the lost-host window. | Run the stated join, exit or outage during a shared-city session. Record peer states and messages. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| When the host quits or its game crashes, every player sees a "host disconnected" popup and the whole simulation stops within 2 seconds. | Run the stated join, exit or outage during a shared-city session. Record peer states and messages. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Polis |

### Chat and notifications

| Gate | How to test | Needs | Status and evidence | Owner |
| --- | --- | --- | --- | --- |
| Chat messages reach every player within 2 seconds. | Send the indicated chat or notification, or trigger the UI state, and compare both screens and logs. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Polis |
| Every player sees the same chat lines in the same order. | Send the indicated chat or notification, or trigger the UI state, and compare both screens and logs. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| A message over 200 characters, or with characters the game can't draw, never stops a PC. | Send the indicated chat or notification, or trigger the UI state, and compare both screens and logs. | 1 PC | Pass — `ChatTest` covers cleaning and truncation. | Polis |
| The chat works during a battle and a pause. | Send the indicated chat or notification, or trigger the UI state, and compare both screens and logs. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Polis |
| Notifications for the players involved don't reach other players. | Send the indicated chat or notification, or trigger the UI state, and compare both screens and logs. | 1 PC | Not run — scenario-specific verification pending. | Polis |
| The loading window opens on every PC before a world generation, a world initialization, and a battle's start and end, and closes on every PC once every PC is done; the playtest log of every PC gives each one's times. | Send the indicated chat or notification, or trigger the UI state, and compare both screens and logs. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Polis |
| On the world map every player sees the other players' cursors, with their names, where they point; in the city and in a battle, every other player's cursor there. | Send the indicated chat or notification, or trigger the UI state, and compare both screens and logs. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Polis |

### Performance

| Gate | How to test | Needs | Status and evidence | Owner |
| --- | --- | --- | --- | --- |
| On the reference PC, a city of 10,000 people keeps 1× speed while no battle is running. | Run a 10,000-person city at 1x on reference hardware and log the sustained rate. | 2 PCs, 300 ms latency | Not run — scenario-specific verification pending. | Playtest |

## Additional release gates

| Gate | How to test | Needs | Status and evidence | Owner |
| --- | --- | --- | --- | --- |
| Local build, both test suites and a short multi-copy smoke run (spec §14) | Run the Gradle checks and the short engine suite. Record the commands and results in the handoff. | 1 PC | Pass — Gradle clean build with 368 mod and 519 engine tests for protocol 44. The initial 71.94 port passed three short scenarios and the packaged smoke. See [HANDOFF](HANDOFF.md). | Polis and Engine |
| Reviewed and merged with evidence (spec §15) | Review the change and attach automated and playtest evidence to the pull request. Update the spec for any changed rule. | 1 PC, 2 PCs for playtests | Not run — local task branch. | Alex |
| Battle and city order latency (spec §§13, 16) | Timestamp input and effect for city and battle orders across speeds and pings. Battle target is one second. | 2 PCs, 300 ms latency | Not run — older network emulation did not measure order delay. | Playtest |
| Steam relay session and join-in-progress (handoff §3) | Join an active Windows or Linux host from an Apple Silicon Mac and play a whole session over Valve relays. | 2 PCs, Mac, Steam accounts | Not run. | Playtest |
| Join during a large assault (spec §16) | Request to join during an NPC assault and time the wait through its resolution. | 2 PCs | Not run. | Playtest |
| Reconnect corner cases (spec §16) | Exercise a hung game with live heartbeats, queued traffic in a long outage and a new direct-IP connection. Record recovery and resource use. | 2 PCs | Not run — owner review pending. | Alex |
| Stock desyncs and stalls (handoff §4) | Pair recorder streams by step. Capture faction, stock item and delta, last commands and transfers, host frame phases, GC and save timings, and guest action timestamps. | 2 PCs | Not run on two PCs — local forced resync reproduced a 10.2 s hold around the load. No spontaneous stock mismatch appeared. | Playtest |
| Chat notice logging across reloads (SOS-244) | Recreate the game log for the same session and log a new notice. Verify one copy of each notice and no private text. | 1 PC | Pass — `ChatTest.reopeningGameLogKeepsItsPlaceInSessionChat`. | Polis |
| Campaign save boundary and battle return | Queue a city transfer immediately before a save or battle, resume or return, and compare city and destination totals for one application. | 1 PC | Not run in game with a queued transfer — unit regression passed, and both packaged saves contained a readable empty queue. | Engine |
| Cold Steam invite (SOS-245) | Accept an invite with the game closed and verify the launched game joins the intended lobby. | 2 PCs, Steam accounts | Not run. | Playtest |
| Supported game builds | Decide whether 71.94 is the sole supported release version. | 1 PC | Not run — owner decision pending. | Alex |
| Clean candidate with one jar and build provenance (Workshop preflight) | Build from a clean commit. Inspect _Info.txt, the combined jar, ownership check and Engine-Commit and Mod-Commit manifest entries. | 1 PC | Pass — `checkJar` passed and the combined jar declares `Engine-Commit: 7447765` and `Mod-Commit: fc97922`. See [HANDOFF](HANDOFF.md). | Polis |
| Co-op-only split (Workshop preflight and §6a) | Verify all eleven slices merged and world mode selection is absent. | 1 PC | Pass — all slices merged. Visual check pending. | Polis |
| Final README, Workshop text and open-source attribution (Workshop preflight and §6a) | Read the README and item description for the final version, one repository link and engine credit. | 1 PC | Not run against the live listing — checked-in text updated for 71.94. | Alex |
| Final Workshop preview, title, description and tags (Workshop preflight and §§5, 6a) | Inspect the real square preview and compare the live item page with the checked-in final copy and tags. | 1 PC, Steam accounts | Not run on Steam — local preview file exists. | Alex |
| Workshop owner and required items (Workshop preflight and §5) | Confirm the intended permanent owner controls the item and the required-items list is empty. | 1 PC, Steam accounts | Not run — live item out of scope. | Alex |
| Workshop install and mismatched build refusal (Workshop §6) | Subscribe on both PCs, enable Polis alone, verify startup and intentionally try a different build. | 2 PCs, Steam accounts | Not run. | Playtest |
| Workshop lobby and package identity (Workshop §6) | Join by Steam and by IP. Compare game-files codes, system lines, mod lists, jar timestamps and both manifest commit lines. Check for unsupported-mod warnings. | 2 PCs, Steam accounts | Not run. | Playtest |
| Workshop end-to-end and guest UI (Workshop §§6, 6a) | Play from landing, save, quit, resume and force resync. Timestamp guest pan, panel opening and shared build order. Review text and layout with Alex. | 2 PCs, Steam accounts | Not run. | Alex and Playtest |
| Shared import and export depots (Workshop §6a) | On both PCs open both depots, change a price on one PC and compare the price on both PCs. | 2 PCs, Steam accounts | Not run. | Playtest |
| Unlisted until acceptance (Workshop §6a) | Check visibility 3 in the upload template and the live item. Change to public only after all gates pass. | 1 PC, Steam accounts | Not run on Steam — checked-in template has visibility 3. | Alex |
| Workshop upload and read-back (Workshop §§4, 4a, 5a) | Verify item 3853740725 and visibility 3. Confirm the submitted update returns OK and read back content, preview and UTF-8 text from Steam. | 1 PC, Steam accounts | Not run — distribution out of scope. | Alex |
| Workshop language, legal agreement and release note (Workshop §§5, 8) | Check English, acceptance of any required agreement and the change note for the actual version. | 1 PC, Steam accounts | Not run — live item out of scope. | Alex |
| Workshop rollback (Workshop §7) | Confirm the previous artifact and metadata are available. Verify the reverted download with the same two-PC checks if rollback is needed. | 2 PCs, Steam accounts | Not run — distribution out of scope. | Alex |
| Platform runtime smoke (spec §3) | Launch the 71.94 build, host or join, load the city and save on each supported platform. | 1 PC per platform, Mac, Linux or Steam Deck | Not run across platforms. | Playtest |
