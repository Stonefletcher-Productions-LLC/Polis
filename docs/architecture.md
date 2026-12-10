# Architecture

Status: describes what is built (2026-12-10, after the co-op-only split). The main choices are in the ADRs in `docs/decisions/`; finished plans and spikes, with their test runs, are in `docs/archive/`. `docs/spec.md` says what the mod must do; where this file, the spec and the code disagree, ask the owner (CLAUDE.md).

## Core rule

Every PC simulates the same game, and only the players' clicks travel between them. The city and the world map are one deterministic lockstep on every PC ([ADR 0013](decisions/0013-coop-shared-city.md)): an action is a command stamped with a step, the host confirms the step, and every PC applies it exactly then. Nothing is streamed and no PC owns a part of the game, so there is no report to wait for and nothing to view.

| State | Model | Simulated by | Crosses the network |
| --- | --- | --- | --- |
| Shared city | Deterministic lockstep | Every PC | Players' commands with their step; the host's AI log; state hashes; the host's whole-game save on a desync or a join |
| World map | Deterministic lockstep ([ADR 0005](decisions/0005-world-lockstep-and-city-world-link.md), [ADR 0013](decisions/0013-coop-shared-city.md)) | Every PC | Commands with their step; the host's AI log; state hashes; the host's whole-game save on a desync or a join |
| Field battle against NPCs | Deterministic lockstep ([ADR 0003](decisions/0003-battle-lockstep.md)) | Every PC | Battle save at start; orders with their step; state hashes; the host's battle state on a desync |
| Siege and assault of the shared capital | Deterministic lockstep: the city itself | Every PC | The city's commands with their step; state hashes |
| Goods, soldiers and money crossing city ↔ world | Transactions with IDs | Every PC (part of the step) | Nothing: each PC computes them, and the city applies its own exactly once |

**Co-op is the only game** ([ADR 0016](decisions/0016-polis-is-coop-only.md)). A lobby founds one city, or starts from one of the host's saves; the world has one human, the host's pick. Every player's slot is only their PC's number (`FactionStep.humanSlotOf` is 0 for all). Only the host picks in the setup and places the landing party; its whole game at step 0 reaches every PC as a resync (`Engine.resyncSave`/`resyncLoad`, `menu.MpCoopStart`) before Go, and a desync's resync is the same whole-game load. From a save ([ADR 0014](decisions/0014-coop-from-a-save.md)): `LobbySettings.fromSave` names it, the host's lobby holds the save (`session.CoopSave`), and at the start `HostedSetup` sends the slot map and the save as a built world's pieces; every PC loads it as it loads a built world, with nobody landing, and then the host's game at step 0 as the same resync. A campaign resumes the same way (`menu.MpCoopSave`). Leaving and joining the running game ([ADR 0015](decisions/0015-coop-leave-and-join.md)): a leaver goes off the roster and the host's pace, and the host drops a PC that is silent, stuck or desyncs again (`session.CoopDrops`); nobody holds. A join is a resync at a step every PC holds at (`Hold.JOIN`, `menu.MpCoopJoin`), loaded by every PC and by the newcomer, which starts an engine session of its own with the host's AI log start and a PC number nobody of the session had; the host gives it its own copy of the AI log from the log's first bytes on (`EngineLink.late`) and relays it only the streams that began after it came.

## Clocks

