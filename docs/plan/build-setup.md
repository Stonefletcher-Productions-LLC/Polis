# Build setup on a fresh Windows PC

Proven on 2026-12-09 on Alex's PC; rebuilt for the single repository on 2026-12-10 (ADR 0018). One
Gradle project builds everything:

| Part | Path in the repository | Gradle project |
| --- | --- | --- |
| Engine (SOSDET) | `engine/` | `:engine` |
| Mod | `mod/` | the root project |

Repository: `github.com/Stonefletcher-Productions-LLC/Polis`. It builds with the Gradle 8.14.3 wrapper
(pinned by `gradle-wrapper.properties`, checksum verified) and compiles at `--release 21`. The root
build builds the engine's jar first and then compiles the mod against it; there is no second checkout
and no `SOSDET_DIR`.

## 1. Game

The game must already be installed. Its jar and its bundled JRE are used by the build:

- Game folder: `D:\SteamLibrary\steamapps\common\Songs of Syx`
- `SongsOfSyx.jar`: present, V71 build 71.94 (SHA-256 checked by `verifyGameJar`)
- Patch source: `info/source/SongsOfSyx-sources.jar`, extracted by `:engine:gameSources` into `engine/build/game-sources/`. Its `game/VERSION.java` reports 71.94. The loose `info/SongsOfSyx-sources/` directory can still contain 71.44.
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

Notes:

- `SOS_GAME_DIR` must be the folder that directly holds `SongsOfSyx.jar`.
- The build reads the pinned game jar and the version-matched source archive. There is no `SOSDET_DIR`: the engine is in `engine/` and `:engine:assembleMod`
  builds the jar the mod compiles against.
- Put `F:\Tools\jdk21\bin` on `PATH` too, otherwise a `java` on `PATH` may not match `JAVA_HOME`.
- No machine-wide changes were needed; per-session environment variables are enough.

The Gradle distribution itself lives in `%USERPROFILE%\.gradle\wrapper\dists\gradle-8.14.3-bin`
(Gradle downloads it on first use; no separate install).

## 4. Build

```powershell
# Run from the root of the Polis worktree.
$env:JAVA_HOME    = 'F:\Tools\jdk21'
$env:SOS_GAME_DIR = 'D:\SteamLibrary\steamapps\common\Songs of Syx'
$env:PATH = "F:\Tools\jdk21\bin;$env:PATH"

.\gradlew.bat clean build --console=plain
```

One command builds and checks both parts, in this order: the engine (`:engine:compileJava`,
`verifyGameJar`, `gameSources`, `applyPatches`, `compileGamePatches`, `jar`, `assembleMod`), the mod
(`applyPatches`, `compileGamePatches`, `jar`, `checkJar`), the engine's rig (`:engine:assembleRig`),
both test sets, and the engine's four verification tasks (`verifyUntouched`, `fullRebuildCheck`,
`staticDrawCheck`, `menuSafetyCheck`).

2026-12-10 baseline, from clean: `BUILD SUCCESSFUL`, exit 0, 33 tasks executed. Two clean runs on this PC
took **5 min 53 s** and **8 min 39 s** wall clock (the second with the PC busy; the daemon is warm by then).
A second `build` with nothing changed is seconds. `:engine:build` alone builds only the engine;
`gradlew.bat :engine:assembleMod` just produces the jar.

Artifacts:

| Property | Path | Size |
| --- | --- | --- |
| Engine mod (compile-only input, also the modders' item) | `engine\build\mod\SOSDET\V71\script\SOSDET.jar` | 3,497,692 bytes |
| Framework mod | `build\mod\Polis\V71\script\Polis.jar` | 4,753,884 bytes |

The engine jar is not committed. The framework jar holds `sosdet/**` (232 class files), `polis/**`
(267), and the game classes the two patch sets replace (2,127); its manifest records
`Implementation-Version`, `Engine-Title`/`Engine-Version`, `Engine-Commit` (the last commit that changed the
engine's sources, patch set or build file) and `Mod-Commit` (`HEAD`).

## 5. Tests

```powershell
.\gradlew.bat test --console=plain
```

That runs the engine's tests and the mod's (the root `test` depends on `:engine:test`).

| Test set | Results | Where |
| --- | --- | --- |
| Mod | **442 tests, 0 failures, 0 errors, 0 skipped** (60 suites) | `build\test-results\test\*.xml` |
| Engine | **517 tests, 0 failures, 0 errors, 0 skipped** (64 suites) | `engine\build\test-results\test\*.xml` |

## 6. First-time gotchas

- `SOS_GAME_DIR` unset → Gradle fails with `Polis: set SOS_GAME_DIR to the Songs of Syx folder …`
  (the engine's message says `SOSDET:` for the same variable).
- The first build compiles the whole untouched game source (`:engine:fullRebuildCheck`, about two
  minutes) to prove the toolchain rebuilds the shipped classes byte for byte. Later builds reuse it
  until the game jar or the source changes.
- `JAVA_HOME` unset → the wrapper cannot find a JVM; set it to the JDK, not the game's `jre` folder.
- SSL: Windows antivirus HTTPS scanning (e.g. Avast Web Shield) can re-sign downloads, so
  `gradle.properties` sets `systemProp.javax.net.ssl.trustStoreType=Windows-ROOT`. Keep that line on
  Windows; on macOS/Linux override it in `~/.gradle/gradle.properties` (PKCS12). Gradle reads only the
  root `gradle.properties`; `engine/gradle.properties` is inert.
- Build output is large; keep Gradle caches and build folders on E:/F:, not C:.

## 7. Reproduce on another PC (checklist)

1. Install the game (Steam) and note the folder holding `SongsOfSyx.jar`.
2. Clone `github.com/Stonefletcher-Productions-LLC/Polis` (the engine comes with it).
3. Install Temurin JDK 21 to a tools drive, verify `javac -version` reports 21.
4. Set `JAVA_HOME` and `SOS_GAME_DIR` and prepend the JDK to `PATH`.
5. `gradlew.bat build`; confirm `build\mod\Polis\V71\script\Polis.jar` exists.
6. Expect: compile clean, 442 mod tests and 517 engine tests passing, no source edits required.

## 8. Status at time of write

Toolchain works end to end on this PC from a clean checkout. Nothing in the repository was modified to
make the build pass. The 2026-12-10 run was on `framework/monorepo` with the engine imported as a
subtree at `96dfe7f` ([ADR 0018](../decisions/0018-polis-is-one-repository.md)); the engine jar it
produced (3,497,692 bytes) is the same size as the one the standalone repository built on 2026-12-09.
