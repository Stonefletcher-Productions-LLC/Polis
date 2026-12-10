# Contributing to Polis

Polis is co-op for Songs of Syx: one shared city, every PC running the same simulation, tick for tick. The whole
thing is open source under the [MIT licence](LICENSE), and bug reports and patches are welcome.

Read this page for the build and the test tools. `AGENTS.md` holds the coding rules a change follows, and
[docs/spec.md](docs/spec.md) says what the mod must do; if the two disagree, say so in an issue instead of picking one.

## What you need

| | |
| --- | --- |
| Game | Songs of Syx **V71, build 71.44**, from Steam. The build checks the game jar against that build's SHA-256 and stops on any other |
| JDK | **21 or newer**, named by `JAVA_HOME`. The game ships a JRE, not a JDK |
| Git | on `PATH`: the build applies the hooks in `mod/patches/` with `git apply` |
| Python | 3.9 or newer, for the test tools in `tools/` only. Nothing in the mod uses it |

`docs/plan/build-setup.md` has the longer walkthrough, including installing Temurin 21 on a fresh PC.

## Build

Set these in the shell that runs Gradle:

| Variable | Value |
| --- | --- |
| `JAVA_HOME` | your JDK 21 folder |
| `SOS_GAME_DIR` | the Songs of Syx folder itself: the one that holds `SongsOfSyx.jar` |
| `SOSDET_DIR` | the engine checkout, until the monorepo lands (see below) |

```powershell
.\gradlew.bat build
```

`build` compiles, runs the tests and assembles the mod folder at `build/mod/Polis` (`_Info.txt` and
`V71/script/Polis.jar`). To play it, run `.\gradlew.bat installMod`, which copies that folder to
`%APPDATA%\songsofsyx\mods\Polis`; enable Polis in the game's launcher. `uninstallMod` removes it.

The engine is a subproject under `engine/` and builds with this repository's wrapper. Built first, it produces
`engine/build/mod/SOSDET/V71/script/SOSDET.jar`, which the mod compiles against and the packaging step merges into
`Polis.jar` ([ADR 0017](docs/decisions/0017-single-jar-framework.md)). Until the monorepo lands, the engine is still a
separate checkout named by `SOSDET_DIR` (default `..\SOSDET` next to this repository): build it there with
`.\gradlew.bat assemble` before building the mod here, or the build stops with "no SOSDET jar at …".

## Tests

```powershell
.\gradlew.bat compileJava compileTestJava   # fast check while you work
.\gradlew.bat test                          # JUnit 5, ~440 tests
```

The tests live in `mod/src/test/java`. They cover the domain logic; every game class sits behind the adapter layer, so
nothing needs a running game or a second PC. The tools have their own tests: `python tools\test_logdiff.py` and
`python tools\test_recorder.py`.

## Testing on two PCs, and reading logs

The tools in `tools/` are test tooling and are never part of the mod. They are how a change that only shows up with
two players gets checked:

| Tool | What it does |
| --- | --- |
| `tools\twopc.py` | A whole game by itself on this PC (host) and, over SSH, a second PC: menu, map, factions, load, N steps. Says whether both PCs reached the end with the same hashes |
| `tools\battles3.py` | Battles, sieges, assaults, regions and NPC vassals with three games on this PC |
| `tools\raid3.py` | The standard three-game raider test: the raiders invade the host's capital and the host sallies |
| `tools\pause5.py` | Autosaves and the shared pause, three games on this PC |
| `tools\pacetest.py` | A scripted host's speed changes, to check co-op pacing |
| `tools\collect.py` | One zip of both PCs' logs for a bug report |
| `tools\logdiff.py` | Compares two PCs' logs: the lines every PC writes alike, and the desync reports |
| `tools\recorder.py` | Prints a recorder file in order |

Start with `python tools\twopc.py --steps 3600 --tag T1` for anything that touches the network or the simulation. Each
tool's module docstring has its full usage and the environment variables it reads.

## Contributing a change

- **Licence:** contributions come in under the MIT licence ([LICENSE](LICENSE)); there is no CLA. You keep your
  copyright.
- **Game source is never committed.** `SongsOfSyx.jar`, the game's sources and the data files are in `.gitignore` and
  stay out of the repository. A change to the game's own code goes in as a patch in `mod/patches/` (or the engine's
  patch set), is listed in [docs/hooks.md](docs/hooks.md) with the reason no API or adapter route was enough, and is
  reviewed as a change to the game. Never commit the game, and never copy its sources into the tree.
- **No third-party runtime libraries** without an approved ADR in `docs/decisions/`.
- **One piece of work per branch and PR.** The PR template asks what changed, how it was verified (the commands and
  what they printed), what still needs a two-PC or in-game test, and which `docs/spec.md` sections the change touches.
- **Build before you push:** `.\gradlew.bat compileJava compileTestJava`, then `.\gradlew.bat test`, then
  `.\gradlew.bat build`. CI can't run the build: it needs the game, which is not distributable. The checks are local,
  so say in the PR what you ran.

Bugs go in the [issue tracker](https://github.com/Stonefletcher-Productions-LLC/Polis/issues/new/choose); the template
asks for your build, the number of players and the log folder, which is what a desync report needs.
