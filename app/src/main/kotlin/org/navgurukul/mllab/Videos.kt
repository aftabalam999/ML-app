package org.navgurukul.mllab

import org.json.JSONObject
import java.io.File

/**
 * The videos of the lessons (assets/videos.json, written by tools/videos.py). They are too big for the app, so each one
 * is downloaded when the learner asks for it, kept on the phone, and then needs no internet.
 */
class Videos(json: String, private val root: File, private val sleep: (Long) -> Unit = Thread::sleep, private val connect: ((String, Long) -> CodeLab.Response)? = null) {
    data class Video(val slug: String, val size: Long, val sha256: String, val seconds: Int)

    private val list = JSONObject(json)
    private val baseUrl = list.getString("baseUrl")
    private val all = list.getJSONObject("videos").let { o -> o.keys().asSequence().associateWith { slug -> o.getJSONObject(slug).let { Video(slug, it.getLong("size"), it.getString("sha256"), it.getInt("seconds")) } } }
    val slugs get() = all.keys

    operator fun get(slug: String): Video? = all[slug]
    fun url(video: Video) = "$baseUrl${video.slug}.mp4"

    /** A download of one file, with all that [CodeLab] does for a weak network. Its "version" is the file itself: when a video is made again, the old one goes. */
    fun loader(video: Video): CodeLab {
        val manifest = """{"version":"${video.sha256.take(12)}","baseUrl":"$baseUrl","files":[{"name":"${video.slug}.mp4","size":${video.size},"sha256":"${video.sha256}"}]}"""
        return if (connect == null) CodeLab(manifest, folder(video), sleep = sleep) else CodeLab(manifest, folder(video), sleep = sleep, connect = connect)
    }

    /** The whole video on this phone, or null. */
    fun file(video: Video): File? = loader(video).path("${video.slug}.mp4")
    fun remove(video: Video) { folder(video).deleteRecursively() }

    private fun folder(video: Video) = File(root, "videos/${video.slug}")
}

/** 3:47 for 227 seconds. */
fun clock(seconds: Int) = "%d:%02d".format(java.util.Locale.ROOT, seconds / 60, seconds % 60)
