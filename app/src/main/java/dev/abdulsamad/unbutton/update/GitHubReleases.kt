package dev.abdulsamad.unbutton.update

import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * The only code in Unbutton that uses the internet. It reads the newest version number and
 * downloads that version, both from GitHub. Nothing about the user or phone is sent. Call it
 * off the main thread.
 */
object GitHubReleases {
    private const val RELEASES = "https://github.com/abdulsamad/unbutton/releases"
    private const val TIMEOUT_MS = 15_000
    private const val MAX_BYTES = 50_000_000L

    /** The newest published version, or null if there is none yet. */
    fun latest(): AppVersion? = request("$RELEASES/latest") {
        // GitHub answers with a redirect to the newest release, so no page has to be loaded.
        requestMethod = "HEAD"
        instanceFollowRedirects = false
        if (responseCode != HttpURLConnection.HTTP_MOVED_TEMP) throw IOException("Unexpected response $responseCode")
        versionFrom(getHeaderField("Location"))
    }

    /** Passes the APK of [version] and its size in bytes to [read]. */
    fun download(version: AppVersion, read: (InputStream, Long) -> Unit) =
        request("$RELEASES/download/v$version/unbutton.apk") {
            setRequestProperty("Accept-Encoding", "identity")
            if (responseCode != HttpURLConnection.HTTP_OK) throw IOException("Unexpected response $responseCode")
            if (contentLengthLong !in 1..MAX_BYTES) throw IOException("Unexpected size $contentLengthLong")
            inputStream.use { read(it, contentLengthLong) }
        }

    internal fun versionFrom(location: String?): AppVersion? {
        if (location == RELEASES) return null
        return location?.takeIf { it.startsWith("$RELEASES/tag/v") }
            ?.let { AppVersion.parse(it.removePrefix("$RELEASES/tag/v")) }
            ?: throw IOException("Unexpected address")
    }

    private fun <T> request(url: String, block: HttpURLConnection.() -> T): T {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            // Android's default would name the phone model and Android version.
            connection.setRequestProperty("User-Agent", "Unbutton")
            connection.block()
        } finally {
            connection.disconnect()
        }
    }
}
