// Polis build (SOS-49).
//
// Reads the game from SOS_GAME_DIR and never copies game files into the
// repository. Output: build/mod/Polis, a Songs of Syx mod folder whose jar
// holds the mod's classes, the engine's classes and the game classes compiled
// from the mod's hooks (mod/patches, listed in docs/hooks.md). The launcher puts
// a mod's script jar ahead of SongsOfSyx.jar, so those classes replace the
// game's own. The engine (SOSDET) is one product with the mod: it lives in
// engine/ (ADR 0018), its jar is merged into ours at packaging time (ADR 0017),
// and the build fails if both jars ship the same class.

import java.io.IOException
import java.io.PrintWriter
import java.io.StringWriter
import java.net.URLClassLoader
import java.security.MessageDigest
import java.util.jar.Manifest
import java.util.zip.ZipFile

import org.gradle.api.file.DuplicatesStrategy

plugins {
    java
}

version = "1.0-beta.3"

repositories {
    mavenCentral()
}

sourceSets {
    main { java.setSrcDirs(listOf("mod/src/main/java")) }
    test { java.setSrcDirs(listOf("mod/src/test/java")) }
}

// ---------------------------------------------------------------- the game

/** SHA-256 of SongsOfSyx.jar, V71 build 71.94: the one game build the mod supports (AGENTS.md Project Facts). */
val pinnedGameJarSha256 = "6305987d9819fd8b9578193786ec124d910770a1c6d434252ab6f7a440b55cdd"

fun gameDir(): File {
    val path = providers.environmentVariable("SOS_GAME_DIR").orNull
        ?: throw GradleException("Polis: set SOS_GAME_DIR to the Songs of Syx folder (the one that holds SongsOfSyx.jar)")
    return file(path)
}

fun gameJar(): File = gameDir().resolve("SongsOfSyx.jar")

val verifyGameJar by tasks.registering {
    group = "verification"
    description = "Checks that SOS_GAME_DIR holds the pinned game build."
    doLast {
        val jar = gameJar()
        if (!jar.isFile) throw GradleException("Polis: no SongsOfSyx.jar in $jar")
        val sha = MessageDigest.getInstance("SHA-256").digest(jar.readBytes()).joinToString("") { "%02x".format(it) }
        if (sha != pinnedGameJarSha256) {
            throw GradleException("Polis: $jar is not Songs of Syx V71 build 71.94 (SHA-256 $sha, expected $pinnedGameJarSha256)")
        }
    }
}

// ---------------------------------------------------------------- the engine

/**
 * SOSDET's built mod jar, compiled against like the game jar (ADR 0007) and merged into ours at packaging time
 * (ADR 0017). The engine is a subproject of this repository (ADR 0018), never a checkout next to it.
 */
fun engineJar(): File =
    project(":engine").layout.buildDirectory.file("mod/SOSDET/V71/script/SOSDET.jar").get().asFile

val verifyEngineJar by tasks.registering {
    group = "verification"
    description = "Checks that the SOSDET jar the mod compiles against and merges exists."
    dependsOn(":engine:assembleMod")
    doLast {
        val jar = engineJar()
        if (!jar.isFile) {
            throw GradleException("Polis: no SOSDET jar at $jar; :engine:assembleMod should have built it")
        }
    }
}

/** The engine jar's manifest, read when the jar is packaged: the framework jar records the engine it carries. */
fun engineManifest(): Manifest = ZipFile(engineJar()).use { jar ->
    val entry = jar.getEntry("META-INF/MANIFEST.MF")
    if (entry == null) Manifest() else jar.getInputStream(entry).use { Manifest(it) }
}

/** A git command's trimmed output in [dir]'s repository; "unknown" when git is not installed or the folder is not a checkout. */
fun git(dir: File, vararg args: String): String {
    if (!dir.isDirectory) return "unknown"
    val process = try {
        ProcessBuilder(listOf("git", "-C", dir.absolutePath) + args).redirectErrorStream(true).start()
    } catch (e: IOException) {
        return "unknown" // a manifest value never blocks a build
    }
    val out = process.inputStream.bufferedReader().readText().trim()
    return if (process.waitFor() == 0 && out.isNotEmpty()) out else "unknown"
}

fun gitCommit(dir: File): String = git(dir, "rev-parse", "--short", "HEAD")

