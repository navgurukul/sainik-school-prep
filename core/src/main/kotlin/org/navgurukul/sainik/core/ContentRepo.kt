package org.navgurukul.sainik.core

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * The app's content: CSV files that ship inside the app, optionally refreshed from a published Google Sheet.
 *
 * A refresh replaces all the files together or none of them. It only counts if every file downloads and [isGood]
 * accepts the whole set, so a broken, empty or half-saved sheet never replaces content that works.
 *
 * @param dir where downloaded content is kept (the app's private files folder)
 * @param appVersion downloads made by another version of the app are ignored: an update may bring newer content
 * @param bundled reads a file that ships inside the app
 * @param isGood checks a full set of files (name to text); use the same checks as the unit tests
 */
class ContentRepo(
    private val dir: File,
    private val appVersion: String,
    private val names: List<String>,
    private val bundled: (String) -> String,
    private val isGood: (Map<String, String>) -> Boolean,
    private val fetch: (String) -> String = ::download,
) {
    private val live = File(dir, "live")
    private val old = File(dir, "old")
    private val next = File(dir, "next")

    /** The newest good content: the last download if there is one, otherwise what shipped with the app. */
    fun load(): Map<String, String> = saved(live) ?: saved(old) ?: names.associateWith(bundled)

    /** Downloads every file from [urls] (name to address). True if new content was saved. Call off the main thread. */
    @Synchronized
    fun refresh(urls: Map<String, String>): Boolean {
        if (!urls.keys.containsAll(names)) return false
        return try {
            val fresh = names.associateWith { fetch(urls.getValue(it)) }
            if (!good(fresh) || fresh == load()) return false
            next.deleteRecursively()
            if (!next.mkdirs()) return false
            fresh.forEach { (name, text) -> File(next, name).writeText(text) }
            File(next, STAMP).writeText(appVersion)
            swap()
        } catch (e: IOException) {
            false // offline, or the phone is full: keep what we have
        }
    }

    /** Moves the new files into place. If the app dies in between, [load] still finds the old copy. */
    private fun swap(): Boolean {
        if (live.exists()) {
            old.deleteRecursively()
            if (!live.renameTo(old)) return false
        }
        if (!next.renameTo(live)) {
            old.renameTo(live)
            return false
        }
        old.deleteRecursively()
        return true
    }

    private fun saved(from: File): Map<String, String>? = try {
        if (File(from, STAMP).takeIf { it.exists() }?.readText() != appVersion) null
        else names.associateWith { File(from, it).readText() }.takeIf(::good)
    } catch (e: IOException) {
        null
    }

    private fun good(files: Map<String, String>) = runCatching { isGood(files) }.getOrDefault(false)

    companion object {
        private const val STAMP = "app-version"
        const val MAX_BYTES = 5_000_000

        /** Reads a small text file over https. Anything but a plain 200 answer is an error. */
        fun download(address: String): String {
            val url = URL(address)
            if (url.protocol != "https") throw IOException("Content must come over https")
            val c = url.openConnection() as HttpURLConnection
            c.connectTimeout = 10_000
            c.readTimeout = 15_000
            try {
                if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
                // Google answers a sheet that isn't published with a sign-in page and a 200.
                if (c.contentType.orEmpty().startsWith("text/html")) throw IOException("Got a web page, not a CSV file")
                val out = java.io.ByteArrayOutputStream()
                c.inputStream.use { input ->
                    val buffer = ByteArray(16_384)
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        if (out.size() > MAX_BYTES) throw IOException("Content file is too big")
                    }
                }
                return out.toString("UTF-8")
            } finally {
                c.disconnect()
            }
        }
    }
}
