<div align="center">

<a href="https://stonefletcher.com/open-source#polis"><img src="docs/assets/polis-hero.jpg" width="100%" alt="SoS: Polis — A Lockstep Multiplayer Mod, by Stonefletcher Productions. Gold lettering over the etched frieze from Songs of Syx's own menu."></a>

# SoS: Polis

*A Lockstep Multiplayer Mod*<br>
**One city, tick for tick.** Shared-city co-op for Songs of Syx: two to eight players run one settlement together, and every PC runs the same city.

[![Status: beta](https://img.shields.io/badge/status-beta-d9b76b?style=flat-square&labelColor=0b0906)](#status)
[![Platforms: Windows · Linux · macOS via Steam](https://img.shields.io/badge/platform-windows%20%C2%B7%20linux%20%C2%B7%20macOS%20via%20Steam-a98f57?style=flat-square&labelColor=0b0906)](#what-you-need)
[![License: MIT](https://img.shields.io/badge/license-MIT-d9b76b?style=flat-square&labelColor=0b0906)](LICENSE)
[![Open source](https://img.shields.io/badge/open%20source-GitHub-f4d795?style=flat-square&labelColor=0b0906)](https://github.com/Stonefletcher-Productions-LLC/Polis)
[![Made by Stonefletcher Productions](https://img.shields.io/badge/made%20by-Stonefletcher%20Productions-f4d795?style=flat-square&labelColor=0b0906)](https://stonefletcher.com)

**[Download](https://github.com/Stonefletcher-Productions-LLC/Polis/releases/latest)** · [How it works](#one-city-tick-for-tick) · [What you need](#what-you-need) · [Start a game](#start-a-game) · [The framework](#the-framework) · [Status](#status) · [Guides](#guides)

</div>

> [!NOTE]
> **Beta, and mid-split.** Polis is the Stonefletcher fork of FighterX2500's SOS GSG MP, being cut down to the shared city; that split is in progress in this repository. The engine is already inside the mod: one item, one enable. The [split plan](docs/plan/polis-split.md) lists what still goes.

## One city, tick for tick

<table>
<tr>
<td width="33%" valign="top">

**One settlement, shared**

There is one city. Every player builds it, staffs it and feeds it. Nobody owns a corner of it, and there is no second city to trade with or visit.

</td>
<td width="33%" valign="top">

**Deterministic lockstep**

Every PC runs the whole game. Only your clicks travel, and each one is applied on every PC at the same tick. Nothing is streamed, so the city cannot drift apart through the network.

</td>
<td width="33%" valign="top">

**Your view never waits**

The city is simulated on your own PC, so your camera, panels and building never queue behind the host's upload. The slowest PC sets the pace, and that is the only waiting there is.

</td>
</tr>
</table>

## What you need

| | |
| --- | --- |
| **Game** | Songs of Syx V71, **build 71.44**, through Steam |
| **Mod** | **Polis**, and nothing else. The deterministic engine ships inside it, so there is one item and one enable |
| **Version** | The same Polis build on every PC. The lobby shows a game-files code and refuses a PC whose game or mod files differ |
| **System** | Windows, Linux (the Steam Deck too) or macOS, all through Steam |
| **Players** | Two to eight |

## Start a game

1. **Match your builds.** Subscribe to Polis and enable it in the launcher on every PC, with the same build. A PC with different game or mod files is refused, and the lobby says which files differ.
2. **Host.** Choose **Multiplayer → Create Lobby**, pick **Co-op** in the world row, then start a new city or load a saved co-op campaign. The host places the landing party; nobody else lands one.
3. **Join.** Friends choose **Join**, through Steam or by the host's address, or accept the host's Steam invite anywhere in the main menu.
4. **Play.** In game, **Esc → Multiplayer** holds the invite, the game-files code, the pause, the host's speed and quick save.

<details>
<summary><b>Over Steam, or by a direct address</b></summary>
<br>

**Over Steam.** The players are Steam friends. The host creates a Steam lobby; the others join through Steam, or accept an invite from the main menu. Steam connects the PCs, so nothing is forwarded. On macOS Steam connects only through Valve's relays, so expect a little more delay than between two Windows PCs.

**By address.** The host's TCP port **47510** must be reachable: a forwarded port, or a virtual LAN such as Radmin VPN, Tailscale or ZeroTier. The host picks the direct option in Create Lobby; the others join by that address.

</details>

<details>
<summary><b>Joining a city already running</b></summary>
<br>

A player can ask to join a running city, including one who left or dropped earlier. After the same-files check the host accepts or refuses. On accepting, every PC loads the host's game once — the city pauses for a moment — and play carries on from the same tick with the newcomer in it.

</details>

<details>
<summary><b>Known limits</b></summary>
<br>

- **Speed follows the slowest PC.** The host sets the pace; the fastest PC still runs no faster than the slowest one.
- **A join reloads every PC** for a moment, then play resumes.
- **Other mods are untested.** They are allowed when every player has them, but Polis is built and tested against vanilla V71 only.

</details>

## The framework

Polis is not only a mod. It is **our deterministic engine plus the multiplayer layer, merged into one jar at build time**: the engine's classes and its patched game files ship inside the mod, so a release pins the two together and a player cannot end up with a mod from one build and an engine from another.

| Layer | What it does |
| --- | --- |
| **Engine** | The deterministic simulation: fixed steps, seeded random streams, commands applied at confirmed steps, and the city and world state hashes. It is developed in its own repository and ships inside Polis. |
| **Multiplayer layer** | The lobby, the network, the pace and the resync. It carries commands, hashes and the campaign, and never simulates anything itself. |
| **Mods** | Built on top of the framework: content and rules that keep every PC deterministic. |

The decision is recorded in [ADR 0017](docs/decisions/0017-single-jar-framework.md). The engine stays open source and usable by other modders: [our SOSDET fork](https://github.com/Stonefletcher-Productions-LLC/Songs-of-Syx-Deterministic-Engine).

## Design

<p align="center">
<img src="docs/assets/polis-icon.jpg" width="160" alt="Polis app icon: a gold crest over the Songs of Syx frieze, with POLIS and the subtitle A Lockstep Multiplayer Mod.">
</p>

The interface uses the game's own gold-on-black menu language: the etched frieze behind, thin gold rules, serif capitals, and the game's own widgets. The connection flow keeps the vanilla lobby the game already draws, with a short explanation of lockstep and of how this differs from other multiplayer mods on the screens themselves.

## Status

| What | State |
| --- | --- |
| Co-op lobby, one shared city, campaign saves, resume | In |
| Joining a city already running; leave and drop | In |
| Deterministic engine inside the mod, one jar, one item | In |
| Co-op-only split (separate cities, diplomacy, sieges, viewing removed) | Landing; see the [split plan](docs/plan/polis-split.md) |
| Steam Workshop item | At the first public release |
| Two-PC playtests of this build | Pending |

## Guides

| Guide | |
| --- | --- |
| [Polis brand sheet](docs/brand/polis.md) | Name, tagline, palette, voice |
| [The split plan](docs/plan/polis-split.md) | How this fork becomes co-op only |
| [ADR 0013: Co-op, one shared city](docs/decisions/0013-coop-shared-city.md) | Why one city, and how a session runs it |
| [ADR 0017: One jar](docs/decisions/0017-single-jar-framework.md) | The engine inside the mod, and the conflict check |
| [Build setup](docs/plan/build-setup.md) | Toolchain, environment and the baseline build |
| [Workshop release](docs/workshop/UPLOAD.md) | The item, the upload and how to verify it |
| [Our SOSDET fork](https://github.com/Stonefletcher-Productions-LLC/Songs-of-Syx-Deterministic-Engine) | The engine Polis builds and ships against |

## Credits

Polis is a fork of **[SOS GSG MP](https://github.com/FighterX2500/SOSGSGMP) by FighterX2500**, who built the multiplayer mod this one is cut down from. Our thanks to him for the original work and for making it available to build on.

The simulation runs through **SOSDET**, the deterministic engine by FighterX2500, which we fork to carry the co-op work upstream does not have (the shared-city hash and the co-op pacing). The co-op approach follows **Tim Robinson's Syx Multiplayer**, itself a port of **RimWorld Multiplayer**.

Our own code is under the **MIT licence** ([LICENSE](LICENSE)) — the whole mod is open source, including this repository. The game's source lines in `mod/patches/` remain the game developer's. Songs of Syx is by **Gamatron AB**; its sources are used under the game's modding licence. Polis is an unofficial mod, not affiliated with Gamatron AB, and is free.

<div align="center">
<br>

[stonefletcher.com](https://stonefletcher.com) · [GitHub](https://github.com/Stonefletcher-Productions-LLC) · [itch.io](https://stonefletcher-productions.itch.io/)

</div>