val ecjTool: Configuration by configurations.creating

dependencies {
    ecjTool("org.eclipse.jdt:ecj:3.40.0")
    compileOnly(files({ gameJar() }))
    compileOnly(files({ engineJar() }))
    // the engine's plain-Java types (DealBook) in the mod's view-model tests; the game jar stays out of them
    testImplementation(files({ engineJar() }))
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(21)
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
}

tasks.compileJava {
    dependsOn(verifyGameJar, verifyEngineJar)
}

// ---------------------------------------------------------------- hooks (docs/hooks.md)

val patchesDir = layout.projectDirectory.dir("mod/patches")
val patchedSourceDir = layout.buildDirectory.dir("patched-src")
val gamePatchClassesDir = layout.buildDirectory.dir("classes/game-patches")

fun patchFiles(): List<File> =
    patchesDir.asFile.listFiles { f -> f.name.endsWith(".patch") }?.sortedBy { it.name } ?: emptyList()

/** Game files a patch changes, relative to the source root (its "+++ b/..." lines). */
fun touchedFiles(patch: File): List<String> = patch.readLines()
    .filter { it.startsWith("+++ ") }
    .map { line ->
        val path = line.removePrefix("+++ ").substringBefore('\t').trim()
        if (!path.startsWith("b/")) throw GradleException("Polis: ${patch.name}: '$path' needs an a/ b/ path relative to the game source")
        path.removePrefix("b/")
    }

val applyPatches by tasks.registering {
    description = "Copies the game files the hooks touch to build/patched-src and applies mod/patches there."
    dependsOn(verifyGameJar, ":engine:gameSources")
    val gameSources = project(":engine").layout.buildDirectory.dir("game-sources")
    inputs.dir(gameSources)
    inputs.files(fileTree(patchesDir) { include("*.patch") })
    outputs.dir(patchedSourceDir)
    doLast {
        val src = gameSources.get().asFile
        val dest = patchedSourceDir.get().asFile
        dest.deleteRecursively()
        dest.mkdirs()
        val owner = sortedMapOf<String, String>()
        for (patch in patchFiles()) {
            for (path in touchedFiles(patch)) {
                owner.put(path, patch.name)?.let { throw GradleException("Polis: $path is changed by both $it and ${patch.name}") }
                val from = src.resolve(path)
                if (!from.isFile) throw GradleException("Polis: ${patch.name} changes $path, which is not in the game source $src")
                from.copyTo(dest.resolve(path))
            }
        }
        for (patch in patchFiles()) {
            val builder = ProcessBuilder("git", "apply", "--ignore-space-change", "--whitespace=nowarn", patch.absolutePath)
                .directory(dest).redirectErrorStream(true)
            // build/ lies inside this repository; inside a repository git apply skips paths that aren't the
            // repository's own, without an error. Stop git from finding it, so the patch applies to dest.
            builder.environment()["GIT_CEILING_DIRECTORIES"] = dest.parentFile.absolutePath
            val process = builder.start()
            val output = process.inputStream.bufferedReader().readText()
            if (process.waitFor() != 0) throw GradleException("Polis: ${patch.name} no longer applies to the game source:\n$output")
        }
        for ((path, patch) in owner) {
            if (dest.resolve(path).readBytes().contentEquals(src.resolve(path).readBytes())) {
                throw GradleException("Polis: $patch left $path unchanged; it did not apply")
            }
        }
    }
}

/** ECJ 3.40.0 with the flags the engine uses for game source (SOSDET ADR 0001), run inside the build JVM. */
fun ecj(release: String, classpath: List<File>, sources: List<File>, dest: File) {
    if (sources.isEmpty()) return
    dest.mkdirs()
    val args = listOf("--release", release, "-g", "-preserveAllLocals", "-encoding", "UTF-8", "-nowarn", "-proc:none",
        "-cp", classpath.joinToString(File.pathSeparator) { it.absolutePath }, "-d", dest.absolutePath) +
        sources.map { it.absolutePath }
    val log = StringWriter()
    URLClassLoader(ecjTool.files.map { it.toURI().toURL() }.toTypedArray(), ClassLoader.getPlatformClassLoader()).use { loader ->
        val compiler = loader.loadClass("org.eclipse.jdt.core.compiler.batch.BatchCompiler")
        val progress = loader.loadClass("org.eclipse.jdt.core.compiler.CompilationProgress")
        val compile = compiler.getMethod("compile", Array<String>::class.java, PrintWriter::class.java, PrintWriter::class.java, progress)
        val out = PrintWriter(log)
        val ok = compile.invoke(null, args.toTypedArray(), out, out, null) as Boolean
        out.flush()
        if (!ok) throw GradleException("Polis: ECJ failed at --release $release:\n$log")
    }
}

