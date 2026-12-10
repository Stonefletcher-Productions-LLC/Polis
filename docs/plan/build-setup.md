# Build setup on a fresh Windows PC

Proven on 2026-12-09 on Alex's PC. Two Gradle projects are involved:

| Project | Path | Repository |
| --- | --- | --- |
| Engine (SOSDET) | `E:\GameModding\Songs-of-Syx-Deterministic-Engine` | `github.com/Stonefletcher-Productions-LLC/Songs-of-Syx-Deterministic-Engine` |
| Mod | `E:\Other_DevWork\SoSMP\SOSGSGMP` | `github.com/Stonefletcher-Productions-LLC/Polis` |

Both build with the Gradle 8.14.3 wrapper (pinned by `gradle-wrapper.properties`, checksum verified) and
compile at `--release 21`. The mod compiles against the engine's built jar, so **the engine is built first**.

## 1. Game

The game must already be installed. Its jar and its bundled JRE are used by the build:

- Game folder: `D:\SteamLibrary\steamapps\common\Songs of Syx`
- `SongsOfSyx.jar`: present, V71 build 71.44 (checked by the `verifyGameJar` task)
- Bundled JRE (`jre\release`): `Eclipse Adoptium / Temurin-21.0.11+10`, x86_64, `IMAGE_TYPE="JRE"` (no `javac`)

The bundled JRE is not a JDK, so a separate JDK is required.

## 2. JDK (Eclipse Temurin 21)

Installed to `F:\Tools\jdk21` (F: is the tools drive). Nothing was installed on C:.

```powershell
# Resolve the current JDK 21 Windows x64 archive from the Adoptium API
$r = Invoke-RestMethod "https://api.adoptium.net/v3/assets/latest/21/hotspot?architecture=x64&image_type=jdk&os=windows&vendor=eclipse"
$r.binary.package.link       # direct archive URL
$r.binary.package.checksum   # SHA-256
```

- Archive: `OpenJDK21U-jdk_x64_windows_hotspot_21.0.13.1_2.zip`
- Source: `https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jdk_x64_windows_hotspot_21.0.13.1_2.zip`
- Size: 205,447,663 bytes
- SHA-256: `bbebea1469996b276683c9299c227b294f85c847039c82633218186a4ad4fbf2` (matched the API value)
- Build: `Temurin-21.0.13.1+2` (build date 2026-11-17)

```powershell
New-Item -ItemType Directory -Force -Path F:\Tools\downloads | Out-Null
Invoke-WebRequest -Uri "<archive URL from above>" -OutFile F:\Tools\downloads\jdk21.zip
(Get-FileHash F:\Tools\downloads\jdk21.zip -Algorithm SHA256).Hash.ToLower()   # must equal the checksum
Expand-Archive -Path F:\Tools\downloads\jdk21.zip -DestinationPath F:\Tools\jdk21-tmp -Force
# The archive contains one top-level folder; move its contents to the final path.
Move-Item F:\Tools\jdk21-tmp\jdk-21.0.13.1+2 F:\Tools\jdk21
Remove-Item F:\Tools\jdk21-tmp -Recurse -Force
F:\Tools\jdk21\bin\javac.exe -version
```

Verified output: `javac 21.0.13.1`, and `java.home = F:\Tools\jdk21`, `java.version = 21.0.13.1`.

Any JDK 21 (or newer) works; this exact archive is what the baseline used. The game's bundled JRE is
21.0.11, and `--release 21` keeps the output compatible with it. Do not raise `--release`.

## 3. Environment variables

Set these in the shell that runs Gradle (or permanently with `setx` / System Properties):

| Variable | Value |
| --- | --- |
| `JAVA_HOME` | `F:\Tools\jdk21` |
| `SOS_GAME_DIR` | `D:\SteamLibrary\steamapps\common\Songs of Syx` |
| `SOSDET_DIR` | `E:\GameModding\Songs-of-Syx-Deterministic-Engine` |

Notes:

- `SOS_GAME_DIR` must be the folder that directly holds `SongsOfSyx.jar`.
- `SOSDET_DIR` names the engine repository; the mod looks for
  `<SOSDET_DIR>\build\mod\SOSDET\V71\script\SOSDET.jar`. It defaults to `..\SOSDET` next to the repo,
  which does not apply on this PC, so it must be set.
- Put `F:\Tools\jdk21\bin` on `PATH` too, otherwise a `java` on `PATH` may not match `JAVA_HOME`.
- No machine-wide changes were needed; per-session environment variables are enough.

The Gradle distribution itself lives in `%USERPROFILE%\.gradle\wrapper\dists\gradle-8.14.3-bin`
(Gradle downloads it on first use; no separate install).

## 4. Engine: check out and build

