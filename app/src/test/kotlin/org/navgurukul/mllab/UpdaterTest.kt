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

    private val mine = { _: File -> RuntimeEnvironment.getApplication().packageName }
    private fun updater(json: String, served: ByteArray = apk, idOf: (File) -> String? = mine) =
        Updater(RuntimeEnvironment.getApplication(), listOf("https://x/update.json"), current = 3, idOf = idOf) { url ->
            ByteArrayInputStream(if (url.endsWith("update.json")) json.toByteArray() else served)
        }

    private fun Updater.found() = (check() as? Updater.Result.Newer)?.update

    @Test fun asksTheNextAddressWhenOneIsBlocked() {
        val asked = mutableListOf<String>()
        fun with(open: (String) -> String) = Updater(RuntimeEnvironment.getApplication(), listOf("a", "b"), 3) { asked += it; ByteArrayInputStream(open(it).toByteArray()) }
        assertEquals("9.9", with { if (it == "a") throw IOException("blocked") else json(4) }.found()!!.versionName)
        assertEquals("9.9", with { if (it == "a") "<html>sign in to the Wi-Fi</html>" else json(4) }.found()!!.versionName)
        asked.clear()
        assertEquals(Updater.Result.UpToDate(), with { json(3) }.check())
        assertEquals("the first answer is enough", listOf("a"), asked)
        assertEquals(Updater.Result.Unreachable, with { throw IOException("offline") }.check())
    }

    @Test fun aSilentAddressDoesNotHoldUpTheCheck() {
        fun with(open: (String) -> String) = Updater(RuntimeEnvironment.getApplication(), listOf("a", "b"), 3, patienceMs = 100, limitMs = 1_000) { ByteArrayInputStream(open(it).toByteArray()) }
        fun timed(u: Updater) = System.nanoTime().let { t -> u.check() to (System.nanoTime() - t) / 1_000_000 }
        val (found, soon) = timed(with { if (it == "a") Thread.sleep(8_000); json(4) })
        assertTrue("the second address answers", found is Updater.Result.Newer && soon < 900)
        val (none, late) = timed(with { Thread.sleep(8_000); json(4) })
        assertTrue("gives up in time: $late ms", none == Updater.Result.Unreachable && late in 900..3_000)
    }

    @Test fun offersOnlyANewerVersion() {
        assertEquals("9.9", updater(json(4)).found()!!.versionName)
        assertEquals("Naye lessons", updater(json(4)).found()!!.notes)
        assertNull(updater(json(3)).found())
        assertNull(updater(json(2)).found())
    }

    @Test fun tellsLearnersWhenTheAppIsOnPlay() {
        fun with(play: String) = updater(json(3).dropLast(1) + ""","play":"$play"}""").check()
        val page = "https://play.google.com/store/apps/details?id=org.navgurukul.mllab"
        assertEquals(Updater.Result.UpToDate(page), with(page))
        for (other in listOf("", "http://play.google.com/store/apps/details?id=x", "https://evil.example/store", "intent://x")) assertEquals(other, Updater.Result.UpToDate(), with(other))
    }

    @Test fun ignoresWhatItCannotTrust() {
        assertNull(updater("not json").found())
        assertNull(updater("""{"versionCode":9}""").found())
        assertNull(updater(json(4, link = "http://x/app.apk")).found())
        assertNull(updater(json(4, hash = "abc")).found())
        assertNull(Updater(RuntimeEnvironment.getApplication(), listOf("https://x/update.json"), 3) { throw IOException("offline") }.found())
        assertNull(Updater(RuntimeEnvironment.getApplication(), emptyList(), 3) { throw AssertionError("must not ask") }.found())
    }

    @Test fun downloadsAndChecksTheFile() {
        val good = updater(json(4))
        var seen = 0L
        val file = good.download(good.found()!!, { seen = it }, { true })
        assertTrue(file.readBytes().contentEquals(apk))
        assertEquals(apk.size.toLong(), seen)
        // A second call does not download again.
        val again = Updater(RuntimeEnvironment.getApplication(), listOf("https://x/update.json"), 3, idOf = mine) { url ->
            if (url.endsWith(".apk")) throw AssertionError("downloaded twice") else ByteArrayInputStream(json(4).toByteArray())
        }
        assertEquals(file, again.download(again.found()!!, {}, { true }))
    }

    @Test fun anotherAppIsNeverInstalled() {
        for (id in listOf("com.fake.app", null)) {
            val u = updater(json(4), idOf = { id })
            assertThrows(IOException::class.java) { u.download(u.found()!!, {}, { true }) }
            assertTrue(!File(RuntimeEnvironment.getApplication().cacheDir, "updates/ML-Lab.apk").exists())
        }
    }

    @Test fun stopsReadingWhatIsTooLong() {
        class Endless : java.io.InputStream() {
            var given = 0L
            override fun read() = 120.also { given++ }
            override fun read(b: ByteArray, off: Int, len: Int) = len.also { given += len }
        }
        val file = Endless()
        val u = Updater(RuntimeEnvironment.getApplication(), listOf("https://x/update.json"), 3, idOf = mine) { if (it.endsWith("update.json")) ByteArrayInputStream(json(4).toByteArray()) else file }
        assertThrows(IOException::class.java) { u.download(u.found()!!, {}, { true }) }
        assertTrue("read ${file.given}", file.given < apk.size + 100_000)
        assertEquals(Updater.Result.Unreachable, Updater(RuntimeEnvironment.getApplication(), listOf("a"), 3) { Endless() }.check())
    }

    @Test fun aDamagedDownloadIsThrownAway() {
        val bad = updater(json(4), served = apk.copyOf().also { it[5] = 1 })
        val update = bad.found()!!
        assertThrows(IOException::class.java) { bad.download(update, {}, { true }) }
        assertTrue(!File(RuntimeEnvironment.getApplication().cacheDir, "updates/ML-Lab.apk").exists())
    }
}