fun classesUnder(dir: File): Map<String, File> =
    if (!dir.isDirectory) emptyMap()
    else dir.walkTopDown().filter { it.isFile && it.name.endsWith(".class") }.associateBy { it.relativeTo(dir).invariantSeparatorsPath }

val compileGamePatches by tasks.registering {
    description = "Compiles the patched game files with ECJ at the shipped class level (16), against the game, the mod and the engine."
    dependsOn(applyPatches, tasks.compileJava)
    inputs.dir(patchedSourceDir)
    inputs.files(sourceSets.main.get().output.classesDirs)
    outputs.dir(gamePatchClassesDir)
    doLast {
        val out = gamePatchClassesDir.get().asFile
        out.deleteRecursively()
        out.mkdirs()
        val sources = patchedSourceDir.get().asFile.walkTopDown().filter { it.isFile && it.name.endsWith(".java") }.toList()
        // The engine jar is on the class path: M12's merged trade settings call sosdet.game.cmd.Laws, as SOSDET's own
        // copy of those two game files does.
        ecj("16", sourceSets.main.get().output.classesDirs.files.toList() + gameJar() + engineJar(), sources, out)
        // Ship only the classes a hook changed; the game's own copies serve for the rest (as in SOSDET).
        ZipFile(gameJar()).use { jar ->
            classesUnder(out).forEach { (name, file) ->
                val entry = jar.getEntry(name)
                if (entry != null && jar.getInputStream(entry).use { it.readBytes() }.contentEquals(file.readBytes())) file.delete()
            }
        }
    }
}

// ---------------------------------------------------------------- the mod

/**
 * Mod classes live in package polis; the adapter classes that need package-private game members sit in the game's
 * packages, named Mp*: menu (the lobby screens), view/world/generator (the map step's panel) and view/sett/ui/minimap.
 */
fun isModClass(path: String) = path.startsWith("polis/") || path.startsWith("menu/Mp") || path.startsWith("view/world/generator/Mp") ||
    path.startsWith("view/sett/ui/minimap/Mp")

tasks.jar {
    description = "The framework's script jar: Polis classes, the engine's classes and both patch sets' game classes."
    dependsOn(compileGamePatches, verifyEngineJar)
    archiveFileName.set("Polis.jar")
    // A class shipped by both jars is a one-owner violation across the engine's patch set and ours (ADR 0010, ADR
    // 0017), so the merge fails rather than letting the launcher's order pick a winner.
    duplicatesStrategy = DuplicatesStrategy.FAIL
    from(gamePatchClassesDir)
    from({ zipTree(engineJar()) }) {
        exclude("META-INF/**")
    }
    manifest {
        attributes(
            "Implementation-Title" to "Polis",
            "Implementation-Version" to project.version,
        )
    }
    doFirst {
        // The engine jar exists only after :engine:assembleMod (verifyEngineJar, above) has run, so its manifest is read
        // here rather than while the task is configured: a fresh checkout must build with one command (ADR 0018).
        val engine = engineManifest()
        manifest.attributes(
            "Engine-Title" to (engine.mainAttributes.getValue("Implementation-Title") ?: "unknown"),
            "Engine-Version" to (engine.mainAttributes.getValue("Implementation-Version") ?: "unknown"),
            // one repository since ADR 0018: the engine's commit is the last one that changed its sources, patch set or
            // build file, so an engine doc edit does not read as a new engine in the play log.
            "Engine-Commit" to git(rootDir, "log", "-1", "--format=%h", "--",
                "engine/src", "engine/patches", "engine/build.gradle.kts"),
            "Mod-Commit" to gitCommit(rootDir),
        )
        sourceSets.main.get().output.classesDirs.forEach { dir ->
            classesUnder(dir).keys.filterNot(::isModClass).takeIf { it.isNotEmpty() }?.let {
                throw GradleException("Polis: mod classes outside polis/, menu/Mp* and view/world/generator/Mp*: $it")
            }
        }
    }
}

