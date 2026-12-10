# Polis — brand sheet

Working decisions for the shared-city mod. One page, so every surface says the same thing.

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
| Engine | `SOSDET` (unchanged; shared by other mods) |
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
- The engine item is set as a required item of the mod item.
- Every published build can be traced: both items' jars are built from a tagged commit.

## Internal names still to change (later, with a migration)

- Mod folder `SOSGSGMP` → `Polis`
- Java package `sosgsgmp.*` → `polis.*`
- Data folder `%APPDATA%\songsofsyx\sosgsgmp` → `polis`
- Campaign/record/log paths and the workshop item folder name
- Lobby/version strings that print the old name

Display strings can change now; the internal rename needs a one-time move of the data folder and
a fresh same-files code on every PC.
