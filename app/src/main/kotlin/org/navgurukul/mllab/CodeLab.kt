package org.navgurukul.mllab

import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** [extra]: pandas and what it needs. Python runs without them; code that imports pandas does not. */
data class LabFile(val name: String, val size: Long, val sha256: String, val extra: Boolean = false)

/**
 * Python + scikit-learn. The version from GitHub downloads it once from Pyodide's public CDN and keeps it on the phone;
 * the Play version has it inside ([bundled] opens a file of it) and never downloads.
 */
class CodeLab(
    manifestJson: String, root: File, private val bundled: ((name: String) -> InputStream)? = null,
    /** Waits so many milliseconds. Replaced in tests. */
    private val sleep: (Long) -> Unit = Thread::sleep,
    private val connect: (url: String, from: Long) -> Response = ::httpOpen,
) {
    /** [resumed] is true when the server honoured the offset, false when it sends the file from the start. */
    class Response(val body: InputStream, val resumed: Boolean)

    private val manifest = JSONObject(manifestJson)
    private val baseUrl = manifest.getString("baseUrl")
    val files = manifest.getJSONArray("files").let { a ->
        List(a.length()) { i -> a.getJSONObject(i).let { LabFile(it.getString("name"), it.getLong("size"), it.getString("sha256"), it.optBoolean("extra")) } }
    }
    private val dir = File(root, "codelab/${manifest.getString("version")}")

    val totalBytes = files.sumOf { it.size }
    val downloadedBytes get() = if (bundled != null) totalBytes else files.sumOf { f -> file(f).takeIf { it.exists() }?.length() ?: part(f).length() }
    val isReady get() = bundled != null || files.all { it.extra || file(it).length() == it.size }
    /** Python and the extras are all there. */
    val isComplete get() = bundled != null || files.all { file(it).length() == it.size }

    /** Opens the file for a name in the manifest, or null: nothing else in the folder is ever served. */
    fun open(name: String): InputStream? = files.find { it.name == name }?.let { f -> if (bundled != null) bundled.invoke(f.name) else file(f).takeIf { it.exists() }?.inputStream() }

    /** The downloaded file itself, or null. */
    fun path(name: String): File? = files.find { it.name == name }?.let { f -> file(f).takeIf { it.length() == f.size } }

    private fun file(f: LabFile) = File(dir, f.name)
    private fun part(f: LabFile) = File(dir, f.name + ".part")

    /** Blocking. Continues a broken download; a file counts as downloaded only after its SHA-256 matches. */
    fun download(onProgress: (Long) -> Unit, keepGoing: () -> Boolean) {
        dir.parentFile?.listFiles()?.filter { it != dir }?.forEach { it.deleteRecursively() }
        dir.mkdirs()
        val missing = totalBytes - downloadedBytes
        if (dir.usableSpace < missing + SPARE_BYTES) throw NoSpace()
        for (f in files) {
            if (file(f).length() == f.size) continue
            val part = part(f)
            if (part.length() > f.size) part.delete()
            if (part.length() < f.size) fetchPatiently(f, part, onProgress, keepGoing)
            if (!keepGoing()) return
            if (sha256(part) != f.sha256) {
                part.delete()
                throw IOException("${f.name}: wrong checksum")
            }
            if (!part.renameTo(file(f))) throw IOException("${f.name}: could not save")
        }
        onProgress(downloadedBytes)
    }

    /** On a weak network a connection breaks again and again. Goes on from where it broke, until [TRIES] in a row bring nothing. */
    private fun fetchPatiently(f: LabFile, part: File, onProgress: (Long) -> Unit, keepGoing: () -> Boolean) {
        var most = part.length()
        var empty = 0
        while (true) {
            val failure = try {
                fetch(f, part, onProgress, keepGoing)
                null
            } catch (e: IOException) {
                e
            }
            if (!keepGoing() || part.length() >= f.size) return
            if (part.length() > most) {
                most = part.length()
                empty = 0
            } else if (++empty == TRIES) throw failure ?: IOException("${f.name}: connection closed early")
            for (i in 0..empty) for (j in 1..5) if (keepGoing()) sleep(200)
        }
    }

    private fun fetch(f: LabFile, part: File, onProgress: (Long) -> Unit, keepGoing: () -> Boolean) {
        val response = connect(baseUrl + f.name, part.length())
        response.body.use { input ->
            java.io.FileOutputStream(part, response.resumed).use { out ->
                val before = downloadedBytes
                var got = 0L
                val buffer = ByteArray(64 * 1024)
                while (keepGoing() && part.length() <= f.size) { // a wrong file must not fill the phone
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    got += n
                    onProgress(before + got)
                }
            }
        }
    }

    class NoSpace : IOException()

    companion object {
        private const val SPARE_BYTES = 20_000_000L
        private const val TRIES = 3

        fun sha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    digest.update(buffer, 0, n)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }

        private fun httpOpen(url: String, from: Long): Response {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 15_000
            c.readTimeout = 20_000
            // Sizes and offsets are of the plain file, so no compression on the way.
            c.setRequestProperty("Accept-Encoding", "identity")
            if (from > 0) c.setRequestProperty("Range", "bytes=$from-")
            if (c.responseCode !in listOf(200, 206)) {
                val code = c.responseCode
                c.disconnect()
                throw IOException("HTTP $code")
            }
            return Response(c.inputStream, resumed = c.responseCode == 206)
        }
    }
}
