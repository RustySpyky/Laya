package com.music.laya.desktop

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.Properties
import java.util.concurrent.ConcurrentHashMap
import java.util.prefs.AbstractPreferences
import java.util.prefs.Preferences

/**
 * Fork addition: `portable.txt` beside the launcher switches desktop state into
 * `data/` beside the app, the convention the Rust ytm-rs/Aeri/BitChord portable
 * builds use. Without the marker every path is exactly what upstream used.
 *
 * Explicit `XDG_*` environment overrides still win over portable mode, per root:
 * someone who set one meant it. Downloads have no XDG root, so portable mode
 * sends them to `data/downloads` instead of `~/Music/Laya`.
 */
internal object DesktopPortablePaths {

    const val MARKER = "portable.txt"

    /** The `data/` folder beside the launcher, or null when not portable. */
    val dataRoot: Path? by lazy { detectDataRoot(candidateDirs()) }

    val isPortable: Boolean get() = dataRoot != null

    /** `$XDG_CONFIG_HOME/laya`, portable `data/config/laya`, else `~/.config/laya`. */
    fun configDir(env: (String) -> String? = System::getenv): Path =
        root(env, "XDG_CONFIG_HOME", ".config", "config").resolve("laya")

    /** `$XDG_CACHE_HOME/laya/media`, portable `data/cache/laya/media`, else `~/.cache/laya/media`. */
    fun mediaCacheDir(env: (String) -> String? = System::getenv): Path =
        root(env, "XDG_CACHE_HOME", ".cache", "cache").resolve("laya").resolve("media")

    /** `$XDG_DATA_HOME/laya/analysis`, portable `data/share/laya/analysis`, else `~/.local/share/laya/analysis`. */
    fun analysisDir(env: (String) -> String? = System::getenv): Path =
        root(env, "XDG_DATA_HOME", ".local/share", "share").resolve("laya").resolve("analysis")

    /** `$XDG_STATE_HOME/laya`, portable `data/state/laya`, else `~/.local/state/laya`. */
    fun stateDir(env: (String) -> String? = System::getenv): Path =
        root(env, "XDG_STATE_HOME", ".local/state", "state").resolve("laya")

    /** Portable `data/downloads`, else `~/Music/Laya`. */
    fun downloadsDir(): Path =
        dataRoot?.resolve("downloads")
            ?: Path.of(System.getProperty("user.home"), "Music", "Laya")

    private fun root(
        env: (String) -> String?,
        envName: String,
        homeSuffix: String,
        portableName: String,
    ): Path {
        env(envName)?.takeIf(String::isNotBlank)?.let { return Path.of(it) }
        dataRoot?.let { return it.resolve(portableName) }
        return Path.of(System.getProperty("user.home"), *homeSuffix.split('/').toTypedArray())
    }

    /**
     * The preferences node [name]: the OS-backed store normally (the Windows
     * registry), a properties file under `data/preferences/` in portable mode,
     * so no settings leak into the registry from a portable copy. One shared
     * instance per node, because [DesktopPersistence] is built all over.
     */
    fun preferences(name: String): Preferences {
        val root = dataRoot ?: return Preferences.userRoot().node(name)
        return portableNodes.getOrPut(root.resolve("preferences").toString() + "|" + name) {
            PortablePreferences(root.resolve("preferences")).node(name)
        }
    }

    private val portableNodes = ConcurrentHashMap<String, Preferences>()

    /** First candidate holding the marker wins; its `data/` is the root. */
    internal fun detectDataRoot(candidates: List<Path>): Path? =
        candidates.firstOrNull { Files.isRegularFile(it.resolve(MARKER)) }?.resolve("data")

    /**
     * Where the marker may sit, most specific first: beside the running
     * executable (Windows app image `Laya/Laya.exe`, Linux binary), beside the
     * app folder the jars live in (`Laya/app/` jars -> `Laya/`), beside a macOS
     * `.app` bundle, then the working directory for dev runs.
     */
    private fun candidateDirs(): List<Path> {
        val dirs = LinkedHashSet<Path>()
        runCatching {
            ProcessHandle.current().info().command().orElse(null)
                ?.let { Path.of(it).toAbsolutePath().parent }
                ?.let(dirs::add)
        }
        runCatching {
            val location = DesktopPortablePaths::class.java.protectionDomain?.codeSource?.location
            if (location != null) {
                val code = Path.of(location.toURI()).toAbsolutePath()
                val parent = if (Files.isDirectory(code)) code else code.parent
                parent?.let(dirs::add)
                parent?.parent?.let(dirs::add)
            }
        }
        // macOS: .../Laya.app/Contents/MacOS/Laya -> marker beside Laya.app.
        dirs.toList().forEach { dir ->
            var up = dir
            repeat(3) {
                up = up.parent ?: return@repeat
                if (up.fileName?.toString()?.endsWith(".app") == true) {
                    up.parent?.let(dirs::add)
                }
            }
        }
        runCatching { dirs.add(Path.of(System.getProperty("user.dir")).toAbsolutePath()) }
        return dirs.toList()
    }
}

/**
 * A [Preferences] tree backed by one properties file per node under [dir],
 * written atomically on every change. Only what the desktop uses: string
 * values (typed accessors ride on top), chunked long values, flush, remove.
 */
private class PortablePreferences private constructor(
    parent: AbstractPreferences?,
    name: String,
    private val dir: Path,
) : AbstractPreferences(parent, name) {

    constructor(dir: Path) : this(null, "", dir)

    private val values = LinkedHashMap<String, String>()
    private val children = HashMap<String, PortablePreferences>()

    private val file: Path
        get() {
            val flat = absolutePath().trim('/').replace('/', '_')
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
            return dir.resolve((flat.ifBlank { "root" }) + ".properties")
        }

    init {
        runCatching {
            if (Files.isRegularFile(file)) {
                val properties = Properties()
                Files.newInputStream(file).use(properties::load)
                properties.stringPropertyNames().forEach { values[it] = properties.getProperty(it) }
            }
        }
    }

    @Synchronized
    override fun putSpi(key: String, value: String) {
        values[key] = value
        save()
    }

    @Synchronized
    override fun getSpi(key: String): String? = values[key]

    @Synchronized
    override fun removeSpi(key: String) {
        values.remove(key)
        save()
    }

    @Synchronized
    override fun removeNodeSpi() {
        values.clear()
        runCatching { Files.deleteIfExists(file) }
    }

    @Synchronized
    override fun keysSpi(): Array<String> = values.keys.toTypedArray()

    @Synchronized
    override fun childrenNamesSpi(): Array<String> = children.keys.toTypedArray()

    @Synchronized
    override fun childSpi(name: String): AbstractPreferences =
        children.getOrPut(name) { PortablePreferences(this, name, dir) }

    override fun syncSpi() = save()

    override fun flushSpi() = save()

    @Synchronized
    private fun save() {
        runCatching {
            Files.createDirectories(dir)
            val properties = Properties()
            values.forEach { (key, value) -> properties.setProperty(key, value) }
            val temp = dir.resolve(file.fileName.toString() + ".tmp")
            Files.newOutputStream(temp).use { properties.store(it, null) }
            runCatching {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            }.getOrElse {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING)
            }
        }
    }
}
