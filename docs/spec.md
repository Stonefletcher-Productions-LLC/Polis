# Polis Specification

Version 0.78 · 2026-12-10 (co-op only: the separate-cities game is gone; [ADR 0016](decisions/0016-polis-is-coop-only.md))

This file is the source of truth for **what** the mod does. It does not say how to build it; that belongs in `docs/plan/` and `docs/decisions/`. When a rule here changes, update this file in the same PR.

## 1. Overview

Polis is a co-op mod for Songs of Syx. Two to eight friends run **one settlement** together on one shared world map: every PC runs the same city and the same world in deterministic lockstep, and only the players' clicks travel between them, each applied on every PC at the same step. There is no second player faction, so there is nothing between players to negotiate, trade, besiege or view.

It is built for a small group of friends playing together, usually 2–3 people, in long sessions that are saved and resumed.

**Guiding principles**

- Vanilla first: wherever this spec says "same as vanilla", the shared city reuses the vanilla rule unchanged.
- Vanilla look: every screen, window and popup the mod adds (lobby, chat, prompts, the multiplayer panel) uses the game's own UI style, so it looks like part of Songs of Syx.
- Friends trust each other: no anti-cheat, no penalties designed to stop griefing.
- One city, tick for tick: every player's click is applied on every PC at the same step, a fraction of a second later; nothing is streamed and the city never drifts apart.
- A sandbox with no win condition.

## 2. Scope

Version 1 is one game: a shared city, played by two to eight players, including the host.

- A host founds a new city, or starts from one of their game's saves, and every PC loads it.
- Every player plays the same city and world in real time, in lockstep.
- Field battles against NPC armies, and NPC sieges of the shared capital, run on every PC.
- Players join, leave and drop while the game runs; the city plays on.
- A campaign is saved on every PC and resumed later, by any player as host.
- Chat, cursors, the shared pause, loading windows, a playtest log and reports to the host.

**Out of scope for v1**

- A second player faction: deals, treaties, tariffs, trade between players, war between players, player-on-player battles and sieges.
- City viewing, own-city mode, stationing an army at another player's capital, battle restart votes, allies in a battle, spectating and elimination.
- Anti-cheat.
- A persistent world that runs without players.
- GOG and itch.io versions.
- Compatibility with other mods. They are allowed when every player has the same ones (section 5), but untested.
- Updating the mod for new game versions.
- AI running a disconnected player's city.

## 3. Players and platform

