package dev.abdulsamad.unbutton.update

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class GitHubReleasesTest {
    private val releases = "https://github.com/abdulsamad/unbutton/releases"

    @Test fun `reads the version from the release address`() =
        assertEquals(AppVersion(0, 2, 0), GitHubReleases.versionFrom("$releases/tag/v0.2.0"))

    @Test fun `no release yet`() = assertNull(GitHubReleases.versionFrom(releases))

    @Test fun `refuses anything else`() = listOf(
        null,
        "",
        "https://github.com/login",
        "https://example.com/abdulsamad/unbutton/releases/tag/v9.0.0",
        "$releases/tag/v1.0.0-beta",
        "$releases/tag/v1.0.0/../../other",
    ).forEach { assertThrows(IOException::class.java) { GitHubReleases.versionFrom(it) } }
}
