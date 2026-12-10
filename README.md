<div align="center">

<a href="https://stonefletcher.com/open-source#polis"><img src="docs/assets/polis-hero.jpg" width="100%" alt="SoS: Polis — A Lockstep Multiplayer Mod, by Stonefletcher Productions. Gold lettering over the etched frieze from Songs of Syx's own menu."></a>

# SoS: Polis

*A Lockstep Multiplayer Mod*<br>
**One city, tick for tick.** Play Songs of Syx with friends: two to eight players run one settlement together, and everyone sees the same city.

[![Status: beta](https://img.shields.io/badge/status-beta-d9b76b?style=flat-square&labelColor=0b0906)](#known-limits)
[![Songs of Syx: V71, build 71.44](https://img.shields.io/badge/songs%20of%20syx-V71%20%C2%B7%2071.44-a98f57?style=flat-square&labelColor=0b0906)](#what-you-need)
[![Players: 2 to 8](https://img.shields.io/badge/players-2%20to%208-d9b76b?style=flat-square&labelColor=0b0906)](#start-a-game)
[![Platforms: Windows, Linux, macOS](https://img.shields.io/badge/platform-windows%20%C2%B7%20linux%20%C2%B7%20macOS-a98f57?style=flat-square&labelColor=0b0906)](#what-you-need)

[![License: MIT](https://img.shields.io/badge/license-MIT-d9b76b?style=flat-square&labelColor=0b0906)](LICENSE)
[![Open source on GitHub](https://img.shields.io/badge/open%20source-GitHub-f4d795?style=flat-square&labelColor=0b0906)](https://github.com/Stonefletcher-Productions-LLC/Polis)
[![One item, one jar](https://img.shields.io/badge/one%20item-one%20jar-f4d795?style=flat-square&labelColor=0b0906)](#install)
[![Made by Stonefletcher Productions](https://img.shields.io/badge/made%20by-Stonefletcher%20Productions-f4d795?style=flat-square&labelColor=0b0906)](https://stonefletcher.com)

**[Install](#install)** · [What you need](#what-you-need) · [Start a game](#start-a-game) · [Playing together](#playing-together) · [Known limits](#known-limits) · [Help](#help)

</div>

> [!NOTE]
> **Beta.** Expect bugs, and please send your logs when something goes wrong. Friends only, for now: there is no anti-cheat and no ranks, just a shared city.

## The idea

Songs of Syx is a game about running one settlement and watching it grow. Polis lets you do that with friends, in the same city, at the same time.

There is no visiting, no trading between player cities and no second city to manage. You and your friends get one settlement, one treasury, one work queue and one army, and every one of you can touch all of it. Someone plans the housing while someone else digs the mine; a third keeps an eye on the food and a fourth takes the army out.

The important part is what you see. The city in your window is the city, running on your own PC, not a picture sent from the host. Doors open when you click them, and the camera never lags behind your mouse. A slow connection makes the game slower for everyone; it never makes your screen wrong.

## One city, shared

<table>
<tr>
<td width="33%" valign="top">

<p><b>One settlement, shared</b></p>
<p>There is one city. Everyone builds it, staffs it and feeds it. Nobody owns a corner of it, and there is no second city to trade with or visit.</p>

</td>
<td width="33%" valign="top">

<p><b>The same city on every PC</b></p>
<p>Every player's game runs the whole city, and only your clicks travel between them. You are not watching the host's screen, so the city looks and moves the same for everyone.</p>

</td>
<td width="33%" valign="top">

<p><b>Your view never waits</b></p>
<p>Because the city runs on your own PC, the camera and panels respond at once. The slowest PC sets the game's speed, and that is the only waiting there is.</p>

</td>
</tr>
</table>

## How it works

Polis uses **deterministic lockstep**. It is the same trick the old RTS games used, and it is the reason the city stays honest.

Every PC starts from the same save and simulates the same steps, with the same random numbers. Your click becomes a small command with a step number on it. The host confirms the step, and every PC applies the command at that step, in the same order. Only the commands travel between PCs: a few bytes per click, never the city itself. Two PCs that saw the same commands at the same steps end up with the same city, so there is nothing to keep in sync.

Once every 30 steps, each PC takes a fingerprint of the city and the world and compares it with the others. If they match, play carries on. If they do not, play stops for a moment and the window names the part that differs, so the host can send their game to everyone and you all carry on from the same city again.

<details>
<summary><b>What that means at the table</b></summary>
<br>

- **No host screen.** Nobody is streaming a picture of their game. A player with a slow PC slows the clock down for everyone; they do not get a blurry city.
- **Your camera is yours.** Open a panel, pan across the map, read a tooltip: the game does not wait for the network to answer.
- **Clicks are shared, the mouse is not.** You cannot see another player's cursor. If you both try to place a room on the same tile, one of you gets it and the other is told the tile is taken.
- **A mismatch is caught early.** A desync is reported with the part of the game that differs, instead of quietly letting two cities drift apart.
- **Speed is the only common cost.** More players and a bigger late-game city mean a lower comfortable speed; that is the price of everyone running the whole game.

</details>

## What you need

| | |
| --- | --- |
| **Game** | Songs of Syx V71, **build 71.44**, on Steam |
| **Mod** | **Polis** — one item, one entry in the launcher. Everything it needs is inside it |
| **Version** | The same Polis build on every PC. The lobby shows a shared file code and refuses a PC that differs |
| **System** | Windows, Linux (Steam Deck too) or macOS, through Steam |
| **Players** | Two to eight, in one shared city |
| **Connection** | Steam, or a direct address with TCP port **47510** open |

## Install

1. **Subscribe** to Polis on the Steam Workshop, or unzip the [latest release](https://github.com/Stonefletcher-Productions-LLC/Polis/releases/latest) into the game's `mods` folder.
2. **Enable it** in the Songs of Syx launcher's mod list. Polis is one entry; the deterministic engine it runs on is inside the same item, so there is nothing else to enable and no second item to find.
3. **Match builds.** Every player runs the same Polis build. The lobby shows a game-files code and refuses a PC whose game, mods or Polis build differ, so a mismatch is caught before the city starts rather than in the middle of a campaign.

<details>
<summary><b>Steam Deck, Linux and macOS</b></summary>
<br>

Polis runs wherever Songs of Syx runs. On the Steam Deck, subscribe and enable it in the launcher as on a desktop, then join over Steam.

On macOS the game runs under Rosetta on Apple Silicon, and Steam falls back to Valve's relays instead of direct connections. That works, but expect a little more delay than between two Windows PCs. A direct address over a virtual LAN is often quicker.

</details>

<details>
<summary><b>Other mods</b></summary>
<br>

Polis is built and tested against plain V71. Other mods are allowed when every player has the same ones and the same versions, but they are untested: a mod that changes the simulation, the map or the game's random numbers can cause crashes or desyncs. If a session misbehaves, try it again with only Polis enabled before reporting it.

</details>

## Start a game

1. **Host.** In the main menu choose **Multiplayer → create lobby**, then **host a game on Steam** (or **host a game (direct IP)**) and start a new city, or choose **start from a save**.
2. **Invite.** Friends choose **Join** and pick Steam or the host's address. A Steam invite works anywhere in the main menu.
3. **Play.** In game, **Esc → Multiplayer** shows the players, the invite, the pause and quick save.

<details>
<summary><b>Over Steam, or by a direct address</b></summary>
<br>

**Over Steam.** You are Steam friends. The host opens a Steam lobby; the others join through Steam or accept an invite. Steam connects the PCs, so there is no port to forward. On macOS Steam uses Valve's relays, so expect a little more delay than between two Windows PCs.

**By address.** The host's TCP port **47510** must be reachable: open a port on the router, or use a virtual LAN such as Radmin VPN, Tailscale or ZeroTier. The host picks the direct option in create lobby; the others join by that address.

</details>

<details>
<summary><b>Joining a city that is already running</b></summary>
<br>

You can ask to join at any time, including coming back after a drop. The host accepts or refuses; every PC then loads the host's city once, which pauses the game for a moment, and play carries on with you in it.

</details>

## Playing together

**The clock.** The host sets the speed, and the slowest PC caps it for everyone. A menu, a panel or a popup never pauses the game; only the shared pause does, and any player can call it.

**The city.** Every player has the same powers: place and cancel rooms, plan work, set storage, trade, recruit, and give the army its orders. There are no turns and no waiting for the host to hand over control.

**Battles.** Field battles and assaults run on every PC, tick for tick, with the same units in the same places. If a battle desyncs, it is reported like any other; a desync inside a battle cannot yet be repaired with a resync, so the safest move is to reload the campaign's last save.

**Saving and resuming.** The host's **Save Campaign** writes the campaign for every player, and the host autosaves as well. **Load Saved Lobby** lists a co-op campaign's saves: host one to resume, and anyone can join, whether or not they played it before. Saves are tied to the build that wrote them, so finish a campaign on the version it started with.

**Coming and going.** A player who leaves or drops out does not stop the city: the others play on, and the absent player's city carries on without them. When they come back, the host accepts them and everyone loads the host's city once. There is no AI taking over for an absent player.

**The host.** The host runs the lobby and confirms the steps. There is no host migration: if the host leaves, the campaign saves on every PC and the session ends, and one of you hosts it again from that save.

## Known limits

- **Beta.** Three players have played a full session over Steam. Expect bugs, and please send logs.
- **Co-op only.** One shared city. The separate-city game of SoS GSG MP, with diplomacy, trade and war between players, is not in this mod.
- **Speed follows the slowest PC.** The host sets the pace; the fastest PC still runs no faster than the slowest one.
- **A join reloads every PC** for a moment.
- **No host migration.** The host must stay; if they leave, the session ends at the last save.
- **No anti-cheat.** Every PC runs the game, so play with friends you trust.
- **A desync inside a battle** cannot be resynced yet.
- **Other mods are untested.** They work when every player has the same ones, but Polis is built and tested against plain V71 only.
- **Saves are tied to a build.** Keep every PC on the same version of Polis and finish a campaign on the build it started with.

## If something goes wrong

| What you see | What it means |
| --- | --- |
| **The lobby refuses a friend** | The game, the mod or another mod differs. The lobby names what differs; make the builds match. |
| **A window says the city no longer matches** | A desync. It names the part that differs. The host sends their game to everyone and play carries on from there. |
| **A friend cannot reach the host by address** | TCP port **47510** is not open, or a firewall is blocking it. Try Steam, a virtual LAN, or open the port. |
| **The game runs slowly with friends** | The slowest PC is setting the pace, and a very large late-game city is heavy. Lower the speed; the clock does not go faster than the slowest PC can simulate. |
| **A battle desyncs** | Reload the campaign's last save and fight it again; battles cannot be resynced in place yet. |
| **The game crashed** | Send the logs below. They are the fastest way to a fix. |

## Help

Every PC writes a log of each session. If something goes wrong, close the game and send the newest folder in:

| System | Folder |
| --- | --- |
| **Windows** | `%APPDATA%\songsofsyx\polis\logs` |
| **Linux** | `~/.local/share/songsofsyx/polis/logs` |
| **macOS** | `~/Library/Application Support/songsofsyx/polis/logs` |

The game's own crash files sit in `%APPDATA%\songsofsyx\logs` on Windows, and in the matching folder on Linux and macOS. An install upgraded from SOS GSG MP keeps its older logs in `sosgsgmp` until the main menu moves them; send whichever folder exists.

Say roughly what happened and when, and include the other players' logs if you can. Reports are welcome on the Workshop page or at [github.com/Stonefletcher-Productions-LLC/Polis/issues](https://github.com/Stonefletcher-Productions-LLC/Polis/issues).

## For modders

Polis is open source under the **MIT licence**, and it is one repository: the mod, the multiplayer layer and the deterministic engine that ships inside it, as a Gradle subproject under [`engine/`](engine/). One Gradle wrapper builds both: the engine's jar is assembled first and merged into the one shipped jar, and the build fails if either side brings a class the other already replaces, so the engine and the mod can never drift into a broken pair.

- **Mod and engine:** https://github.com/Stonefletcher-Productions-LLC/Polis
- **Where to start:** [build setup](docs/plan/build-setup.md) · [architecture](docs/architecture.md) · [one jar: ADR 0017](docs/decisions/0017-single-jar-framework.md) · [one repository: ADR 0018](docs/decisions/0018-polis-is-one-repository.md)
- **The co-op game:** [ADR 0013](docs/decisions/0013-coop-shared-city.md) · [hooks into game code](docs/hooks.md) · [spec](docs/spec.md)

The engine is a general deterministic engine; mods for multiplayer are built on top of Polis, and the shared-city game is the first of them. The game's own source lines in the patches remain Gamatron AB's, used under the game's modding licence.

## Credits

Polis is a fork of **[SoS GSG MP](https://github.com/FighterX2500/SOSGSGMP) by FighterX2500**, who built the multiplayer mod this one is cut down from, and who wrote **[SOSDET](https://github.com/FighterX2500/Songs-of-Syx-Deterministic-Engine)**, the deterministic engine Polis forks and ships. Our thanks to him for the original work and for making it available to build on.

The co-op approach follows **Tim Robinson's [Syx Multiplayer](https://github.com/timjrobinson/songs-of-syx-multiplayer)**, itself a port of **RimWorld Multiplayer** by Zetrith and contributors. The lockstep design, the command window and the desync reporting all come from that lineage.

Songs of Syx is by **Gamatron AB**. Polis is made with the developer's permission, is free, and must not be sold. Our own code is under the **MIT licence** ([LICENSE](LICENSE), with the scope and the game's rights in [NOTICE](NOTICE.md)), with FighterX2500's copyright notice kept. The game's source lines in the patches remain the game developer's.

Polis is an unofficial mod, not affiliated with Gamatron AB.

<div align="center">
<br>

[stonefletcher.com](https://stonefletcher.com) · [GitHub](https://github.com/Stonefletcher-Productions-LLC) · [itch.io](https://stonefletcher-productions.itch.io/)

</div>