| Item | Requirement |
| --- | --- |
| Players per campaign | 2–8 total, including the host |
| Who plays | Friends who trust each other |
| Location | Worldwide, with no ping limit |
| Operating system | Windows, Linux (the Steam Deck too) and macOS (owner, 2026-11-16; SOS-157, PR #118). On a Mac with Apple Silicon, Steam P2P goes through Valve's relays only: the game's macOS Java is x86_64 and runs under Rosetta there, where Steam's direct-connection (ICE) code crashes the game. An Intel Mac connects directly, as Windows and Linux do. Direct IP works the same on every system. |
| Store | Steam only |
| Hosting | Listen server: the host plays and hosts |
| Networking | Two modes: direct IP (an open port, or a VPN such as Radmin VPN), or Steam P2P under Songs of Syx's own App ID (1162750) |
| Game version | Songs of Syx 0.71.94, pinned. Each later build requires a verified port. |
| Game files and mods | Every player needs the same game files and the same mods, in the same load order. The lobby checks this (section 5). |

## 4. Session and time

All players are online at the same time. A campaign is saved and resumed later, and one campaign can run over several days.

- **One step for the city and the world.** Every PC runs the game's step; the shared city and the world are the same on every PC at the same step. Every player's action in the city, on the world map or in a battle is a command stamped with a future step, and every PC applies it exactly then.
- **Pausing.** Any player can pause and any player can unpause a normal pause. While paused, every player sees who paused the game. A priority pause can only be unpaused by the host; the game enters one when the host's own game is interrupted (section 11). After a battle or a reload, every player's game comes back to the shared pause.
- **Game speed.** The host sets the speed. It is capped by the slowest PC: if one player's game falls behind, the speed drops for everyone, as in Paradox grand strategy games. A PC that only waits for the connection isn't slow: the connection lowers the speed only when it holds the game up for over a third of the time for 5 seconds, one step at a time, and the speed goes back up 10 seconds after the waits end. The top bar says whether a PC or the connection holds the speed down (owner, 2026-10-29; SOS-94). Another player's speed buttons show the speed every PC runs at; a press of one changes nothing and puts "requests 5x speed" in the chat under their name. If a player falls behind as the host runs ahead, the host may drop them (section 5.10).
- **Speeds.** The host can choose 1×, 5×, 25× or 250×. Vanilla's 0.25× isn't offered in multiplayer, in battles either. The engine's floor today is 0.25×, open in `docs/plan/HANDOFF.md`.
- **Lowest speed.** A slow PC can lower the speed to 0.5× and no further. If a PC can't hold even 0.5×, the game stops for everyone until it catches up, then resumes.
- **Menus, notifications and prompts don't pause.** Opening a menu or window, getting a notification popup, or a prompt that needs an answer never pauses, holds or slows the game in multiplayer, unlike vanilla. The city and the world keep running. Only the pauses in this section stop time. Single-player keeps vanilla's behaviour.
- **Battles slow the world.** While a real-time battle against an NPC army runs, the world runs on at 1× for everyone (slowed, not paused), and the host can't raise the speed until the battle ends. Every PC runs the battle; there is no watcher and no second player's city to freeze (section 8).
- An NPC army's invasion of the shared capital is city time, not a manual battle: it doesn't pause or slow the world (section 9).
- **No debug mode or cheats** in multiplayer: the game's debug mode and cheat tools are turned off.

## 5. Lobby and world setup

Every player starts with the same starting resources and difficulty, set by the host in the lobby. The world has one human faction, the host's; every player plays it.

**Lobby**

1. In the main menu, a player opens Multiplayer and chooses Host a game, Load a saved city or Join. A player joins by the host's IP address or through Steam (section 3). Through Steam, a player who never chose a name joins under their Steam name. A friend's Steam invite accepted anywhere in the main menu joins that lobby too.
2. With Host a game, the host chooses the difficulty, the number of players and the titles (see Titles below; owner, 2026-11-26). Hovering a difficulty or a titles choice shows what it is. There is no world choice: a shared city is the only game.
3. The lobby waits for players to join and shows a list of everyone in it.
4. The host clicks Start Lobby. It needs 2 or more players.
5. Leaving the lobby asks Confirm or Cancel first.
6. **Same game files.** A PC whose game files or mods differ from the host's can't join the lobby. The refusal names what differs: a mod the joining player has and the host doesn't, or the other way round, another version of a mod, a mod whose files differ, the game's own files, or the mods' order. What counts is what changes the game's state: the game's jar, its data under `assets/init` and its script jars, and for each enabled mod in load order its name, its version, its `assets/init` data and its script jars. Languages, sprites and sounds don't count, so players may play in different languages. The lobby shows a four-character code of these files, the same for every player in it. Mods other than Polis are allowed when every player has them, and every player's lobby warns: "Unsupported mods: X, Y. They may cause crashes, desyncs and other problems in multiplayer." The protocol's version is checked too, so a build of another version can't join (section 11).

**Map**

1. The host chooses the map size and vanilla's map options (map type, latitude, seed) and generates the terrain. Vanilla's map is 256×256 tiles; the game supports 128 to 512.
2. Every player sees the generated map. The players decide together whether it's fine, by talking; there is no vote. The host can change the options and generate again as often as they like.
3. The host confirms the map. After that it can't be changed, except by a new world: on Place Capital the host can press Regenerate and confirm; every other player is asked Yes or No for 30 seconds, and the host counts as Yes. More than half of all players for it sends every player back to this map step, where the host generates a new world; a tie, or no majority in time, keeps this one. The host's race and faction stay; every location and Ready are cleared (owner, 2026-11-26).

**Factions and the starting location**

1. Only the host picks: race, customizes the faction and picks a location on the world map. A joining player sees every player's row, the status line and Leave, and picks nothing; the setup waits for the host. The chat tells every player who is ready. Customizing works as in vanilla, including saving and loading the faction profile. The host picks titles (see Titles below) after the race, before Customize Faction.
2. Every player sees the host's picked location, whatever the mouse is over: a border six pixels wide in the banner's foreground colour, edged in black on both sides, the banner inside it, and the faction's name above it in a large font (owner, 2026-11-26). Vanilla's terrain rules for a capital apply, plus one: the capital needs land beyond its square, on at least one side. A capital surrounded by water can end up with no roads on its city map, and that city is unplayable (SOS-75).
3. The host presses Ready, which needs a location. While ready, the host can't move the capital or change the picks; pressing Ready again undoes this. The chat tells every player. Initialize World needs only the host's Ready; until then it is greyed. NPC countries and routes are generated around the one human.
4. Every PC then loads the built world. Only the host places the landing party, in vanilla's landing view; the others wait ("Waiting for the host to place the landing party"). Once the party is placed and the landing view has closed, the host's whole game goes to every PC as a resync at step 0, and every PC, the host too, loads it. The game unpauses on every PC once every PC has loaded it (sections 8 and 11).
5. A player who is not the host never lands and never picks.

**Titles** (owner, 2026-11-26)

The host chooses one of three in Host a game:

- **No titles:** no faction holds titles.
- **Host-Titles:** only the host picks titles, from their own profile's unlocked ones, as in vanilla; the faction holds them.
- **Unique:** the host picks titles from their own profile's unlocked ones; with one human faction this is the same faction's titles as Host-Titles.

The host picks up to 5 on vanilla's title screen, after the race, and can change them until they press Ready. Each title is as strong as the host's profile makes it (vanilla's bonus for every race it was earned with), and the same on every PC. The lobby list shows the choice, and the campaign keeps it: a player who joins later follows it.

**Co-op** (Stonefletcher fork, 2026-11-29; [ADR 0013](decisions/0013-coop-shared-city.md), from a save [ADR 0014](decisions/0014-coop-from-a-save.md), leaving and joining [ADR 0015](decisions/0015-coop-leave-and-join.md), co-op only [ADR 0016](decisions/0016-polis-is-coop-only.md))

1. The world is built with one human, the host's pick, in slot 0. Every player still has a slot, 0 to N-1 in the setup's order, as their PC's number; it is no faction.
2. Every PC loads the world (or a save, below). Only the host places the landing party; the others wait. Once it is placed, the host's whole game goes to every PC as a resync at step 0, and every PC, the host too, loads it. The game unpauses on every PC once every PC has loaded it.
3. In play every player commands the one city and its armies. Every player's click is applied on every PC at the same step. There is no own city, no second faction and no city to view.
4. A world desync's Resync reloads the host's whole game on every PC, the shared city too. The engine compares the shared city itself too (SOSDET's city section: the city's whole save data in every state hash, a thirtieth of it at each step), so a city that went differently stops play before it moves a person; the window then says the shared city desynced and names the part that differs first (a tile layer, the rooms, a room type, the stats, the player's data, or a block of people).
5. The campaign is saved on every PC as a co-op campaign (section 11).
6. **From a save.** Host a game's Start from a save lists the game's own saves (vanilla's saves folder, a single player game say), newest first; the host picks one and hosts it over IP or Steam, with the lobby's name, port, player limit and difficulty. Anyone can join; the lobby says which save it starts from. There is no map step, no picks and no landing: at the start the host's PC sends the save to every PC, every player gets a slot in join order (only their PC's number), and every PC loads the save, the save's player faction being the one human every player plays; then the host's game goes to every PC as in 2, and the game unpauses once every PC has loaded it. A new campaign starts, named after the save.
7. **Resuming.** Load a saved city lists this PC's campaign saves. Hosting one opens a lobby from this PC's save of it, as in 6, which anyone can join, whoever played it before; the campaign goes on under its same name, id and seed, with the players who joined. A save from the separate-cities version (before this build) is refused with the reason and left on the PC (section 11).
8. **Leaving.** A player leaves the running game with Quit to menu, Exit, or the escape menu's Leave the game, once they confirm: nothing is saved, their game leaves the session and goes to the main menu or closes, and they keep the campaign saves they had. The others play on; every PC's chat says who left. A player's PC is dropped, with the same chat line, when it goes silent for 5 seconds (the lost-connection time, section 11), when its game stops keeping up while the host runs ahead of it for 30 seconds (2 minutes for one that has just joined), or at its third world desync in the session, instead of a third resync for every PC (the others resync as at any desync). A dropped player is told why once their game hears the host again, and can join again. The host's Quit to menu and Exit still save the campaign on every PC and end the session (section 11).
9. **Joining the running game.** Anyone can ask to join a running game over the host's IP or Steam, after the same game-files check as a lobby: a player who left or was dropped, or a new one. The host Accepts or Refuses in a popup; one player joins at a time, and a join is refused when eight players are in the game or when a new player would take the campaign roster above eight. Once no campaign save, battle or world desync is under way, every PC holds at one step, the host's whole game at that step goes to every PC as in 2, the newcomer's too, and every PC loads it, which holds every player for a few seconds; the newcomer then plays the city with the others, and the chat on every PC says they joined. The campaign lists every player who played: one who comes back is listed once.

**World rules**

- NPC factions are generated as in vanilla. This may change in a later version.
- Players use vanilla's 64 faction slots, so the one human takes one slot from the NPC factions.
- The game is a sandbox with no win condition.
- **Global events.** Some scripted events belong to the whole world. When one fires on the city, it fires on the one shared city at the same step, and no player rolls it separately. Eclipse, Comet Sighted, A Year of Crator, Storm of the Age and Rumours of Famine run on the city, and each player sees the choice; the players answer it as one city's choice. Rumors of Raiders, Garthimi hives are suffering, Peaceful underground and Dondorians embark on a new Quest change the world once, and every player gets the message. The game's keys: `ENVIRO_ECLIPSE`, `ENVIRO_COMET_SIGHTED`, `PROD_YEAR_CRATOR`, `ENVIRO_BIG_STORM`, `ENVIRO_BIG_STORM_V` and `REGION_FAMINE` run on the city; `REGION_WEAPON_PRICE_U`, `REGION_GARTHIMI_TROUBLES`, `REGION_MINING_PEACE` and `REGION_DONDORIAN_ECONOMY` change the world once (SOS-122, SOSDET `GlobalEvents`; every event, sorted: [events-2026-11-01.md](archive/events-2026-11-01.md)).
- **Resettle.** Vanilla's Resettle offer never appears, and its button in the advice panel is greyed: it would abandon the shared city.
- A name or banner change made during play reaches every player: the faction name, ruler name and banner, changed in the profile window or loaded from a saved profile, change on every player's map at the same moment, and the campaign save keeps them.

## 6. Diplomacy with NPC factions

Diplomacy is the shared city's own, with the NPC world only: the one human faction makes the same agreements a player makes with NPC factions in vanilla. Every player sees and uses the same faction windows, courts and deals, because there is one faction.

- **No diplomacy between players.** There is no second player faction: no deals, treaties, tariffs, war, vassalage, passage or fog between players.
- **As vanilla with NPCs.** Opinion requirements, courts, emissaries, proposals, wars, peace and vassalage work as vanilla does for the player's faction. A deal the city proposes or receives is the one deal every PC sees.
- **Reach.** The city reaches NPC factions as vanilla does: by neighbouring land and through land its stances let it through.
- **Merging.** Vanilla's "Unite" agreement is not made available.
- **The faction window** is vanilla's, for NPC factions only.
- **Everyone acts as the one faction.** Any player may open a faction window, propose a deal, declare war or cancel agreements. Each such action is a command applied on every PC at the same step, so every player sees the same answer.

## 7. Trade

The shared city trades with NPC factions through the vanilla market. There is no trade between players.

- **The market** is vanilla's: prices form as in vanilla, and the city's goods join it.
- **Caravans** work as in vanilla: they are visible on the map, travel to and from NPC settlements, and cannot be raided.
- **The depots** list NPC traders only; their Best and Closest special orders buy and sell with NPC traders.

## 8. Military

The city's armies fight NPC armies in real time, and every PC runs the battle in lockstep.

- **Every PC runs every battle.** A real-time battle against an NPC army is simulated on every PC, in the same steps, from the same battle save, seed and orders ([ADR 0003](decisions/0003-battle-lockstep.md)). Only orders, the host's AI orders and state checks cross the network. There is no second side of humans, so no battle between players, no ally and no watcher.
- **Battle start.** The PC of the player whose army starts the battle generates the battlefield and sends its battle save to every PC; every PC loads it at the same step and opens it at deployment (spec §8, ADR 0003 second amendment; SOSDET SOS-61, the mod's SOS-62). The battle's end loads the game saved just before it on every PC.
- **Simulation.** Every PC runs the same fixed steps. The other battle worker jobs and path finding run inside the step in a fixed order; nothing runs while paused.
- **AI general.** Only the host runs it, on its own thread. Its orders, settings and artillery targets go into the AI log, stamped 30 steps ahead (0.5 s at 1x), half a second of real time at higher speeds, up to 400 steps; every PC applies them at that step (ADR 0003 amendment, SOS-23).
- **Random numbers.** A simulation stream for the step, and a cosmetic stream for rendering, sound, light and UI. No simulation draw depends on a local setting.
- **Orders.** Any player can command the city's divisions and armies; orders carry a future step, the host confirms the step, and every PC applies them exactly then.
- **Pace and speed.** The slowest PC caps the battle's speed (the engine's governor, SOS-42). The host sets the battle's speed; another player's press shows their request in the chat.
- **Desyncs.** Every PC sends a state hash every few steps. On a mismatch the battle pauses briefly, the host sends its state at the current step and every PC reloads it; the battle continues. Every desync writes a report.
- **Determinism.** Battle code lives in the engine and follows its determinism rules.
- **Cost.** The battle jobs inside the step cost 7–10 ms per step with one game running, against 1.3–1.6 ms in vanilla, where they run on other cores; 1× needs under 16.7 ms, so a 2,000 against 2,000 battle fits on the reference PC with room for about 1.5–2× (spike SOS-11). The owner's step-time rule is in SOSDET's requirements §4.
- **World battle prompts.** When a battle on the world map needs an answer, such as fighting it in real time or auto-resolving it, only the armies in that battle wait in place while the prompt is open; the rest of the world runs on. If nobody answers within 30 seconds of real time, every PC gives the default answer at the same moment: auto-resolve, wait for a siege, accept a result with no captives or spoils, occupy a captured settlement.
- **Battles against NPC armies** can be fought in real time, as in vanilla (owner, 2026-10-30; SOS-93):
  - Every PC runs the battle, with vanilla's battle AI and the shared pace. The world runs on at 1× for everyone while the battle lasts (section 4).
  - Both armies stand still on the world map, and nothing else can attack them, until the result applies.
  - The result applies to the world at one moment on every PC, exactly once. Survivors of the army's stored divisions come back as a count with their mean experience, as in vanilla's auto-resolve.
  - There is no time limit, as in vanilla.
  - Any player can command the army's divisions and armies during the battle; each order applies at its step on every PC.
  - **Prompts during the battle.** A prompt that needs an answer waits until the battle ends, then appears with the usual 30-second rule. This covers a world battle of another army and a siege's popups; the armies involved wait meanwhile. Deal proposals, declarations of war and other notifications arrive as notifications without popups.
  - **Saves during the battle.** Campaign saves (Save and exit, autosaves) wait until the battle ends. No campaign save starts while a battle runs.
  - **Storm during the battle.** Every player sees an assault, so an assault can't start until the last battle has ended.
- **Gear after a battle.** As in vanilla, survivors keep their gear, the dead lose it, and a loser gets nothing back. This holds for every battle, auto-resolved or fought in real time, the same on every PC (owner, 2026-11-18; SOS-225).
- **Deployment.** The army deploys as vanilla does; persons who aren't hostile to the city stand on its side. Every player can rearrange the army before the battle and command its divisions during it, each order applied on every PC.
- **Retreat.** Any player can order the army to retreat, as in vanilla. It leaves at once and pays vanilla's retreat loss.
- **No restart vote.** A battle is not restarted by a vote. Vanilla's restart stays off (SOS-93).

## 9. Sieges of the shared capital

An NPC army can besiege the shared capital; no player can besiege another player's city, because there is only one.

1. **Siege.** The attacking army besieges the city, and the vanilla siege rules apply. The city is blockaded, and the attacking army needs supplies as in vanilla.
2. **Waiting period.** The attacker cannot assault until 1 in-game season has passed for every started 1,000 people in the city, up to a maximum of 4 seasons.
3. **Assault.** When an NPC army storms the city, the invasion runs inside the shared city, which every PC simulates in lockstep: every player sees the same assault, and the world doesn't pause. The outcome is vanilla's.

| City population | Waiting period before assault |
| --- | --- |
| 1–1,000 | 1 season |
| 1,001–2,000 | 2 seasons |
| 2,001–3,000 | 3 seasons |
| 3,001 or more | 4 seasons (maximum) |

**Sally out.** During the siege, any player can attack the besieging army (sally out) at any time, in every phase before the assault. That creates a real-time field battle under section 8, run on every PC. When a siege of the capital starts, every player gets a popup that says the siege has started and that they can sally out at any time; the region panel's row on the capital says the same and has Sally out. Vanilla's warning when the assault begins, and its offer of one more battle before the city, are left out (owner, 2026-10-29). The multiplayer panel has no Sally out, since there is only one city.

**Attack.** Vanilla's Attack, which meets the invaders outside the city before their assault, is a real-time battle against NPC armies under section 8: every PC runs it, the world runs on at 1×, and the armies near the capital that join it stand still on the world map until its result applies. If the invaders begin their assault before the battle starts, there is no battle and every player is told (owner, 2026-11-05; SOS-145).

- **The raider's stash**, the treasury vanilla pays when a raider is defeated, goes to the city.
- **The outcome** of a failed assault is vanilla's.

## 10. The shared city and the world

There is one city, and every player plays it. Nothing here is viewed, frozen or owned by one PC.

- **One city, every PC.** Each PC simulates the whole city and the world; the hash covers both. Nothing is streamed, so the city stays identical everywhere.
- **Cursors.** Every player sees the other players' mouse cursors, each marked with that player's name and color: on the world map, every other player's cursor that is on the world map too; in the city, the cursor of every other player looking at it; in a battle, the cursor of every other player in it. The same cursors show as small crosses in their colors on the world minimap, while placing the city too, and on the city minimap. A cursor is only shown, never an action. On a map a cursor is an arrow like the system's, filled with the player's banner foreground (the lobby colour before they have a faction), with their name beside it in a larger bold font (owner, 2026-11-19).
- **Whose divisions.** Every division is the one faction's, so no division shows another player's banner.
- **No views, no freeze.** Opening another city, freezing a player's own city and spectators are gone; there is no second city to open.
- **Leaving and joining.** A player who leaves, or whose PC is dropped, takes nothing of the city with them: the others play on (section 5.8), and a newcomer loads the host's game and plays the same city (section 5.9).

- **Player views.** In a running co-op game, the Polis panel opens a list for jumping to another player's city or world camera, including their zoom. A player can also follow that camera across both maps. Moving their own camera, changing maps manually, choosing Stop following, or losing the target's view stops it. Camera views are temporary, carry no orders, and are never saved. While following, in battle, or out of the game, a player's camera cannot be followed.

## 11. Saves, leaving and disconnects

**Saving.** When the host autosaves, every PC saves the whole game at the same moment. Each PC holds at the save's world tick only while it takes its save's state, and plays on once that is taken: the file is written in the background, and the host still checks that every player saved and that the saves are in sync, naming any player whose save failed or differs. A save that ends the session holds every PC until every player has saved. The autosave interval (the game's Auto-Saving setting) counts real minutes only while the world runs: never while the game is paused, and an autosave due during a pause waits for the unpause. An autosave is skipped when the world hasn't moved since the last campaign save, so one state never fills every autosave slot (owner, 2026-11-18; SOS-229). A campaign save can't start while a battle, an assault or a world desync is under way, or while a player is joining.

**Saving by hand.** In a multiplayer game the escape menu has Save Campaign, which saves the campaign the same way. Only the host can use it; the other players see it greyed out, with the reason. The game's own Quick-save, Save and Load, and the Quick Load key, are gone in a multiplayer game, since their saves can't be resumed. The host's Quit to menu and Exit save the campaign first, on every PC, and then end the session for every player. A joining player's Quit to menu and Exit just leave: nothing is saved, and the others play on (section 5.8).

**Reports.** So a problem can be studied on the host's PC, when a joining player enables sharing, their PC sends the host, in the background, its playtest and Steam connection logs as they are written, unsent game and JVM crash files from the last week, and each campaign save with its record (owner, 2026-11-04; SOS-133). Each joining PC also streams to the host, as it records them, the recorder's entries that only it has (its network traffic, holds, frames and its city's events), ahead of its logs and saves, so the host holds a joining PC's last second before a crash; and after a desync, a long pause or an error, a copy of its whole recorder file. A log's new lines reach the host within a second. At a clean end (the save that ends the session, a player's leave) a joining PC sends everything still waiting at once, before the message that ends the session; a session whose game died goes at that PC's next join: its log, its Steam log and its recorder (Stonefletcher fork, 2026-11-29). What every PC records alike stays out: the host records it too (owner, 2026-11-24; SOS-248). Before opening or joining a lobby, a main-menu prompt asks whether to share reports. Either answer closes it. It asks again the next time the main menu is built unless the player ticks "Don't show this again" before answering. Both choices are saved in the local lobby settings (`reports` and `askAboutReports`). The chat confirms sharing when the game starts on a joining PC that enabled it. Chat text and player keys are never sent. The sending is paced so the game's own traffic comes first. The host keeps the saves under `polis\reports` and everything else under `polis\logs`, a folder per campaign and per player in each. Every PC keeps its own session's log and copies of its recorder (at the session's end and after an incident) in its campaign's folder under `polis\logs`, a copy of the recorder beside each of its newest campaign saves, and, from each Host or Join, copies of the game's crash files of the last week in `polis\logs\crashes` (owner, 2026-11-29).

**Where the files are.** Everything the mod keeps on a PC is in one folder, `polis` in the game's own data folder (`%APPDATA%\songsofsyx` on Windows, `~/.local/share/songsofsyx` on Linux, `~/Library/Application Support/songsofsyx` on macOS): the multiplayer saves (the host's and every player's), the campaign records, the logs, the reports and the lobby settings (owner, 2026-11-06; SOS-155). Multiplayer saves are not in the game's own Load list, where they can't be resumed anyway, and Steam Cloud doesn't sync them. A PC that played an older version gets its files moved there once, at the main menu; a file that can't move yet is still found where it was, so every campaign resumes. Every player needs the same version, so an older one never looks for the moved files. A campaign record is written in format 9. Format 8 and co-op format 7 open with an empty City Handoff and no saved markers. A record of a game of separate cities is refused with the reason and left on the PC, never deleted or rewritten.

**Resuming.** Any player can host when a saved campaign is resumed: the host's own save of it is what every PC loads, and anyone can join, whether or not they played it before. The campaign keeps its id, name, seed, titles and setting, and lists the players who played. There is no waiting for a missing player and nobody is frozen, removed or eliminated: a campaign goes on with the players who join.

**Joining.** (owner, 2026-11-11; SOS-189, SOS-190; co-op: section 5.9) A player can join a running game through the host's IP or Steam, after the same game-files check as a lobby, and the host Accepts or Refuses in a popup. On Accept, every PC holds at one step, the host's whole game goes to every PC and to the newcomer, every PC loads it, which holds every player for a few seconds, and the newcomer plays the same city. A join waits while a battle, a save or a desync window is under way, and only one player joins at a time. A ninth active player is refused. A new player is also refused when eight people are already recorded in the campaign, including those who left. A returning player who is already on that roster can take an open place.

**Leaving a running game.** A joining player leaves with Quit to menu, Exit or the escape menu's Leave the game. Nothing is saved; their game leaves the session and the others play on (section 5.8). A player whose PC goes silent, falls far behind or keeps desyncing is dropped the same way, and can join again. The host's leaving ends the session: the host's Quit and Exit save the campaign first.

**Host disconnect.** (owner, 2026-11-08; SOS-177, SOS-179) When the host's PC goes silent for 5 seconds, or its connection breaks, every other player sees "Lost the connection to the host: waiting" with the time it has been gone, and the whole simulation stops: the city, the world and any battle. Their games connect again by themselves as soon as the host is back, and play goes on with nothing lost. Each player can leave from that window. When the host quits or its game crashes, every player gets a popup saying the host disconnected, and play can't continue in that session. The players resume the campaign from a save with any player as host (see Resuming).

**World desyncs.** When a player's game differs from the host's, the game stops at the same moment for every player, and every player sees a window saying the world desynced and which player differs. The host chooses what follows; the others wait:

- **Resync:** every player's game reloads the host's whole game, the shared city too, and play continues.
- **Save and exit:** every player's game first reloads the host's game, as with Resync. Then every player saves the campaign, and the session ends; it can be resumed later (see Resuming).

The window appears on every world desync; there is no automatic resync. A player whose game has desynced three times in the session is dropped at the next resync instead.

**Lost connection to another player's PC.** When a joining PC goes silent for 5 seconds, the host drops it and the city plays on (section 5.8); the other players see the chat line. Nothing sent while its connection was broken is lost or applied twice: the transport numbers every message and keeps it until the peer confirms it, and a PC that comes back asks to join again.

**City Handoff.** In the Polis panel, every player can read the campaign's current note. The host can edit or clear it. The note is one line of up to 200 characters. The host sends updates to the current players and sends the current note to new or returning players. Each manual save and autosave stores the note as it was when the host ordered the save. Resuming restores that save's note. The note belongs to the campaign and does not affect the city or its state hash.

**Saved Markers.** The campaign supports up to 12 shared markers. Any player can place one on a city or world tile or change its symbol or label. The symbols are Flag, Food, Build, Defend, Resource and Alert. Labels are optional and up to 48 characters. The city and world toolbars have a flag button for placing an unlabeled Flag in one map click. Markers on visible tiles keep their screen size at every map zoom and also appear on the minimap. At close zooms the map shows labels. At wider zooms it shows the label of the nearest symbol under the pointer. The host validates places, assigns a marker ID, and sends the list to peers and newcomers. Any player can go to or remove a marker. Each save captures the list when the save is ordered, and resuming restores that list. Markers do not affect simulation or state hashes.

## 12. Chat and notifications

Players talk through one in-game chat. Every player reads the same chat, in the same order. There are no private messages.

- **Where it works.** In the lobby and the setup, on the world map and in the city, during battles and while the game is paused or held.
- **The chat box.** The lobby has its own chat area below the roster and game settings. In world setup, chat starts collapsed so it leaves the setup controls clear. In the running game it starts at the bottom left, above the construction toolbar on narrow screens, and can be moved like the multiplayer panel. A button next to the multiplayer panel's on the top bar collapses and expands it; on the setup's screens and the landing, which have no top bar, the two buttons sit at the top centre, and in the battle view a little right of it, clear of the deploy button (owner, 2026-11-19). The box and the multiplayer panel also close with an X in their top right corner, as vanilla's windows do (owner, 2026-11-12; SOS-201, SOS-202). Players click the box to type; no key opens it. There is no sound and no unread count.
- **Messages.** A message is at most 200 characters. Each player's name shows in their cursor color. Text uses the game's own font, so a character that a player's language font lacks shows as `?`.
- **History.** The chat keeps its last 200 lines for the session. It isn't part of the campaign save, so a resumed campaign starts with an empty chat.
- **Event notifications** appear in the chat. Every player sees a new player joining, a siege's start, a battle starting and ending, a player leaving, being dropped, or joining, and a pause with who paused. Notifications never give army positions or numbers.
- **Map pings.** In a running campaign, a player can choose Ping in the Polis panel and click one tile on the city or world map, with an optional label of up to 48 characters. This click places the marker without issuing a game order. The host validates the tile and relays it under the sender's player ID. Each player has one marker in their colour, shown on its map and minimap. Go to ping opens the latest active ping's map and centers on its tile. Pings work during a pause, expire after 15 seconds of real time on each PC, and are not saved.
- **Information without a choice** appears as a notification, not a popup. The one exception is the loading window below.
- **Loading window** (owner, 2026-11-06; SOS-158). While the game freezes or holds every PC for seconds, every PC shows a window that says why and counts the seconds, until every PC is done:
  - **world generation** and **world initialization**: the host's click opens the window on every PC, and the host's work starts only once it shows;
  - **a battle starting**: every PC opens the window at the step the game announces, before the freeze;
  - **a battle ending**: every PC opens the window once the victory or defeat panel's Close is on its way, before the step where every PC loads its world back.
  
  The host closes the window on every PC once every PC has passed the freeze; a window closes by itself after 2 minutes. It looks like the game's own popup, has no buttons and stops nothing; it opens above the screen's middle, clear of the game's own messages. Each window's opening and closing, how long it was open and each PC's own longest frame meanwhile go in the playtest log, with every frame over a second and every hold over a second.
- **Prompts that need an answer** appear as popups in the vanilla style.

## 13. Performance targets

The mod must meet these targets on the reference PC: an Intel Core i5-11600K with 16 GB of RAM.

| Target | Requirement |
| --- | --- |
| City simulation | A city of 10,000 people runs at 1× speed while no battle is running |
| Order latency in battles | Up to 1 second between an order and its effect |
| Latency in the city | A click is applied at its step on every PC, a fraction of a second later; nothing waits on a second city |
| Ping | No limit; players can be anywhere in the world |
| City size | No hard limit; a city larger than 10,000 may run slower than 1× |
| Battles too large for any PC in the game | The battle slows down for everyone |
| Battle network traffic | No limit in v1; measured in later tests |

### Sync and desync

These targets are tested with 2 players at 300 ms ping. The battle targets depend on the deterministic engine (section 14), which must keep every PC's battle identical; the mod carries its data between PCs.

| Target | Requirement |
| --- | --- |
| Battle stability | A battle with 2,000 units per side runs for 30 minutes with every PC's battle state identical to the host's |
| Battle desync detection | Any battle desync is detected within 2 seconds |
| Battle desync recovery | Any battle desync is recovered within 10 seconds, from the host's battle state |
| Battle desync reports | Every battle desync writes a report for debugging |
| Desync detection | Any desync is detected within 2 seconds |
| Desync recovery | After the host chooses Resync (section 11), every PC's game is identical to the host's again within 10 seconds |
| Desync reports | Every desync writes a report for debugging |

## 14. Development workflow

The project lives in a public GitHub repository, and every change is built and tested before it is merged.

- **Work tracking:** GitHub pull requests. The owner tracks their own work privately; contributors don't need to (owner, 2026-11-16).
- **Checks before merge:** each change passes the local check (build, unit tests and a short multi-copy smoke run) before it is merged, and its result goes in the pull request. There is no CI server for now. The build needs the game's source and jar, which never leave the developer's PC. A self-hosted runner on the public engine repository would also run outside code. Revisit this when outside contributors or a second developer join, or for game version updates (owner, 2026-10-24).
- **Deterministic engine:** the engine, SOSDET, is the `engine/` subproject of this repository ([ADR 0004](decisions/0004-engine-split.md), [ADR 0018](decisions/0018-polis-is-one-repository.md)), open source under the MIT license for its own code, with its own requirements and tests. It keeps every mode; the mod uses only its co-op mode. The game source lines in its patches stay the game developer's, published with their permission; nothing built from them is sold (owner, 2026-10-23). The mod uses it only through its API.

## 15. Acceptance criteria

A v1 feature is accepted when every criterion below passes. **[AT]** marks an automated test, run by the local check or the scenario suite; **[PT]** marks a play-test with 2 players at 300 ms ping on PCs at or above the reference spec. Story-level criteria are written when work on each story starts.

### Lobby and setup

- A host can create a lobby with chosen difficulty, player count and titles, and a friend can join it by direct IP and through Steam. [PT]
- The lobby has no world choice: a shared city is the only game. [PT]
- After the host generates the map, every player's terrain matches the host's, for every map size offered. [AT]
- Only the host picks a race, faction, location and titles; every other player sees the roster, status line and Leave and picks nothing. [PT]
- With Host-Titles, the one human holds the host's titles, as strong, on every PC; with No titles it holds none. A campaign keeps the choice. [AT]
- Initialize World stays greyed until the host is ready, and a ready host's capital can't be moved. [AT]
- A global event that fires on the city starts on every PC at the same step. [AT]
- The lobby list shows every joined player within 2 seconds of them joining. [PT]
- A joining PC with an extra mod, a missing mod, another version of a mod or a changed `assets/init` file is refused, and the refusal names it; two PCs with the same game files and mods join, whatever their languages. [AT]
- A location that breaks the start location rules can't be confirmed, and the reason is shown. [AT]
- The host's vote for a new world sends every player back to the map step only with more than half of all players for it; a tie keeps the world, and the host's race and faction stay. [AT]
- The host's location stays drawn while the mouse is over the side panel or the minimap. [PT]
- Every player starts with the same resources and difficulty. [AT]
- Only the host lands, the world has one human, the host's landing reaches every PC as a resync at step 0, and the game starts once every PC has loaded it; the state hashes then stay equal on every PC. [AT]
- In a game from a save, every PC loads the host's save, nobody lands, and the state hashes stay equal on every PC; a campaign's save resumes the same way, with any players. [AT]

- The host can set the lobby limit from two through eight including the host. An eight-player lobby refuses a ninth player. [AT]

### World sync

- An army move ordered by one player appears on every other player's map within 1 second. [PT]
- After 2 hours of play, every client's world and city hash matches the host's at every check. [AT + PT]
- A deliberately corrupted client game stops every player's game within 2 seconds, with the desync window naming that client; after the host chooses Resync, every game is identical to the host's again within 10 seconds. [AT]
- After the host chooses Save and exit at a desync, every player's game is the host's again, every player's campaign save is written, and the session ends; the save resumes like any campaign save. [AT]

### Pause and speed

- Any player can pause and unpause a normal pause, and every player sees who paused. [PT]
- Only the host can unpause a priority pause. [AT]
- The host can choose only 1×, 5×, 25× or 250×; 0.25× is never offered. [AT]
- Debug mode and cheat tools can't be opened in multiplayer. [AT]
- When one PC falls behind, game speed drops for everyone, and no city runs ahead of world time. [AT]
- While a player has a menu, window, notification popup or prompt open, the city and the world keep running and the game speed doesn't drop. [PT]
- A slow PC never takes the speed below 0.5×; a PC that can't hold 0.5× stops the game for everyone until it catches up. [AT]
- Another player's press of a speed button changes no PC's speed, their buttons show the speed every PC runs at, and the chat shows their request. [AT]

### Military

- When the city's army meets an NPC army, every PC runs the battle in lockstep, and the battle's hash matches on every PC. [AT + PT]
- A battle with 2,000 units per side runs 30 minutes with every PC's battle state identical to the host's. [AT + PT]
- The same battle save, seed and orders give an identical battle state on two runs, compared every step. [AT]
- Orders from any player in a battle apply at their step on every PC, and one order given by two players at once applies once. [AT]
- A slow PC in a battle slows it for everyone. [AT]
- The result of a battle applies on every PC at the same step, exactly once; a repeated result changes nothing. [AT]
- After a battle the world resumes as it was when the battle began, and receives what the world sent during it. [AT]
- A forced battle desync is detected within 2 seconds, recovered from the host's battle state within 10 seconds, and writes a report. [AT]
- While a world-battle prompt is open, only that battle's armies wait; with no answer within 30 seconds, every PC applies the default answer at the same step. [AT]

### Sieges

- The attacker can't assault before the waiting period for the city's population band ends. [AT]
- The attacker can't assault while any player is in a battle. [AT]
- The besieged city receives no trade from NPCs. [AT]
- Any player can order the sally out against the besiegers at any time during a siege of the capital, and the popup at the siege's start says so; it starts a field battle run on every PC. [PT]
- An NPC invasion of the shared capital runs in the city, which every PC simulates, and doesn't pause the world; every player sees the same assault. [PT]
- Any player can attack the besiegers before their assault; the world keeps running and stays in sync. [AT]

### Saves and resume

- A host autosave makes every player save at the same world tick; each PC resumes once its own save's state is taken, and the host confirms every save afterwards. A save that ends the session resumes only when all saves are confirmed. [AT]
- A campaign save waits while a battle, an assault or a desync window is under way, then every player saves. [AT]
- A campaign saved under one host can be resumed with a different host. [PT]
- A co-op campaign saved by the pre-split build (record format 7) opens; a record of the separate-cities version is refused with the reason and its files are left on the PC. [AT]
- After a session the host has every joining player's playtest log and campaign saves, and a joiner whose game froze or crashed has its log on the host up to its last lines. [AT + PT]
- A campaign saved from the escape menu's Save Campaign resumes. The host's Exit makes every PC save the campaign before the session ends, and that save resumes too. [AT]
- A new player joins two playing PCs: every PC loads the same game with the newcomer, and every hash matches after it. [AT]
- A refused join changes nothing for the players in the game. [AT]

### Leaving, dropping and joining

- A joining player's Quit to menu or Exit leaves without saving, and the others play on. [AT]
- A player whose PC is silent for 5 seconds is dropped, the chat says so on every PC, and the city plays on. [AT]
- A player who falls far behind, or desyncs three times, is dropped instead of holding or resyncing every PC again. [AT]
- A dropped player can join the running game again, and plays the same city. [AT]
- The host's Quit and Exit save the campaign on every PC and end the session. [AT]
- When the host's connection breaks, alone or inside an outage of up to 60 seconds, every player's game connects again by itself and play goes on with nothing lost; meanwhile each player can leave from the lost-host window. [AT]
- When the host quits or its game crashes, every player sees a "host disconnected" popup and the whole simulation stops within 2 seconds. [PT]

### Chat and notifications

- Chat messages reach every player within 2 seconds. [PT]
- A guest's valid ping reaches each PC once under their own player ID, with its original tile and no simulation order. Pings outside the map are rejected. [AT]
- A guest can place a saved marker and change its symbol and label. Every PC receives the update, a newcomer receives the current list, and the list survives saving and resuming. An out-of-bounds tile cannot be saved. [AT]
- A saved marker renders its chosen symbol in the map and minimap, and its list entry jumps to the right tile. [PT]
- The city and world toolbar buttons each arm a flag that lands on the clicked tile without issuing a game order. At the closest zoom the label is visible, and at the widest zoom the symbol stays the same size and hovering reveals the label. [PT]
- While paused, the Ping tool consumes the map click, the marker is visible on the map and minimap, and Go to ping opens and centers the correct map. [PT]
- Only the host can edit the handoff. Guests see updates, a late join receives the current note, and a save retains its note even if the host edits again before it finishes. Resuming restores that note, and older co-op saves open with an empty note. [AT]
- Every player sees the same chat lines in the same order. [AT]
- A message over 200 characters, or with characters the game can't draw, never stops a PC. [AT]
- The chat works during a battle and a pause. [PT]
- Notifications for the players involved don't reach other players. [AT]
- The loading window opens on every PC before a world generation, a world initialization, and a battle's start and end, and closes on every PC once every PC is done; the playtest log of every PC gives each one's times. [PT]
- On the world map every player sees the other players' cursors, with their names, where they point; in the city and in a battle, every other player's cursor there. [PT]
- A guest camera reaches other players with the guest's identity and sends no engine orders. It is removed when the guest leaves and expires when updates stop. [AT]
- From Player Views, a one-time jump reaches the other player's map, center and zoom. Follow tracks their movements and map changes, and manually moving the camera stops it. [PT]

### Performance

- On the reference PC, a city of 10,000 people keeps 1× speed while no battle is running. [PT]

### Definition of Done

Every change, not only features, is done when:

- the code is reviewed and merged, and the local check passed (result in the pull request)
- every [AT] criterion it covers has an automated test
- every [PT] criterion it covers has passed a play-test, noted in the pull request
- any rule that changed is updated in this spec

## 16. Open questions

- [ ] **Order delay above 1×:** since SOS-90 the engine applies an order at least 30 steps after it is given (half a second at 1×), and at higher speeds half a second of real time, up to 400 steps. With ping added, that should stay inside the 1-second limit (section 8). Measure the delay in playtests at several speeds and pings, and decide whether it needs to change. So far (SOS-176, one PC with emulated network conditions): 300 ms on every PC, and 10% of messages resent, played with no drop and no desync, holds of at most 2.5 s, and the governor lowering the speed down to 4.8×; outages of up to 60 s were waited out. The order delay itself wasn't measured.
- [ ] **Speed floor:** the engine's floor is 0.25× (`Pacer.MIN_SPEED`); section 4 offers 0.5× as the lowest. Decide whether the mod hides 0.25× or the engine raises its floor.
- [ ] **Reconnect corners** (the reconnect review, 2026-11-16; each needs the owner first): a game that hangs, rather than crashes, is never "lost", because its heartbeats come from the network thread; the messages kept for a peer that is away have no size limit; over direct IP, an unknown token with a received count of 0 is taken as a new peer.
- [ ] **A join during an assault:** a player who asks to join while the shared city is stormed waits for the assault to end; measure how long that is in a large city.

### Things to optimize (optional)

Accepted as they are for v1 (owner, 2026-10-28); worth improving when there is time. None of these blocks a release.

- **Chat in every language:** the game's fonts hold one language group each, so a message in another group shows as `?`. Wider support is for after v1.

## 17. Milestones

What was built and when, and where each v1 feature stands, are in [docs/plan/HANDOFF.md](plan/HANDOFF.md). This file holds the rules only.
