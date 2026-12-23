package org.navgurukul.mllab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UpdaterTest {
    private val apk = ByteArray(300_000) { (it % 97).toByte() }
    private val sha = MessageDigest.getInstance("SHA-256").digest(apk).joinToString("") { "%02x".format(it) }
    private fun json(code: Int, hash: String = sha, link: String = "https://x/app.apk") =
        """{"versionCode":$code,"versionName":"9.9","apk":"$link","sha256":"$hash","size":${apk.size},"notes":"Naye lessons"}"""

    private fun updater(json: String, served: ByteArray = apk) =
        Updater(RuntimeEnvironment.getApplication(), "https://x/update.json", current = 3) { url ->
            ByteArrayInputStream(if (url.endsWith("update.json")) json.toByteArray() else served)
        }

    @Test fun offersOnlyANewerVersion() {
        assertEquals("9.9", updater(json(4)).check()!!.versionName)
        assertEquals("Naye lessons", updater(json(4)).check()!!.notes)
        assertNull(updater(json(3)).check())
        assertNull(updater(json(2)).check())
    }

    @Test fun ignoresWhatItCannotTrust() {
        assertNull(updater("not json").check())
        assertNull(updater("""{"versionCode":9}""").check())
        assertNull(updater(json(4, link = "http://x/app.apk")).check())
        assertNull(updater(json(4, hash = "abc")).check())
        assertNull(Updater(RuntimeEnvironment.getApplication(), "https://x/update.json", 3) { throw IOException("offline") }.check())
        assertNull(Updater(RuntimeEnvironment.getApplication(), "", 3) { throw AssertionError("must not ask") }.check())
    }

    @Test fun downloadsAndChecksTheFile() {
        val good = updater(json(4))
        var seen = 0L
        val file = good.download(good.check()!!, { seen = it }, { true })
        assertTrue(file.readBytes().contentEquals(apk))
        assertEquals(apk.size.toLong(), seen)
        // A second call does not download again.
        val again = Updater(RuntimeEnvironment.getApplication(), "https://x/update.json", 3) { url ->
            if (url.endsWith(".apk")) throw AssertionError("downloaded twice") else ByteArrayInputStream(json(4).toByteArray())
        }
        assertEquals(file, again.download(again.check()!!, {}, { true }))
    }

    @Test fun aDamagedDownloadIsThrownAway() {
        val bad = updater(json(4), served = apk.copyOf().also { it[5] = 1 })
        val update = bad.check()!!
        assertThrows(IOException::class.java) { bad.download(update, {}, { true }) }
        assertTrue(!File(RuntimeEnvironment.getApplication().cacheDir, "updates/ML-Lab.apk").exists())
    }
}