val checkJar by tasks.registering {
    group = "verification"
    description = "Checks that the jar holds only Polis classes, the engine's classes and the game classes the two patch sets replace (AGENTS.md packaging rule)."
    dependsOn(tasks.jar)
    doLast {
        val hooked = classesUnder(gamePatchClassesDir.get().asFile).keys
        val engine = ZipFile(engineJar()).use { jar ->
            jar.entries().asSequence().map { it.name }.filter { it.endsWith(".class") }.toSet()
        }
        ZipFile(tasks.jar.get().archiveFile.get().asFile).use { jar ->
            val wrong = jar.entries().asSequence().map { it.name }
                .filter { it.endsWith(".class") && !it.startsWith("sosdet/") && it !in engine && !isModClass(it) && it !in hooked }
                .toList()
            if (wrong.isNotEmpty()) throw GradleException("Polis: unexpected classes in the mod jar: $wrong")
        }
    }
}

tasks.check {
    dependsOn(checkJar, ":engine:check")
}

val modInfo by tasks.registering {
    description = "Writes the mod's _Info.txt."
    val file = layout.buildDirectory.file("mod-info/_Info.txt")
    val version = project.version.toString()
    inputs.property("version", version)
    outputs.file(file)
    doLast {
        file.get().asFile.writeText(
            """
            VERSION: "$version",
            NAME: "Polis",
            DESC: "Co-op for Songs of Syx: two to eight players run one settlement together, the same city on every PC, tick for tick.",
            AUTHOR: "Stonefletcher Productions",
            INFO: "https://github.com/Stonefletcher-Productions-LLC/Polis",
            """.trimIndent() + "\n")
    }
}

val modDir = layout.buildDirectory.dir("mod/Polis")

val assembleMod by tasks.registering(Sync::class) {
    group = "build"
    description = "Assembles the mod folder build/mod/Polis (_Info.txt, V71/script/Polis.jar)."
    from(modInfo)
    from(tasks.jar) { into("V71/script") }
    into(modDir)
}

val cutenessPackDir = layout.projectDirectory.dir("companions/cuteness-pack")

val compileCutenessPack by tasks.registering(JavaCompile::class) {
    dependsOn(verifyGameJar)
    source(cutenessPackDir.dir("src/main/java"))
    classpath = files({ gameJar() })
    destinationDirectory.set(layout.buildDirectory.dir("classes/cuteness-pack"))
}

val cutenessPackJar by tasks.registering(Jar::class) {
    from(compileCutenessPack)
    archiveFileName.set("CutenessPack.jar")
    destinationDirectory.set(layout.buildDirectory.dir("cuteness-pack"))
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

val assembleCutenessPack by tasks.registering(Sync::class) {
    group = "build"
    description = "Assembles the standalone Cuteness Pack in build/mod/CutenessPack."
    from(cutenessPackDir.dir("CutenessPack"))
    from(cutenessPackJar) { into("V71/script") }
    into(layout.buildDirectory.dir("mod/CutenessPack"))
}

tasks.assemble {
    dependsOn(assembleMod, assembleCutenessPack)
}

// One project since ADR 0018: the whole build covers the engine too.
tasks.build {
    dependsOn(":engine:build")
}

tasks.clean {
    dependsOn(":engine:clean")
}

tasks.test {
    useJUnitPlatform()
    dependsOn(":engine:test")
}

// ---------------------------------------------------------------- dev install

fun installedModDir(): File {
    val appData = providers.environmentVariable("APPDATA").orNull ?: throw GradleException("Polis: APPDATA is not set")
    return file(appData).resolve("songsofsyx/mods/Polis")
}

val installMod by tasks.registering(Sync::class) {
    group = "dev"
    description = "Copies the mod to %APPDATA%\\songsofsyx\\mods\\Polis. Enable it in the game's launcher."
    from(assembleMod)
    into({ installedModDir() })
}

val uninstallMod by tasks.registering(Delete::class) {
    group = "dev"
    description = "Removes the mod from %APPDATA%\\songsofsyx\\mods\\Polis."
    delete({ installedModDir() })
}
