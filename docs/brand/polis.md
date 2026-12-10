# Polis — brand sheet

Working decisions for Polis — the multiplayer framework, and first the shared-city mod. One page, so every surface says the same thing.

## What Polis is

Polis is the framework: a deterministic engine and a multiplayer layer for Songs of Syx. The engine,
**SOSDET**, ships inside the mod — merged at build time — so players get one item, one jar, one
version and one game-files code ([ADR 0017](../decisions/0017-single-jar-framework.md)). Mods for
multiplayer are built on top of Polis later; the shared-city co-op game is the first of them. Both
live in one repository — the engine as the `engine/` subproject ([ADR 0018](../decisions/0018-polis-is-one-repository.md))
— and the engine stays a general engine other mods may build against, under the MIT licence.

## Name

**Polis** — the Greek city-state: the city as a body of citizens, not just walls.
Chosen 2026-12-09. Replaces the working names *Concord* and *One City*.

Availability checked:

- **Songs of Syx Workshop:** no item matches "polis" (0 results, browse search).
- **Steam store:** a game called **POLIS** (app 5026520) and *Ancient Polis* exist, so never use the bare word as a product title. Always carry the `SoS:` prefix.
- GitHub repo name `Polis` under Stonefletcher-Productions-LLC: not yet checked.

## Title forms

| Surface | String |
| --- | --- |
| Product name | `Polis` |
| Full title | `SoS: Polis — A Lockstep Multiplayer Mod` |
| Workshop item title | `SoS: Polis — A Lockstep Multiplayer Mod` |
| GitHub repository | `Polis` |
| Launcher mod name (`_Info.txt`) | `Polis` |
| Engine | `SOSDET` (unchanged; shared by other mods, and shipped inside the mod) |
| Short form in UI | `POLIS` |

The em dash is the house style; a hyphen reads as a range.

## Tagline

Primary: **One city, tick for tick.**

Alternates: *The same city on every PC.* · *Every click, on every PC, at the same tick.*

## One paragraph

> Polis is co-op for Songs of Syx: two to eight players run one settlement together and see
> the same city, tick for tick. It uses deterministic lockstep — every PC simulates the whole
> game and only the players' clicks travel between them, each applied on every PC at the same
> tick. Nothing is streamed, so the city never drifts apart, and a player who falls behind
> catches up from the host rather than waiting for a download.

## The blurb on the connection screen

> **The same city, tick for tick**
> This mod runs on *deterministic lockstep*: every PC simulates the whole settlement and only
> your clicks travel between them, each one applied on every PC at the same tick. Nothing is
> streamed, so the city stays identical everywhere.

## Palette (from the game's own menu)

| Role | Hex |
| --- | --- |
| Gold (headings, rules) | `#d9b76b` |
| Gold, bright (labels, values) | `#f4d795` |
| Gold, dim (secondary text) | `#a98f57` |
| Frieze cream (body on dark panels) | `#e6dcc0` |
| Ink (backgrounds) | `#0b0906` |
| Panel scrim | `rgba(10,9,6,.55)` |

Typeface in docs and mockups: the game's serif family (Georgia/Palatino fallback). No sans
serif in product surfaces; sans is for this document's tables only.

## Voice

- British spelling, lower-case button labels in the game's own style (`host a game`, `join game`).
- "City", "settlement", "tick" — never "server", "lobby instance", "session ID" in player text.
- Say *deterministic lockstep* once, then "tick for tick".

## Workshop item: non-negotiables

- Title: `SoS: Polis — A Lockstep Multiplayer Mod`.
- The description states **open source** early, with links: the mod repository
  `https://github.com/Stonefletcher-Productions-LLC/Polis` and the engine fork
  `https://github.com/Stonefletcher-Productions-LLC/Songs-of-Syx-Deterministic-Engine`.
- A "For modders" section repeats it near the bottom, with the MIT licence, the note that the
  game's own source lines stay Gamatron AB's, and that the project is not affiliated with them.
- **One item.** The engine ships inside the mod: there is no second Workshop item and no required
  item, and the description says so, so nobody goes looking for an engine to enable first.
- Every published build can be traced: the jar's `Engine-Commit` and `Mod-Commit` lines name the
  tagged commits it was built from.
- **The Workshop item stays unlisted until the final version is complete.** Never flip it public
  on a partial build: the co-op split finished, the docs final, a two-PC session passed, the
  depot check done, and the item page final. See `docs/workshop/UPLOAD.md` §6a.

## Internal names (changed 2026-12-10, commit `eccdf80`)

- Mod folder and launcher name: `Polis`; the script jar is `V71\script\Polis.jar`.
- Java package `polis.*`; the old `sosgsgmp.*` package is gone.
- Data folder `%APPDATA%\songsofsyx\polis`, with the old `sosgsgmp` folder moved once at the main
  menu; campaign, record and log paths follow it, and `layout.txt` records the move (version 3).

Display strings and internal names now agree. A fresh same-files code came with the rename, so every
PC must update together.

**Internal names still to change** (all outside the player's sight, after the co-op-only split):

- The test tools' environment variables keep `SOSGSGMP_` names: `SOSGSGMP_REMOTE`,
  `SOSGSGMP_HOST_ADDRESS`, `SOSGSGMP_REMOTE_KEY`, `SOSGSGMP_REMOTE_K`, `SOSGSGMP_AUTOPILOT`,
  `SOSGSGMP_STEAM_NET`, `SOSGSGMP_NETEM`, `SOSGSGMP_LAUNCHER_SETTINGS` (`tools/twopc.py`,
  `tools/collect.py`, the autopilot's script). The mod's own reader for them still answers to the
  old names, so both move in one change.
- `tools/twopc.py` and `tools/collect.py` still look in `sosgsgmp` and `sosgsgmp-logs` for an
  install that hasn't moved its folder yet, as the mod itself does at the main menu.
- The old lobby key path `saves/profile/SOSGSGMP-lobby.properties` stays in the one refusal message
  that tells a player how to get a new key, and in the tools' cleanup; an older install's file is
  still read where it is.

