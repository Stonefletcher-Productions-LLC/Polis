# 0018: Polis is one repository

Status: Accepted (owner, 2026-12-10). Supersedes [0017](0017-single-jar-framework.md)'s "Sources stay split" clause and [0007](0007-mod-compiles-against-engine-jar.md)'s `SOSDET_DIR` clause; one jar, the compile-only engine jar and the duplicate-class check stand. Builds on [0004](0004-engine-split.md) (the engine split) and [0017](0017-single-jar-framework.md) (one jar).

## Context

[ADR 0017](0017-single-jar-framework.md) made the engine and the multiplayer layer one product that ships as one jar, while the sources stayed in two repositories. That worked for players and cost everyone who builds: two checkouts, two Gradle wrappers, the engine built first (`SOSDET_DIR` pointing at a sibling folder, `../SOSDET` by default), and every change that crosses the API landing as two PRs that must merge together.

The pairing mistake of the 2026-12-09 playtest (a mod jar and an engine jar from different days) is fixed by the single jar; what is left is only the cost of keeping two repositories in step.

Upstream collaboration has ended. The co-op fork of SOSDET is ours alone: its `main` at `96dfe7f` carries 601 commits, 55 of them not in FighterX2500's `upstream/main` (34 non-merge; the last upstream merge is `260ecc6`). Nobody upstream consumes our engine as a separate artefact, and there is nothing left to merge in either direction.

## Decision

**Polis holds the engine. One repository, one Gradle build, one jar.**

- **The engine came in with its history.** `git subtree add --prefix engine` at the engine's `main` (`96dfe7f`), no squash: the engine's 601 commits, its patch set, tests, rig and docs are in Polis's history. Future engine work is committed in `engine/` as ordinary commits.
- **One build.** `engine` is a subproject (`settings.gradle.kts` includes it). The engine keeps its own `build.gradle.kts`, patch set, tests and rig as a project; its `settings.gradle.kts`, `gradlew`, `gradlew.bat` and `gradle/` wrapper are deleted, because the root wrapper builds everything. Its output stays `<engine>/build/mod/SOSDET`.
- **No `SOSDET_DIR`.** `engineJar()` is `:engine`'s assembled mod jar, and `verifyEngineJar` depends on `:engine:assembleMod`, so the root build builds the engine before it compiles the mod. The environment variable and the `../SOSDET` default are gone.
- **The whole build covers the engine.** Root `build` depends on `:engine:build`, root `check` on `:engine:check`, root `test` on `:engine:test`. The engine's checks (untouched rebuild, full rebuild, static draws, menu safety) and its 500-odd tests run with the mod's.
- **Unchanged packaging.** One jar with `sosdet/**`, `polis/**` and both patch sets' game classes; the duplicate-class `FAIL` still stops a one-owner violation; `_Info.txt` and `installMod` → `mods/Polis` are as they were.
- **The manifest records both commits from this repository.** `Mod-Commit` is `HEAD`; `Engine-Commit` is the last commit that changed the engine's sources, patch set or build file (`git log -1 --format=%h -- engine/src engine/patches engine/build.gradle.kts`), so it names the engine state that went into the jar even when the jar is built many commits later, and an engine doc edit does not read as a new engine in the play log. Right after an engine change the two are the same commit.
- **The standalone repository is retired.** Nothing is pushed or merged to GitHub `Stonefletcher-Productions-LLC/Songs-of-Syx-Deterministic-Engine` any more; `engine/` is the only copy under development, and archiving the GitHub repository read-only is the owner's remaining step. The engine's standalone Workshop item stays published for modders, with its "do not enable it with Polis" note ([0017](0017-single-jar-framework.md)); `:engine:assembleMod` still builds it from `engine/`.
- **The engine keeps its own rules inside `engine/`.** Its `AGENTS.md`, `CLAUDE.md`, `.claude/rules/determinism.md` and `docs/` travel with it and still describe the engine as its own project; only the build commands became `gradlew.bat :engine:…` from the repository root. Polis's `AGENTS.md` is the authority for the repository; engine code follows the engine's determinism rules (ADR 0004).

## Consequences

- **One clone, one command.** `gradlew.bat build` builds the engine, the rig, the mod and runs both test sets and every check (six to nine minutes from clean on this PC, seconds when nothing changed). `gradlew.bat :engine:build` alone still works for engine-only work.
- **History.** `git log -- engine` shows only the commits made after the import: git's path filtering cannot follow the engine's root-relative paths into `engine/`. The imported 601 commits are ancestors of the subtree merge — `git log 96dfe7f` lists them, and `git blame engine/src/…` still names the engine commit for each line — but `git log -- <an engine path>` stops at the import. Squashing would have lost the co-op commits' reasons.
- **Two `gradle.properties`.** Gradle reads only the root project's, so `engine/gradle.properties` is inert. Both carry the same SSL line; the root one is the one that counts.
- **Blast radius.** An engine change and its mod-side adapter can now land in one commit and one review, which is why the split existed for review discipline; that discipline is now a PR convention, not a repository boundary.
- **Licensing.** Unchanged: the engine is MIT (`engine/LICENSE`, `engine/THIRD-PARTY-NOTICES.md`), the game's source lines in both patch sets remain Gamatron AB's under its modding licence.
- **Docs.** `AGENTS.md`, `README.md`, this ADR and `docs/plan/build-setup.md` describe the single build. Older ADRs, `docs/archive/`, `docs/plan/HANDOFF.md` and the Workshop upload notes still mention the two repositories as history; `tools/twopc.py` and `tools/view11.py` still take `--mods-from` for the engine's built mod folder.

## Options rejected

- **A git submodule.** Keeps two repositories and adds a pin to bump; still needs a second checkout before the mod can compile, which is the cost this removes.
- **Squashing the import** into one "import engine" commit. Smaller history, but it drops the 601 engine commits and their messages, and makes a future bisect or blame across engine and mod impossible.
- **Copying the sources without history.** Same loss, and the engine's tests and rig would arrive as unexplained code.
- **Keeping the split and automating the two-repo build.** A script that builds a sibling checkout still needs the sibling checkout, its branch state and its `SOSDET_DIR`; the failure mode is exactly the one that is being retired.
