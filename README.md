<div align="center">

<a href="https://stonefletcher.com"><img src="docs/assets/polis-hero.jpg" width="100%" alt="SoS: Polis — A Lockstep Multiplayer Mod, by Stonefletcher Productions."></a>

# SoS: Polis

*A Lockstep Multiplayer Mod*<br>
**One city, tick for tick.** Shared-city co-op for Songs of Syx: two to eight players run one settlement together.

[![Release](https://img.shields.io/github/v/release/Stonefletcher-Productions-LLC/Polis?label=release&style=flat-square&labelColor=0b0906&color=d9b76b)](https://github.com/Stonefletcher-Productions-LLC/Polis/releases/latest)
[![Platform: Windows, Linux, macOS via Steam](https://img.shields.io/badge/platform-windows%20%C2%B7%20linux%20%C2%B7%20macOS%20via%20Steam-a98f57?style=flat-square&labelColor=0b0906)](#what-you-need)
[![License: MIT](https://img.shields.io/badge/license-MIT-d9b76b?style=flat-square&labelColor=0b0906)](LICENSE)
[![Made by Stonefletcher Productions](https://img.shields.io/badge/made%20by-Stonefletcher%20Productions-f4d795?style=flat-square&labelColor=0b0906)](https://stonefletcher.com)

**[Download](https://github.com/Stonefletcher-Productions-LLC/Polis/releases/latest)** · [How it works](#one-city-tick-for-tick) · [What you need](#what-you-need) · [Start a game](#start-a-game) · [Known limits](#known-limits) · [Guides](#guides)

</div>

> [!NOTE]
> **Beta.** Polis is the Stonefletcher fork of FighterX2500's SOS GSG MP, being split to co-op only; the shared city is the whole product. That split is in progress in this repository, so the current build still carries the older separate-cities mode until it lands. Read the [split plan](docs/plan/polis-split.md) for where it stands.

## One city, tick for tick

<table>
<tr>
<td width="33%" valign="top">

**One settlement, shared**

There is one city. Every player builds it, staffs it and feeds it, and there is no second city to trade with or fight over.

</td>
<td width="33%" valign="top">

**Deterministic lockstep**

Every PC runs the whole game. Only your clicks travel between them, and each click is applied on every PC at the same tick. Nothing is streamed, so the city never drifts apart.

</td>
<td width="33%" valign="top">

**Built for the game itself**

Polis drives the game's own settlement, UI and V71 build. It adds a lobby and a network, not a second simulation.

</td>
</tr>
</table>

## The framework

Polis is more than this one game. It is our framework for Songs of Syx multiplayer: a deterministic engine and a multiplayer layer. The engine, **SOSDET**, is merged into the mod at build time, so a player subscribes and enables one item and both halves are always in step. On that base we build mods for multiplayer later — this co-op game is the first of them.

The engine keeps its own repository and its own licence, and other mods may still build against it; the merge is a packaging step, not a shared source tree ([ADR 0017](docs/decisions/0017-single-jar-framework.md)). What a player sees is one jar, one version and one game-files code.

## What you need

| | |
| --- | --- |
| **Game** | Songs of Syx V71, **build 71.44**, through Steam |
| **Mod** | One mod: **Polis**. The engine ships inside it, so there is nothing else to enable |
| **Versions** | The same build of Polis on every PC. The lobby shows a game-files code and refuses a PC whose game or mod files differ |
| **System** | Windows, Linux (the Steam Deck too) or macOS, all through Steam |
| **Players** | Two to eight |

## Start a game

1. **Match your installs.** Subscribe to Polis and enable it in the launcher on every PC, with the same build. One PC with different game or mod files is refused, and the lobby says which files differ.
2. **Host.** Choose **Multiplayer → Create Lobby**, pick **Co-op** in the world row, then start a new city or load a saved co-op campaign. The host places the landing party; the joining PCs never land one.
3. **Join.** Friends choose **Join**, through Steam or by the host's address, or accept the host's Steam invite anywhere in the main menu.
4. **Play.** In game, **Esc → Multiplayer** holds the invites, the game-files code, the pause, the host's speed and quick save.

<details>
<summary><b>Playing over Steam or a direct address</b></summary>
<br>

**Over Steam.** The players are Steam friends. The host creates a Steam lobby; the others join through Steam, or accept the host's invite from the main menu. Steam connects the PCs, so there is nothing to forward. On macOS, Steam connects only through Valve's relays, so expect a little more delay than between two Windows PCs.

**By address.** The host's TCP port **47510** must be reachable: a forwarded port, or a virtual LAN such as Radmin VPN, Tailscale or ZeroTier, with the host's address on it. The host uses the direct option in Create Lobby; the others join by that address.

</details>

<details>
<summary><b>Joining a game already running</b></summary>
<br>

A player can ask to join a running city, including one who left or dropped earlier. After the same-files check, the host accepts or refuses. On accepting, every PC loads the host's game once, which pauses the city for a moment, and play carries on from the same tick with the newcomer in it.

</details>

<a name="known-limits"></a>

<details>
<summary><b>Known limits</b></summary>
<br>

- **Speed follows the slowest PC.** The host sets the pace, and the fastest PC still runs no faster than the slowest one. A slow PC slows the whole city, not just its own view.
- **A join reloads every PC.** The city pauses for a moment while each PC loads the host's game, then resumes.
- **Other mods are untested.** They are allowed when every player has them, but Polis is built and tested against vanilla V71 only.

</details>

## Guides

| Guide | |
| --- | --- |
| [Polis brand sheet](docs/brand/polis.md) | Title forms, tagline, palette and voice |
| [The split plan](docs/plan/polis-split.md) | How this fork becomes co-op only |
| [ADR 0013: Co-op, one shared city](docs/decisions/0013-coop-shared-city.md) | Why one city, and how the session runs it |
| [ADR 0017: One jar holds the engine and the framework](docs/decisions/0017-single-jar-framework.md) | Why the engine ships inside Polis, and what players and modders each get |
| [Design: connection screens](docs/mockups/sos-connection-a-b.html) | Menu mockups in the game's own style, drawn under the working name Concord ([session wizard and in-game panel](docs/mockups/sos-connection-c-panel.html)) |
| [Workshop release](docs/workshop/UPLOAD.md) | The item, the upload and how to verify it |
| [Our SOSDET fork](https://github.com/Stonefletcher-Productions-LLC/Songs-of-Syx-Deterministic-Engine) | The engine Polis builds and ships inside itself |

## Credits

Polis is a fork of **[SOS GSG MP](https://github.com/FighterX2500/SOSGSGMP) by FighterX2500**, who built the multiplayer mod this one is cut down from. Our thanks to him for the original work and for making it available to build on.

The simulation runs through **SOSDET**, the deterministic engine by FighterX2500, shipped inside Polis. We fork it to carry the co-op work upstream does not have (the shared-city hash and the co-op pacing): [our SOSDET fork](https://github.com/Stonefletcher-Productions-LLC/Songs-of-Syx-Deterministic-Engine). The co-op approach follows **Tim Robinson's Syx Multiplayer**, itself a port of **RimWorld Multiplayer**.

Our own code is under the **MIT licence** ([LICENSE](LICENSE)). The game's source lines in `mod/patches/` remain the game developer's. Songs of Syx is by **Gamatron AB**; its sources are used under the game's modding licence. Polis is an unofficial mod, not affiliated with Gamatron AB, and is free.

<div align="center">
<br>

[stonefletcher.com](https://stonefletcher.com) · [GitHub](https://github.com/Stonefletcher-Productions-LLC) · [itch.io](https://stonefletcher-productions.itch.io/)

</div>
