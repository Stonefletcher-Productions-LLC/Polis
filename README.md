<div align="center">

<a href="https://stonefletcher.com/open-source#polis"><img src="docs/assets/polis-hero.jpg" width="100%" alt="SoS: Polis — A Lockstep Multiplayer Mod, by Stonefletcher Productions. Gold lettering over the etched frieze from Songs of Syx's own menu."></a>

# SoS: Polis

*A Lockstep Multiplayer Mod*<br>
**One city, tick for tick.** Play Songs of Syx with friends: two to eight players run one settlement together, and everyone sees the same city.

[![Status: beta](https://img.shields.io/badge/status-beta-d9b76b?style=flat-square&labelColor=0b0906)](#known-limits)
[![Platforms: Windows · Linux · macOS via Steam](https://img.shields.io/badge/platform-windows%20%C2%B7%20linux%20%C2%B7%20macOS%20via%20Steam-a98f57?style=flat-square&labelColor=0b0906)](#what-you-need)
[![License: MIT](https://img.shields.io/badge/license-MIT-d9b76b?style=flat-square&labelColor=0b0906)](LICENSE)
[![Open source](https://img.shields.io/badge/open%20source-GitHub-f4d795?style=flat-square&labelColor=0b0906)](https://github.com/Stonefletcher-Productions-LLC/Polis)
[![Made by Stonefletcher Productions](https://img.shields.io/badge/made%20by-Stonefletcher%20Productions-f4d795?style=flat-square&labelColor=0b0906)](https://stonefletcher.com)

**[Download](https://github.com/Stonefletcher-Productions-LLC/Polis/releases/latest)** · [What you need](#what-you-need) · [Start a game](#start-a-game) · [Known limits](#known-limits) · [Help](#help)

</div>

> [!NOTE]
> **Beta.** Expect bugs, and please send your logs when something goes wrong. Friends only, for now: there is no anti-cheat and no ranks, just a shared city.

## One city, tick for tick

<table>
<tr>
<td width="33%" valign="top">

**One settlement, shared**

There is one city. Everyone builds it, staffs it and feeds it. Nobody owns a corner of it, and there is no second city to trade with or visit.

</td>
<td width="33%" valign="top">

**The same city on every PC**

Every player's game runs the whole city, and only your clicks travel between them. You are not watching the host's screen, so the city looks and moves the same for everyone.

</td>
<td width="33%" valign="top">

**Your view never waits**

Because the city runs on your own PC, the camera and panels respond at once. The slowest PC sets the game's speed, and that is the only waiting there is.

</td>
</tr>
</table>

## What you need

| | |
| --- | --- |
| **Game** | Songs of Syx V71, **build 71.44**, on Steam |
| **Mod** | **Polis** — one item, one tick in the launcher. Everything it needs is inside it |
| **Version** | The same Polis build on every PC. The lobby shows a shared file code and refuses a PC that differs |
| **System** | Windows, Linux (Steam Deck too) or macOS, through Steam |
| **Players** | Two to eight |

## Start a game

1. **Install.** Subscribe to Polis, enable it in the launcher, and make sure every player has the same build.
2. **Host.** In the main menu choose **Multiplayer → Create Lobby**, pick **Co-op**, then start a new city or load a saved co-op campaign.
3. **Invite.** Friends choose **Join** and pick Steam or the host's address; a Steam invite works anywhere in the main menu.
4. **Play.** In game, **Esc → Multiplayer** shows the players, the invite, the pause and quick save.

<details>
<summary><b>Over Steam, or by a direct address</b></summary>
<br>

**Over Steam.** You are Steam friends. The host opens a Steam lobby; the others join through Steam or accept an invite from the main menu. Steam connects the PCs, so there is no port to forward. On macOS Steam uses Valve's relays, so expect a little more delay than between two Windows PCs.

**By address.** The host's TCP port **47510** must be reachable: open a port on the router, or use a virtual LAN such as Radmin VPN, Tailscale or ZeroTier. The host picks the direct option in Create Lobby; the others join by that address.

</details>

<details>
<summary><b>Joining a city that is already running</b></summary>
<br>

You can ask to join at any time, including coming back after a drop. The host accepts or refuses; every PC then loads the host's city once, which pauses the game for a moment, and play carries on with you in it.

</details>

<a name="known-limits"></a>

## Known limits

- **Speed follows the slowest PC.** The host sets the pace; the fastest PC still runs no faster than the slowest one.
- **A join reloads every PC** for a moment.
- **Other mods are untested.** They work when every player has the same ones, but Polis is built and tested against plain V71 only.
- **Beta.** Bugs happen; a crash, a desync window or a long freeze is exactly what we want reported.

## Help

Every PC writes a log of each session. If something goes wrong, close the game and send the newest folder in:

`%APPDATA%\songsofsyx\polis\logs`

Say roughly what happened and when. On Linux it is `~/.local/share/songsofsyx/polis/logs`; on macOS `~/Library/Application Support/songsofsyx/polis/logs`.

## For modders

Polis is open source under the **MIT licence** — the whole mod, including the deterministic engine that ships inside it. The code and the design notes are in this repository; the engine also lives in its own repository so other mods can build on it:

- Mod: https://github.com/Stonefletcher-Productions-LLC/Polis
- Engine: https://github.com/Stonefletcher-Productions-LLC/Songs-of-Syx-Deterministic-Engine
- [Build setup](docs/plan/build-setup.md) · [One jar: ADR 0017](docs/decisions/0017-single-jar-framework.md) · [Co-op design: ADR 0013](docs/decisions/0013-coop-shared-city.md)

## Credits

Polis is a fork of **[SOS GSG MP](https://github.com/FighterX2500/SOSGSGMP) by FighterX2500**, who built the multiplayer mod this one is cut down from. Our thanks to him for the original work and for making it available to build on.

The simulation runs through **SOSDET**, the deterministic engine by FighterX2500, which we fork to carry the co-op work upstream does not have. The co-op approach follows **Tim Robinson's Syx Multiplayer**, itself a port of **RimWorld Multiplayer**.

Our own code is under the **MIT licence** ([LICENSE](LICENSE)). The game's source lines in `mod/patches/` remain the game developer's. Songs of Syx is by **Gamatron AB**; its sources are used under the game's modding licence. Polis is an unofficial mod, not affiliated with Gamatron AB, and is free.

<div align="center">
<br>

[stonefletcher.com](https://stonefletcher.com) · [GitHub](https://github.com/Stonefletcher-Productions-LLC) · [itch.io](https://stonefletcher-productions.itch.io/)

</div>