The engine's local `main` can be stale; bring it up to date before building, because the mod compiles
against the engine jar. Only fast-forward, and only when the tree is clean:

```powershell
cd E:\GameModding\Songs-of-Syx-Deterministic-Engine
git status --porcelain          # must be empty; if not, stop and report
git fetch origin
git merge --ff-only origin/main
```

Baseline: local `main` was at `8c77808` and was fast-forwarded to `origin/main` = **`96dfe7f`**
("Merge pull request #21 … fix/tools-equip-target", 79 files changed). Note: the hand-off named
`e05a8da` as `origin/main`; by the time of this run `origin/main` had moved on to `96dfe7f`.
`8c77808` is an ancestor of both, so the fast-forward was clean.

Build:

```powershell
cd E:\GameModding\Songs-of-Syx-Deterministic-Engine
$env:JAVA_HOME  = 'F:\Tools\jdk21'
$env:SOS_GAME_DIR = 'D:\SteamLibrary\steamapps\common\Songs of Syx'
$env:PATH = "F:\Tools\jdk21\bin;$env:PATH"
.\gradlew.bat assemble --console=plain
```

Result: `BUILD SUCCESSFUL`, exit 0, **65.9 s** wall clock (includes Gradle daemon start;
14 tasks executed: `compileJava`, `verifyGameJar`, `applyPatches`, `compileGamePatches`, `jar`,
`assembleMod`, `compileRigJava`, `assembleRig`, …).

Artifact:

| Property | Value |
| --- | --- |
| Path | `E:\GameModding\Songs-of-Syx-Deterministic-Engine\build\mod\SOSDET\V71\script\SOSDET.jar` |
| Size | 3,497,692 bytes |
| Timestamp | 2026-12-09 23:47:18 (local) |

This jar is the engine's built mod and is `compileOnly` for the mod. It is never committed.

## 5. Mod: compile and test

```powershell
cd E:\Other_DevWork\SoSMP\SOSGSGMP
$env:JAVA_HOME    = 'F:\Tools\jdk21'
$env:SOS_GAME_DIR = 'D:\SteamLibrary\steamapps\common\Songs of Syx'
$env:SOSDET_DIR   = 'E:\GameModding\Songs-of-Syx-Deterministic-Engine'
$env:PATH = "F:\Tools\jdk21\bin;$env:PATH"

.\gradlew.bat compileJava --console=plain
.\gradlew.bat test --console=plain
```

Baseline commit: `6eae011` (`main`), source tree clean.

| Step | Result | Wall clock |
| --- | --- | --- |
| `compileJava` | `BUILD SUCCESSFUL`, exit 0 (582 class files) | 10.5 s |
| `test` | `BUILD SUCCESSFUL`, exit 0 | 104.3 s |

Test results, summed from `build\test-results\test\*.xml` (60 suite files):

- **440 tests, 0 failures, 0 errors, 0 skipped**

## 6. First-time gotchas

- `SOS_GAME_DIR` unset → Gradle fails with `SOSGSGMP: set SOS_GAME_DIR to the Songs of Syx folder …`.
- `SOSDET_DIR` wrong or engine not built → `SOSGSGMP: no SOSDET jar at <path>; build SOSDET first`.
- `JAVA_HOME` unset → the wrapper cannot find a JVM; set it to the JDK, not the game's `jre` folder.
- SSL: Windows antivirus HTTPS scanning (e.g. Avast Web Shield) can re-sign downloads, so the engine's
  `gradle.properties` sets `systemProp.javax.net.ssl.trustStoreType=Windows-ROOT`. Keep that line on
  Windows; on macOS/Linux override it in `~/.gradle/gradle.properties` (PKCS12).
- Build output is large; keep Gradle caches and build folders on E:/F:, not C:.

## 7. Reproduce on another PC (checklist)

1. Install the game (Steam) and note the folder holding `SongsOfSyx.jar`.
2. Clone the engine repo and set it to `main` (fast-forwarding to `origin/main`).
3. Install Temurin JDK 21 to a tools drive, verify `javac -version` reports 21.
4. Set `JAVA_HOME`, `SOS_GAME_DIR`, `SOSDET_DIR` and prepend the JDK to `PATH`.
5. `gradlew.bat assemble` in the engine; confirm `build\mod\SOSDET\V71\script\SOSDET.jar` exists.
6. `gradlew.bat compileJava` then `gradlew.bat test` in the mod.
7. Expect: compile clean, 440 tests passing, no source edits required.

## 8. Status at time of write

Toolchain works end to end on this PC from a clean checkout. Nothing in the repository was modified to
make the build pass. Two unrelated working-tree changes were present but not made by this setup
(`README.md` modified, untracked `docs\assets\` and `docs\brand\`); source did not depend on them and
the baseline above was taken with `src` clean at `6eae011`.
