# 0017: One jar holds the engine and the multiplayer framework

Status: Accepted (owner, 2026-12-10). Amends [0007](0007-mod-compiles-against-engine-jar.md): the mod still compiles only against the engine jar, but that jar is now shipped inside ours. Builds on [0004](0004-engine-split.md) (the engine split), [0010](0010-mod-hooks-ship-in-script-jar.md) (hooks ship in the script jar) · **Superseded in part by [0018](0018-polis-is-one-repository.md)**: the engine now lives in this repository (`engine/`), so "Sources stay split" and "the manifest records both, from two repositories" no longer apply; the single jar, the compile-only engine jar, the merge and the duplicate-class check stand.

## Context

Today the engine (SOSDET) and the multiplayer mod are two mods: two subscriptions, two enables in the launcher, and every player must keep the pair in step. The 2026-12-09 playtest ran a mod jar from 30 November and an engine jar from the same day, missing a fix already merged in both repositories; the pairing failed silently because the game's file check only sees what each PC has installed.

The owner's direction (2026-12-10): the engine plus the multiplayer layer is one product, a framework; mods are built on top of it later. A single artifact is the platform.

## Decision

**The build ships one jar and one mod folder: the engine's classes and patches are merged into ours at packaging time.**

- **Sources stay split.** `Songs-of-Syx-Deterministic-Engine` and `Polis` keep their repositories, builds, tests and ownership rules. The engine remains a general deterministic engine (ADR 0004) and other mods may still build against it.
- **One artifact.** The Polis jar contains `sosdet/**`, the engine's patched game classes, `polis/**`, and our own patched game classes. One `_Info.txt`, one version, one same-files hash.
- **Compile-only stays.** The mod still compiles against the engine jar; the merge is a packaging step, never a source dependency. The engine jar is never committed.
- **Conflicts fail the build.** The build compares every entry of the engine jar with the mod's output and its patched classes; any class present in both with different bytes fails the build. It also fails if either side brings a game class the other already replaces (the one-owner rule of ADR 0010, now checked across the two repositories).
- **One engine only.** If the launcher's mod list contains a separate SOSDET mod as well as Polis, the game refuses to start multiplayer with a clear message. Two engine copies on the class path are worse than no engine: one wins silently.
- **The manifest records both.** `Implementation-Version` is the framework version; `Engine-Commit` and `Mod-Commit` are written from the two repositories, and the play log prints them.

## Consequences

- **Players:** one subscription, one enable, one version. A release pins the engine and the multiplayer layer together, so the mismatch that cost the 9 December session cannot happen.
- **Releases:** every release is a framework release; an engine change requires republishing Polis. The engine's standalone Workshop item is retired for players (it stays published for modders, with a note that it must not be enabled with Polis).
- **Debugging:** a desync now involves one jar; the play log's commit lines say which engine and which mod are running.
- **Patching:** the two patch sets are merged; the cross-repository conflict check replaces the informal "none of the 20 files" note in ADR 0010.
- **Licensing:** unchanged. The engine is MIT; the game's source lines in both patch sets remain Gamatron AB's, under its modding licence; nothing is sold.
- **AGENTS.md:** the line "Never shade, copy, or commit it" is narrowed to "never commit it or copy it into the source tree; the packaging step merges the built jar into the mod's build output".

## Options rejected

- **Two jars in one mod folder.** Would work (the launcher loads every jar in `V71/script`), but leaves two versions to keep in step and two artifacts to inspect; the owner asked for one jar.
- **Keeping two Workshop items.** Status quo; the failure mode above.
- **A monorepo.** Moves 50k lines for no build benefit; the split repositories carry different licences, tests and release cadence.
