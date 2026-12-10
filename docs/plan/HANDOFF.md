# Handoff: where things stand

Updated 2026-12-10: after the co-op-only split and the 71.94 port. This file is the one place for the project's status: what works, what's next, known issues, how to test, and the milestones (section 8). The rules are in `docs/spec.md`, the design in `docs/architecture.md` and the ADRs. Finished plans, spikes and batch notes are in `docs/archive/`: history, not kept up to date.

## 1. Read first

1. This repository's `CLAUDE.md` and `AGENTS.md`: the workflow and the coding rules.
2. `docs/spec.md` for the section you work on, and `docs/architecture.md`.
3. For engine work: the engine's own `CLAUDE.md`, `AGENTS.md`, `.claude/rules/determinism.md` and `docs/architecture.md`.

## 2. Where things stand

**Repository:** one project, `Stonefletcher-Productions-LLC/Polis`: the mod at the root, the deterministic engine as the `engine/` subproject ([ADR 0018](../decisions/0018-polis-is-one-repository.md)). The build ships both in one jar ([ADR 0017](../decisions/0017-single-jar-framework.md)). The game is `<game>`, found through `SOS_GAME_DIR`: V71 build 71.94 for this build. [Build setup](build-setup.md#1-game) identifies the matching Steam source archive.

**Versions:** network protocol 45 (`Protocol.VERSION`), campaign record format 9 (`CampaignRecord.FORMAT`), data layout 3 (`DataLayout.VERSION`).

**Initial 71.94 port verification.** Temurin JDK 21.0.13.1 compiled the mod and engine against the pinned Steam jar and the version-matched source archive. `gradlew.bat compileJava compileTestJava --console=plain`, `gradlew.bat test --console=plain` and `gradlew.bat clean build --console=plain` passed. The clean build ran 364 mod and 519 engine tests, with zero failures or skips. `build/mod/Polis/V71/script/Polis.jar` has 2,170 classes, includes both packages and has no duplicate entry paths. Both manifest commit fields name `bd8f88d`.

**71.94 determinism.** `python rig/suite.py --short` passed again after the clean build. Three local copies matched through 3,000 steps in field-short (11 golden hashes) and 6,000 in assault-short (21 golden hashes, including step 300). Ownworld-short matched through 6,000 steps, including the world resync. The full suite exited 1. Field, assault and mapbattle require matching recordings because the long references use AI format 4 and the engine uses 8. Full ownworld could not start because the Mogus save was unavailable.

**Packaged loopback smoke.** Using `tools/twopc.py --here --coop` with the built package, two local instances opened River Kings (2,739 people), took campaign save 1 at the same world step (391), and matched their step-600 hash. A second run resumed that save, corrupted the joiner at step 350, reported the split at step 360, held both instances at 397 and matched the hash at step 600 after resync. Both runs exited 0 and each checked one common hash. The save section was present in both campaign files and had no queued inputs.

**Eight-player cap.** The lobby selector, Steam capacity, running-game admission and wire rosters cap Polis at eight players including the host. Protocol 44 refuses builds using protocol 43. Existing campaign records still load in format 8 and resume with the roster of the new lobby. The fast compile, test run and clean build passed with 368 mod and 519 engine tests and zero failures or skips. Loopback admitted seven guests with the host, then refused the ninth player. The in-game selector uses the same limits.

**Published pre-port beta verification, 2026-12-10.** The [beta ZIP and standalone jar](https://github.com/Stonefletcher-Productions-LLC/Polis/releases/tag/v1.0.0-beta.1) contain the same `Polis.jar` (SHA-256 `9d3af2e67cb1508e62bc7dd59a085d72ba6f3b6fd38ff9dc7775e3ec539fbee4`). All 2,162 class files matched the local build. Both Java suites passed. Two-PC acceptance of this release, including guest panel response, is still open.

**What the mod is:** co-op only, one shared city ([ADR 0016](../decisions/0016-polis-is-coop-only.md)). Two to eight players, including the host, run one settlement together on one world; every PC runs the same city and world in lockstep, and only the players' clicks travel between them.

**What works, end to end:**
- The lobby, its same-files check and the game-files code; direct IP and Steam P2P.
- The map step, the host's faction pick, titles, and the host's vote for a new world.
- The host's landing, the whole-game resync at step 0, and Go once every PC has loaded it.
- A game from one of the host's game saves, and a campaign resumed from any player's save.
- The shared city and world in lockstep; the shared pause; the speed governor.
- Battles against NPC armies and sieges of the shared capital, run by every PC; the sally out and vanilla's Attack.
- Joining a running game, leaving, and dropping a silent, slow or desyncing PC; the city plays on.
- Campaign saves and autosaves; the desync window with whole-game Resync and Save and exit.
- Chat, cursors, loading windows, the playtest log, the recorder, and the reports to the host.

**The co-op-only split (2026-12-10)**, in eleven slices following [`docs/plan/polis-split.md`](polis-split.md): stationing; city viewing; other players as factions (windows, diplomacy, deals, tariffs, depots); battles between players, assaults, the restart vote and allies; own-city disconnects, freeze and hot-join; the living world; the separate-cities resume; pinning the mode and finishing the screens; protocol 43 and the dead messages; campaign record format 8 and the separate-cities refusals; the name, strings and docs. The engine keeps every mode; the mod uses only its co-op mode.

**Removed, and only in `docs/archive`'s history:** deals, treaties, tariffs and trade between players; player-on-player battles and sieges; city viewing; stationing; allies in a battle; the battle restart vote; spectating and elimination; the living world; own-city freeze and hot-join; resume with missing players frozen or removed. A separate-cities campaign can't be played by this build; its files stay on the PC, and a player who wants it back installs the pre-split build.

## 3. Next

1. **Playtests:** a two-PC session on a new city and on one of a game's saves, a join while running, a leave and a drop, a desync's resync, a campaign save and a resume; the owner's checks of the screens' text and layout.
2. **Long tests:** the 2-hour world-and-city check, the 30-minute battle with 2,000 units per side, the 10,000-person city at 1×, and a playtest at a real 300 ms ping (emulated conditions passed: spec §16).
3. **Steam tests:** a full session between a Mac and another PC over Valve's relays; a join through Steam while the game runs.
4. **Owner decisions:** resolve the 0.25× code versus 0.5× spec speed floor and decide whether 71.94 becomes the only supported game version.
5. **Release:** publishing on the Steam Workshop (SOS-18). The [acceptance matrix](acceptance-matrix.md) tracks SOS-19. The Workshop item stays unlisted until the build is final (brand sheet, `docs/workshop/UPLOAD.md` §6a).
6. **Engine cleanup, later:** the engine keeps the API the mod stopped calling (spec §6 of the split plan lists it): own-city mode, city reports, viewing, player-on-player assaults, stationing, local battles, deals and tariffs, `worldResyncSave`. A later engine change may drop them.
7. **Open cards:** SOS-245, the cold Steam invite via `+connect_lobby`, still needs a Steam playtest. The [engine handoff](../../engine/docs/plan/HANDOFF.md) lists engine follow-ups.

## 4. Known issues

- **9 December co-op playtest.** At steps 141450 and 280050 on the pre-split build, the only reported differences were wood and clothing stock tallies. Both resyncs completed. During the same session two host frames took 12.455 s and 10.380 s while the guest waited 11.8 s and 10.0 s. The logs have no timestamps for a guest click and the corresponding panel opening. No spontaneous stock mismatch or 10–12 s frame appeared in the short local runs. The forced loopback resync did produce 9.24 and 9.37 s frames while loading and a 10.2 s host hold at step 397. Capture both recorder streams at the first spontaneous mismatch, including faction, resource and before/after values, and the last commands and transfers. For stalls add host step, save, load, render and GC timing and the guest hold reason. Timestamp guest pan, panel-open and shared-order input and effects separately. The release checklist is in [Workshop verification](../workshop/UPLOAD.md#6-verify-with-two-pcs).
- **The sally's battle is generated inside the step:** about 11.7 s on the host that every PC waits for (batch 8's B8F; no card).
- **Steam:** an `Assert( !IsLocked() )` dump now and then on the host as a PC joins (18 between 2026-11-16 and 2026-11-22); nothing seen breaks.
- **High speeds:** SOS-90 keeps the lockstep windows at half a second of real time at every speed. Two PCs over Radmin held 25x at 400 steps/s, with about 1,000 steps/s to spare, in the runs of 2026-10-31. 250×, and 25× in a late-game city, run only as fast as the slowest PC.
- **One desync with no cause found:** step 133,230 of the L2 run, in the NPC stocks section; the run's resync cleared it at once. A desync report now names each NPC's stocks, so the next one names the NPC and the value.
- **SOS-244:** chat log progress now lives with the session log. `ChatTest` verifies that rebuilding the game logger gives each notice one log entry and keeps private chat text out.
- **City-to-world inputs at a save:** the co-op save now carries queued inputs in both pending reports and the city’s unstamped queue. The first world report after load applies them in order. `PendingInputsTest` verifies the round-trip, excludes already applied inputs and checks the live queue stays intact. A campaign save and a battle return with a real in-flight transfer still need an in-game check.
- **A join during an assault** waits for the assault to end; not measured yet in a large city (spec §16).
- **Engine open items:** see the [engine handoff](../../engine/docs/plan/HANDOFF.md).

## 5. Playtesting with logs

Every PC writes its own log of each multiplayer session, with no setup:
- **Where:** `<appdata>\songsofsyx\polis\logs\<campaign id>\<date>-<time>-<host|join>-<name>.log`; it starts in `logs\` and moves into its campaign's folder once the campaign is known, so a lobby left without a game stays in `logs\`. Each Host or Join also copies the game's crash files of the last week to `logs\crashes\`. It opens at Host, Join, a resume or a Steam join, so the lobby (refusals, players, its start) is in the same file as the game after it; a lobby or setup left without a game closes it.
- **What's in it:** a system line (OS, Java, heap, cores, the game's build, the mods in order); the players and the network; every 600 steps a status line with the step, the game hash, speed, fps, treasury, each peer's step, the heap used, committed and max, and the engine's draws; every goods and money transfer (`transfer step ...` lines); desyncs with the engine's report (the parts that differ and their items, SOSDET 0022); resyncs, battles, saves and loads; what holds a step over a second; draws outside the simulation; the city's day (`city day N: deaths ...; arrivals ...`); and any exception with its stack trace.
- **Lines every PC writes alike** start, after the time, with `= <step>` or, for kinds not yet confirmed equal by a twopc run, `~ <step>` or `~ d<day>`. `python tools\logdiff.py <log A> <log B> [--all]` prints the first key where two PCs' lines differ.
- **The recorder:** `<appdata>\songsofsyx\polis\recorder\<host|join>-<name>.rec`, a memory-mapped ring that survives a crash: network messages (type and size, never their text), every log line, holds, slow frames, speed, loading windows, hashes, every applied command and AI entry, every army decision. A desync, a freeze over 5 s or an error copies it beside the log as `<log name>-<step>-<why>.rec`, and each session's end as `<log name>.rec`; the newest copies in the logs are kept. Each campaign save gets one too, `campaigns\<campaign id>-<number>.rec`, for its newest 20 saves. `python tools\recorder.py <file> [--from STEP] [--to STEP] [--kind K]` prints it.
- **On the host:** each joining PC's saves are in `reports\<campaign id>\<slot>-<name>\`, and everything else it sends in `logs\<campaign id>\<slot>-<name>\`: its logs, records, crash files, its recorder stream, one per session named after its log (`<log name>.stream`, the entries only that PC has, a 32 MB ring of two files; `recorder.py` reads it), its incident copies and this game's JVM `hs_err_pid*.log` files, redacted. A joining PC's logs reach the host within a second. At a clean end (the save that ends the session, a player's leave) a joining PC sends everything still waiting at once. A session whose game died is sent at the next join.
- **Comparing PCs:** the status lines' hashes are at the same steps on every PC, so two logs side by side show where a desync began; `logdiff.py` does it line by line.

After a session:
- **This PC plus the laptop:** `python tools\collect.py --remote user@address` zips both PCs' logs and crash files from the last 24 hours. Add `--remote-appdata C:\SOSTest\inst\2` for a `twopc.py` run.
- **A friend:** they close the game and run `send-logs.cmd` from the playtest zip, which puts a zip of their logs and crash files on their Desktop. Run `python tools\collect.py` here for this PC's half.
- **Write down** roughly when something happened, and what each player did just before.

## 6. Tests

- **Build:** `gradlew.bat build` at the root builds the engine and the mod and runs both test sets; `gradlew.bat installMod` installs the mod for manual testing (the jar carries the engine).
- **Two PCs, mod:** `tools\twopc.py`, with `SOSGSGMP_REMOTE=user@address` and `SOSGSGMP_HOST_ADDRESS=26.x.x.x`. Options: `--steps N`, `--speed X`, `--seed N`, `--corrupt STEP --on-desync resync|exit`, `--net steam`, `--save STEP`, `--resume` (keeps both data folders from the last run) and `--window WxH`. Each instance gets its own player key.
- **Three games on this PC:** `tools\battles3.py` and `tools\raid3.py`; test-only lockstep commands (`morale`, `recruit`, `giveregion`, `givevassal`, `battlemen`, teleports) come from SOS-162. Network conditions: `tools\netbase.py`.
- **Steam on one PC:** App ID 480 with a second Steam account in a Sandboxie box (SOS-242).
- **Engine:** the engine's rig and suite (`engine/rig/suite.py`, see its `rig/README.md`).
- **Rules for runs:** one game run at a time (list `java.exe` on both PCs first); a monitor every minute that flags stalls and crash files; short smoke runs; never rebuild the engine while a rig run is live; afterwards close vanilla's error windows (`util.error.ErrorMessage` processes) on both PCs.

## 7. How to work

- The workflow is in `CLAUDE.md`, the coding rules in `AGENTS.md`.
- **Git:** one branch per piece of work, PRs based on main, never merge a PR or rename a branch with an open PR. Commits end with the `Co-Authored-By` line, PR bodies with the Claude Code line.
- **Secrets:** the keys in the credential vault are never printed; use it as AGENTS.md says.
- **Shell:** never `cmd /c` from Git Bash; Gradle goes through PowerShell; Python edit scripts go in files written with the Write tool; keep each file's line endings, and compare `git diff --stat` with `--ignore-cr-at-eol` before committing.
- **Game files:** never commit, copy or shade the game's folder, source or jar, and never patch `SongsOfSyx.jar`. Patched classes shipped inside the mods are fine (the developer allowed it).

## 8. Milestones

What was built and when, and where v1 stands. Section numbers in these tables are the spec's. The batches before 2026-12-09 built the separate-cities game; they are history in `docs/archive/`, and their features are not in this build.

### Done so far

| Date | Milestone | Cards |
| --- | --- | --- |
| 2026-10-20 to 2026-11-01 | The deterministic engine, the lobby and setup, the network and Steam, the world and cities in lockstep, battles, sieges, city viewing, stationing, alliances, diplomacy, trade, saves, disconnects, the living world, hot-join and freeze. The separate-cities game, removed on 2026-12-10. | SOS-2 to SOS-190; `docs/archive` |
| 2026-11-01 to 2026-11-29 | Playtest fixes, reports and the recorder, the data folders, same game files, Linux and macOS, the single-jar framework, the one-repository move. | SOS-133 to SOS-248, PR #118, ADR 0017, ADR 0018 |
| 2026-12-09 | Co-op, one shared city: the co-op setup, the host's landing resync, from a save, leaving and joining a running game. | ADR 0013, ADR 0014, ADR 0015 |
| 2026-12-10 | **Polis is co-op only:** slices 1 to 11 of the split; protocol 43; campaign record format 8; the name and the docs. | ADR 0016; `docs/plan/polis-split.md` |

### Where each v1 feature stands (2026-12-10)

| Feature (section 2) | State | Still to do |
| --- | --- | --- |
| The lockstep game, lobby, setup, network, Steam, saves, desyncs | Built | Left: the 2-hour check, the tests at 300 ms ping, the order delay above 1× (section 16), a full session between a Mac and another PC over Steam |
| One shared city | Built | Left: a two-PC playtest of a new city and of a game's save, and the owner's check of the screens |
| Battles against NPC armies (section 8) | Built | Left: the 30-minute battle with 2,000 units per side, and a playtest of commanding one army from two PCs |
| Sieges of the shared capital (section 9) | Built | Left: a playtest of the sally and of an NPC assault, and how long a join during an assault waits |
| Joining, leaving and dropping (sections 5, 11) | Built | Left: a playtest of a join, a leave and a drop while the city runs, over IP and Steam |
| Chat, notifications, pause (sections 4, 12) | Built | Left: a playtest of the loading windows and the shared pause in a battle |
| Release: performance and distribution (sections 13, 14) | Not done | Left: the 10,000-person city at 1×, publishing on the Steam Workshop (SOS-18) after the [acceptance gates](acceptance-matrix.md) pass |

### Estimate for v1

No date is set: what's left depends on playtests, the long tests and the open items above.
