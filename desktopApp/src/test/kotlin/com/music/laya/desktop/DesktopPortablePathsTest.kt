package com.music.laya.desktop

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Fork addition: `portable.txt` beside the launcher, `data/` beside the app. */
class DesktopPortablePathsTest {

    @Test
    fun markerBesideLauncherSelectsDataFolderBesideIt() {
        val launcher = Files.createTempDirectory("laya-portable-test")
        try {
            assertNull(DesktopPortablePaths.detectDataRoot(listOf(launcher)))
            Files.writeString(launcher.resolve(DesktopPortablePaths.MARKER), "")
            assertEquals(
                launcher.resolve("data"),
                DesktopPortablePaths.detectDataRoot(listOf(launcher)),
            )
        } finally {
            launcher.toFile().deleteRecursively()
        }
    }

    @Test
    fun firstCandidateWithMarkerWins() {
        val bare = Files.createTempDirectory("laya-bare-test")
        val marked = Files.createTempDirectory("laya-marked-test")
        try {
            Files.writeString(marked.resolve(DesktopPortablePaths.MARKER), "")
            assertEquals(
                marked.resolve("data"),
                DesktopPortablePaths.detectDataRoot(listOf(bare, marked)),
            )
        } finally {
            bare.toFile().deleteRecursively()
            marked.toFile().deleteRecursively()
        }
    }

    @Test
    fun explicitXdgOverrideBeatsPortableAndProfile() {
        val env = { name: String -> if (name == "XDG_CONFIG_HOME") "/tmp/xdg-config" else null }
        assertEquals(
            java.nio.file.Path.of("/tmp/xdg-config", "laya"),
            DesktopPortablePaths.configDir(env),
        )
        val media = DesktopPortablePaths.mediaCacheDir { null }
        assertEquals("media", media.fileName.toString())
        assertEquals("laya", media.parent.fileName.toString())
    }
}
