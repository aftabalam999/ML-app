package org.navgurukul.mllab

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** A newer version of the app, as described by update.json in the repo. */
data class Update(val versionCode: Int, val versionName: String, val apk: String, val sha256: String, val size: Long, val notes: String, val play: String = "")

/**
 * Updates for an app installed from an APK file, not from Play: when the phone is online the app reads update.json,
 * and if that names a newer version the learner can download and install it. Android replaces this app only with one
 * signed with the same key; a file that is some other app is refused here ([download]), as Android would offer to
 * install that as a new app. Remove this (and the install permission) before a Play release: Play
 * updates apps itself and does not allow this.
 */
class Updater(
    private val context: Context,
    /** Addresses of update.json, best first. */
    private val urls: List<String> = (if (BuildConfig.DEBUG) "" else BuildConfig.UPDATE_URLS).split(' ').filter { it.isNotEmpty() },
    private val current: Int = BuildConfig.VERSION_CODE,
    /** How long to wait for one address before asking the next as well, and for all of them together. */
    private val patienceMs: Long = 4_000,
    private val limitMs: Long = 20_000,
    /** The application id inside an APK, or null if the file is not an APK. */
    private val idOf: (File) -> String? = { context.packageManager.getPackageArchiveInfo(it.path, 0)?.packageName },
    private val open: (String) -> InputStream = ::httpGet,
) {
    private val file = File(context.cacheDir, "updates/ML-Lab.apk")

    /** What a look for updates found. */
    sealed interface Result {
        data class Newer(val update: Update) : Result
        /** [play] is the app's page on Google Play, once there is one and the learner should move there. */
        data class UpToDate(val play: String = "") : Result
        /** No address gave a readable update.json: no internet, or the network blocks them. */
        data object Unreachable : Result
    }

    /** Blocking, but never longer than [limitMs]: one dead address can hold a connection for minutes. */
    private fun ask(): Update? {
        val found = LinkedBlockingQueue<List<Update>>() // one entry per answer, empty when it was of no use
        val end = System.nanoTime() + limitMs * 1_000_000
        var asked = 0
        var waiting = 0
        while (true) {
            if (asked < urls.size) {
                val url = urls[asked++]
                waiting++
                thread(isDaemon = true) { found.put(listOfNotNull(runCatching { parse(open(url).use(::readShort)) }.getOrNull())) }
            } else if (waiting == 0) return null
            val left = (end - System.nanoTime()) / 1_000_000
            val answer = found.poll(if (asked < urls.size) minOf(patienceMs, left) else left, TimeUnit.MILLISECONDS)
            if (answer != null) {
                waiting--
                answer.firstOrNull()?.let { return it }
            } else if (System.nanoTime() >= end) return null
        }
    }

    /** Blocking. Asks the first address, and the others if it fails or is slow. */
    fun check(): Result {
        val update = ask() ?: return if (urls.isEmpty()) Result.UpToDate() else Result.Unreachable
        if (update.versionCode > current) return Result.Newer(update)
        file.delete() // an old download is of no use now
        return Result.UpToDate(update.play)
    }

    /** Blocking. Downloads the APK and returns it only if its SHA-256 matches update.json and it is this app. */
    fun download(update: Update, onProgress: (Long) -> Unit, keepGoing: () -> Boolean): File {
        if (isGood(update)) return file
        file.parentFile?.mkdirs()
        open(update.apk).use { input ->
            file.outputStream().use { out ->
                val buffer = ByteArray(64 * 1024)
                var got = 0L
                while (keepGoing() && got <= update.size) { // a wrong file must not fill the phone
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    got += n
                    onProgress(got)
                }
            }
        }
        if (!keepGoing() || !isGood(update)) {
            file.delete()
            throw IOException("update: download stopped, wrong checksum or another app")
        }
        return file
    }

    private fun isGood(update: Update) =
        file.length() == update.size && CodeLab.sha256(file) == update.sha256 && idOf(file) == context.packageName

    /** Hands the APK to Android's installer, which asks the learner before it installs anything. */
    fun install(apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    companion object {
        /** Null unless every field is there and the APK comes over https. */
        fun parse(json: String): Update? = runCatching {
            val o = JSONObject(json)
            Update(o.getInt("versionCode"), o.getString("versionName"), o.getString("apk"), o.getString("sha256"), o.getLong("size"), o.optString("notes"),
                o.optString("play").takeIf { it.startsWith("https://play.google.com/store/apps/details?id=") }.orEmpty())
        }.getOrNull()?.takeIf { it.apk.startsWith("https://") && it.sha256.length == 64 && it.size > 0 }

        /** update.json is a few hundred bytes; whatever is far longer is something else. */
        private fun readShort(input: InputStream): String {
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) return out.toByteArray().decodeToString()
                out.write(buffer, 0, n)
                if (out.size() > 100_000) throw IOException("too long for update.json")
            }
        }

        private fun httpGet(url: String): InputStream {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 15_000
            c.readTimeout = 20_000
            if (c.responseCode != 200) {
                val code = c.responseCode
                c.disconnect()
                throw IOException("HTTP $code")
            }
            return c.inputStream
        }
    }
}