- **Step:** one step counter for the city and the world, the same on every PC. Everything shared is stamped with a step: commands, orders, pauses, saves.
- **Pace:** a PC runs step N only once every other PC is ready for it, so the slowest PC sets the speed. The host paces by the PCs in the game (`EnginePlay.pace`), and a player who leaves stops holding it.
- **Battle clock:** fixed steps, numbered from deploy (step 0): 1/60 s at an agreed speed of 1x or slower, 1/30 s above 1x and below 2x, 1/16 s from 2x (the engine's `StepClock`, SOS-42). Orders carry the step they apply at. The slowest PC sets the pace. Spec §4 says down to 0.5x; the engine's floor today is 0.25x (`Pacer.MIN_SPEED`, open: `docs/plan/HANDOFF.md`). A PC that can't hold the floor stops the game until it catches up.

## World map

Decided in [ADR 0005](decisions/0005-world-lockstep-and-city-world-link.md); built by the engine (SOSDET stage E).

- Every PC runs the world in lockstep: the same steps, seed and commands, and the host's AI log.
- The world and the city are one game: the world's changes to the city are transactions with IDs that every PC computes; the city applies its own exactly once.
- Every PC hashes the game. At a difference every PC holds at one step and the host chooses Resync or Save and exit (spec §11); a game never resyncs by itself (only test runners choose for the host: `twopc.py --on-desync`).
- Pause and priority pause are commands applied at a step, so everyone stops at the same moment.
- Prompts (a world battle, a declaration of war) never hold the world in multiplayer (spec §4). While a world-battle prompt is open, only that battle's armies wait; with no answer within 30 s, every PC gives the default answer at the same step (SOSDET SOS-45, spec §8).

## Field battles

Decided in [ADR 0003](decisions/0003-battle-lockstep.md): deterministic lockstep, proven on one PC by spike SOS-11 ([report](archive/spikes/determinism.md)). The deterministic part is the engine in `engine/` ([ADR 0004](decisions/0004-engine-split.md)): it owns the step, the random streams, the jobs, the AI log, the hash and save and load at a step. The mod carries the battle save, orders, the AI log and hashes between PCs.

- **Every PC runs every battle.** A battle against an NPC army is simulated on every PC, in the same steps, from the same battle save.
- **Starting the battle.** The PC of the player whose army starts the battle generates the battlefield and sends its battle save to every PC; every PC loads it at the same step and opens it at deployment (spec §8, ADR 0003 second amendment; SOSDET SOS-61, the mod's SOS-62). The battle's end loads the game saved just before it on every PC.
- **Simulation.** Every PC runs the same fixed steps. The other battle worker jobs and path finding run inside the step in a fixed order; nothing runs while paused.
- **AI general.** Only the host runs it, on its own thread. Its orders, settings and artillery targets go into the AI log, stamped 30 steps ahead (0.5 s at 1x), half a second of real time at higher speeds, up to 400 steps; every PC applies them at that step (ADR 0003 amendment, SOS-23).
- **Random numbers.** A simulation stream for the step, and a cosmetic stream for rendering, sound, light and UI. No simulation draw depends on a local setting.
- **Orders.** Players send orders stamped with a future step; the host confirms the step, and every PC applies them exactly then.
- **Pace and speed.** The host sets the speed; the slowest PC caps it (the engine's governor, SOS-42).
- **Commanders.** The engine's commanders table says which PC (or the host's AI) commands each division and each army's artillery, and skips orders from anyone else (SOSDET SOS-15). The mod fills it from the campaign, and decides who may retreat: any player may retreat the army.
- **Desyncs.** Every PC sends a state hash every few steps. On a mismatch the host sends its battle save at the current step and every PC reloads it. Every desync writes a report.
- **Determinism.** Battle code lives in the engine and follows its determinism rules.
- **Cost.** The battle jobs inside the step cost 7–10 ms per step with one game running, against 1.3–1.6 ms in vanilla, where they run on other cores; 1× needs under 16.7 ms, so a 2,000 against 2,000 battle fits on the reference PC with room for about 1.5–2× (spike SOS-11). The owner's step-time rule is in SOSDET's requirements §4.

## Sieges

The shared capital's siege and assault are part of the city the engine simulates on every PC (spec §9). An NPC army's invasion runs vanilla's rules inside the shared city; the world doesn't pause, and every player sees the same assault because every PC runs the same city. The sally out and vanilla's Attack are field battles under "Field battles" above. Player-on-player assaults (`Engine.assault`) are the engine's own mode and are not reached by the mod ([ADR 0006](decisions/0006-lockstep-city-viewing-and-assaults.md), narrowed by [ADR 0016](decisions/0016-polis-is-coop-only.md)).

## Saves, leaving and joining

- **Save barrier:** host announces "save at step T"; every PC runs to exactly T, saves the whole game, and reports a save hash; the host checks them; play resumes. A campaign save is one whole game per PC, and every PC's file holds the shared city.
- **Lost connection** (SOS-177, SOS-178; [reconnect.md](archive/reconnect.md)): the transport (`TcpNode`, `SteamNode`) numbers every message and keeps it until the peer confirms it; a joining PC connects again after a break, and a `Resume` handshake resends what the other side lacks, so nothing is lost or applied twice. Above the nodes a broken connection looks like silence, and play goes on by itself when the PC is heard again.
- **Steam** (SOS-237, SOS-238; [ADR 0012](decisions/0012-steam-once-per-process.md)): the Steam API starts the first time a node needs it and stays up until the game exits; `SteamLease` lends it to one `SteamNode` at a time (a lobby, Join through Steam, or the menus' invite watch, which runs on the main menu and every multiplayer screen but the lobby). A node closes its own sessions and leaves its lobby before it gives Steam back. A `TcpNode` closing says it is done and reads what still comes before it closes its sockets, so the host sees a leaver leave (SOS-243).
- **Host's connection lost** (SOS-179): every other PC stops the whole simulation and shows "Lost the connection to the host: waiting", and connects again by itself when the host is back. Each player can leave from that window.
- **Joining a running game** (SOS-189, SOS-190; [ADR 0015](decisions/0015-coop-leave-and-join.md)): the host accepts, every PC holds at one step, the host's whole game goes to every PC and the newcomer, and every PC loads it. The newcomer's engine starts from that game with the host's AI log start and a PC number nobody had; the host gives it the AI log from its first bytes and relays the streams that began after it came.
- **Leaving and dropping** (SOS-192 to SOS-196, retired; [ADR 0015](decisions/0015-coop-leave-and-join.md)): a leaver goes off the roster and the host's pace, and the city plays on. A PC silent for 5 s, far behind, or desyncing three times is dropped the same way. Nobody is frozen, removed or eliminated.
- **No city viewing** ([ADR 0006](decisions/0006-lockstep-city-viewing-and-assaults.md), narrowed by [ADR 0016](decisions/0016-polis-is-coop-only.md)): there is one city, which every PC runs.

## Network

The connection is a star: a peer sends to the host, which feeds its own engine and relays the bytes unchanged to the other peers. PC numbers are the slots, the host 0. The engine's data travels as streams, one `Stream(kind, pc, offset, step, bytes)` message per piece:

| Stream | Made by | Engine call out | Goes to | Engine call in |
| --- | --- | --- | --- | --- |
| AI log (the general, the host's actions, every peer's orders stamped by the host) | host | `aiLogOut` | every peer | `aiLogIn` |
| Orders and world commands | each peer | `ordersOut` | host | `ordersIn(pc)` |
| State hashes | every PC | `hashOut` | every other PC | `hashIn(pc)` |
| Battle save | the battle's PC | | every PC | |

- **Exactly once.** The engine reads each stream as one byte sequence, so a receiver keeps each stream's length so far and drops bytes it already has; a gap is a protocol error. The steps that changes apply at live inside the engine's bytes. The routing and offsets are plain Java (`EngineLink`), tested without the game.
- **Size and compression.** Pieces of at most 48 KB, under the 64 KB message cap. Each stream a PC makes runs through its own Deflater, flushed after every send (SOS-96). The playtest log's status line carries the rates.
- **Versions.** Every message starts with the protocol version (`Protocol.VERSION`, 43 since the co-op-only split); one of another version decodes as `Unsupported`, so a PC of another version can't join. A Steam lobby also carries the version, so the list names such a host at once.

## Static state

AGENTS.md forbids mutable static state. One approved exception, shared safely across sessions:
- `SteamworksPort`'s `SteamLease`: the Steam API is one per process, so the process keeps one port for its whole life and lends it to one node at a time ([ADR 0012](decisions/0012-steam-once-per-process.md)).

## Screens

Every screen uses the game's own UI parts (spec §1). Conventions for new screens (SOS-80; the owner checks GUI changes in the game, with no tests for pure layout):
- **Leave** goes in the bottom-right corner of every setup panel: add the panel's other buttons as its last row, then call `MpSetupLeave.addBottomRight(panel, buttonsRow, MpSetupLeave.button(...))`. Never inline with other buttons.
- **Initialize World** is host-only and shows only on the last factions screen (Place Capital): `MpFactions.side(back, next)` adds it only when `next` is null. **Customize Faction's** button reads "Pick Location".
- **Player lists** wrap (`GText.setMaxWidth` and `setMultipleLines(true)`, then `adjustWidth()` after each rebuild) and take at most half the screen (`C.HEIGHT() / 2`); size them from the player count, not `LobbySettings.MAX_PLAYERS`. Rows past the cap are cut off; there is no scrolling.
- **Status text boxes** are sized for their longest message plus a spare line (`Font.getHeight(text, width)`), so the panel grows downward instead of the text overlapping the buttons. A new long status message goes into that measure (`MpFactions.statusHeight`).
- **Full-screen prompts** go through `menu.MpPrompt.show(text, buttons...)`, never `fullScreen.activate` directly: vanilla's `IPromtScreen` centres only two buttons and draws five lines of text.
- **The setup's screens** sit in the game's `view.world.generator` package and never call a stage's `set()`, which would run vanilla's one-player stages (see the package-private table in `docs/hooks.md`).

## Code layout

- `mod/` holds the multiplayer layer: networking, lockstep transport (commands, orders, the AI log, hashes, whole-game resync saves), the lobby, the setup, the shared session and its windows. Domain logic here does not import game classes (adapter boundary, AGENTS.md).
- The deterministic engine is the `engine/` subproject ([ADR 0004](decisions/0004-engine-split.md), [ADR 0018](decisions/0018-polis-is-one-repository.md)). The build compiles the mod against the engine's jar, with no pin ([ADR 0007](decisions/0007-mod-compiles-against-engine-jar.md)), and ships both in one jar ([ADR 0017](decisions/0017-single-jar-framework.md)). The lobby compares every PC's game files and mods instead: the game's jar, its `assets/init` data and script jars, and each enabled mod's name, version, data and script jars, SOSDET's and this mod's included (`polis.lobby.GameFiles`, SOS-159; spec §5).
- The playtest log and the recorder (SOS-246 to SOS-248): `polis.log` holds the plain parts (`PlayLog`, `Recorder`, `RecorderStream`, `EventQueue`, `SameLine`, `SessionLog`); the lobby opens them (`menu.MpLobbyLog`) and the sessions carry them into the game, where `menu.MpLog` writes; `polis.net.RecordingNode` records the network; `polis.game.WorldWatch` is the adapter for the game's listeners, news and messages, and `menu.MpEngineRings` reads the engine's rings. A command's recorder entry keeps the applied number in A's low half and the command's first int argument in its high half (`tools/recorder.py` prints it as `arg`), and each 6000 toolArea also writes a log line naming the area tool (`Engine.commandDetail`): session 2's desync reports listed 32 toolArea commands and nothing said which tool. A listener inside the step only fills a preallocated queue. Where the files go is `polis.campaign.DataLayout`'s (layout version 3, 2026-12-10): a session's log moves into its campaign's folder in the logs once the campaign is known, and the recorder's copies are made beside it; the host's `ReportStore` puts a joining PC's saves in the reports and the rest in the logs.
- The game's own code is changed only through small, named hooks. The mod's hooks are listed in `docs/hooks.md` and applied to the game's source alone; no game file is patched by both. They ship as classes in the mod's script jar ([ADR 0010](decisions/0010-mod-hooks-ship-in-script-jar.md)). The engine lists its own.
