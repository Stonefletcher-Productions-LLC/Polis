# 0016: Polis is co-op only

Status: Accepted (Stonefletcher fork, 2026-12-10) · Spec §1, §2, §5 · Supersedes [ADR 0011](0011-allied-army-stationed-at-a-capital.md); narrows [ADR 0006](0006-lockstep-city-viewing-and-assaults.md) to the engine. The co-op design stays [ADR 0013](0013-coop-shared-city.md), [ADR 0014](0014-coop-from-a-save.md) and [ADR 0015](0015-coop-leave-and-join.md).

## Context

- The mod had two games in it: separate city-states, one per player, with diplomacy, trade, war, city viewing and stationing between players; and co-op, one shared city played by everyone ([ADR 0013](0013-coop-shared-city.md)).
- Co-op became the wanted game. Every player plays the same city and world in lockstep, so a second player faction has nothing left to be: no deals, treaties, tariffs, war, player-on-player battles or sieges, no other player's faction window, no city viewing, no stationing, no battle restart vote, no allies, no spectating or elimination.
- The separate-cities game cost most of the split's size: own-city mode in every adapter, city reports and the pace that waited for them, resume with missing players frozen or removed, hot-join by restart, the disconnect choices and the living world. Each of those is a branch through the lobby, the setup, the session, the engine adapter and the screens.
- The owner chose co-op only (2026-12-09/10), in the destructive change planned in [`docs/plan/polis-split.md`](../plan/polis-split.md).

## Decision

- **One game.** The `Multiplayer` menu leads to host or join; a host founds a new city or starts from one of their game's saves; the lobby has no world choice. The setup has one human, the host's pick; only the host picks and lands. Every PC runs the same city and world.
- **What was removed from the mod**, with the code that only it reached: stationing ([ADR 0011](0011-allied-army-stationed-at-a-capital.md)), city viewing, the other players as factions (windows, diplomacy, deals, tariffs, depots), player-on-player battles and assaults, the restart vote and allies, own-city disconnects and freeze/hot-join, the living world, and the separate-cities resume. The engine keeps every mode and every API the mod stopped calling; the mod uses only its co-op mode.
- **What stayed.** The lobby and its same-files check, the map step, the host's faction pick and landing, the co-op resync at the start, the whole-game desync resync, campaign saves and autosaves, chat, cursors, the shared pause, the loading windows, the playtest log and recorder, the reports to the host, and leaving/joining/dropping while playing.
- **The protocol is version 43.** The dead message types are deleted and their numbers left unused; `Start` and `Running` lose their dead fields; the welcome no longer carries a mode, and a campaign on the wire is co-op by definition. A build of the separate-cities version can't join, by design.
- **The campaign record is format 8.** It no longer writes `coop` or the players' `removed`, `eliminated` and `frozen` flags; `fromText` still reads format 7, and refuses a record that isn't a co-op campaign with a named reason. A separate-cities record and its saves are left on the PC, untouched; a player who wants them back installs the pre-split build.
- **Settings.** `LobbySettings` is `(difficulty, maxPlayers, titles, fromSave)`; the mode fields and the `Resume` block are gone. `Campaign` no longer carries `coop` or the removed/frozen/eliminated model.

## Options rejected

- **Keeping the separate-cities game behind a lobby choice.** It is the source of most of the branches and tests, and nobody plays it; the owner wants one game done well.
- **Keeping the dead message types and fields for compatibility.** A separate-cities build can't play a shared-city game anyway: the state hashes cover the city, which its engine doesn't run. The version bump makes the refusal explicit at the lobby rather than a mystery later.
- **Rewriting old records into format 8 at startup.** The store is read on the menu, and a write failure must not hide a save. A record is rewritten as format 8 only when its save is next written, so the upgrade is lazy and lossless for co-op campaigns.

## Consequences

- Everyone must update together: a Polis build of protocol 43 can't join one of 42, and a 42 can't join it.
- A co-op campaign saved by the pre-split build opens and plays; a separate-cities campaign can't be played by this build, and its files stay where they were.
- The engine's own mode switches, city viewing, assaults between players and stationing remain in the engine, unused by the mod; a later engine cleanup may drop them, but the mod's API surface does not need them.
- `docs/spec.md`, `docs/architecture.md` and `docs/hooks.md` describe only the co-op game from this change on.
