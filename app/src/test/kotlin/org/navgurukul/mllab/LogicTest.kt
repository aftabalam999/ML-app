package org.navgurukul.mllab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class) // for the real org.json
class LogicTest {
    @get:Rule val tmp = TemporaryFolder()
    private val lesson = Lesson.parse(File("src/main/assets/lessons/linear-regression.json").readText())

    @Test fun bestLineMatchesScikitLearn() {
        // tools/test_runner.mjs runs the real scikit-learn on the same data and prints these.
        val best = lesson.points.bestLine()
        assertEquals(0.0371, best.slope, 0.00005)
        assertEquals(2.62, best.intercept, 0.005)
        assertEquals(62.058, lesson.challengeAnswer, 0.0005)
        assertTrue("the Dekho step asks for an error under 5", lesson.points.mse(best) * 1.5 < 5)
    }

    @Test fun descentAlwaysImprovesAndReachesTheBest() {
        var line = Line(0.0, 10.0)
        repeat(60) {
            val next = lesson.points.descend(line)
            assertTrue(lesson.points.mse(next) <= lesson.points.mse(line))
            line = next
        }
        assertEquals(lesson.points.mse(lesson.points.bestLine()), lesson.points.mse(line), 0.001)
    }

    private val a = ByteArray(200_000) { (it % 251).toByte() }
    private val b = "hello".toByteArray()
    private fun sha(x: ByteArray) = MessageDigest.getInstance("SHA-256").digest(x).joinToString("") { "%02x".format(it) }
    private val manifest = """{"version":"1","baseUrl":"u/","files":[{"name":"a","size":${a.size},"sha256":"${sha(a)}"},{"name":"b","size":5,"sha256":"${sha(b)}"}]}"""
    private fun content(url: String) = if (url == "u/a") a else b

    @Test fun downloadResumesAndNeverFetchesTwice() {
        val asked = mutableListOf<Pair<String, Long>>()
        var cut = true
        val lab = CodeLab(manifest, tmp.root) { url, from ->
            asked += url to from
            val all = content(url).drop(from.toInt()).toByteArray()
            CodeLab.Response(ByteArrayInputStream(if (cut) all.take(70_000).toByteArray() else all), from > 0)
        }
        assertThrows(IOException::class.java) { lab.download({}, { true }) }
        assertFalse(lab.isReady)
        assertEquals(70_000L, lab.downloadedBytes)
        cut = false
        var last = 0L
        lab.download({ last = it }, { true })
        assertTrue(lab.isReady)
        assertEquals(lab.totalBytes, last)
        assertEquals(listOf("u/a" to 0L, "u/a" to 70_000L, "u/b" to 0L), asked)
        lab.download({}, { true })
        assertEquals(3, asked.size)
        assertTrue(lab.find("a")!!.readBytes().contentEquals(a))
        assertEquals(null, lab.find("../b"))
    }

    @Test fun serverThatIgnoresRangeStartsOver() {
        File(tmp.root, "codelab/1").mkdirs()
        File(tmp.root, "codelab/1/a.part").writeBytes(ByteArray(10))
        val lab = CodeLab(manifest, tmp.root) { url, _ -> CodeLab.Response(ByteArrayInputStream(content(url)), false) }
        lab.download({}, { true })
        assertTrue(lab.isReady)
    }

    @Test fun damagedFileIsRejected() {
        val lab = CodeLab(manifest, tmp.root) { url, _ -> CodeLab.Response(ByteArrayInputStream(content(url).copyOf().also { it[0] = 99 }), false) }
        assertThrows(IOException::class.java) { lab.download({}, { true }) }
        assertEquals(0L, lab.downloadedBytes)
    }

    @Test fun typingHelps() {
        assertEquals(Edit("for x in y:\n    ", 16), tidyTyping("for x in y:", "for x in y:\n", 12))
        assertEquals(Edit("    a\n    ", 10), tidyTyping("    a", "    a\n", 6))
        assertEquals(Edit("\"a\"", 3), tidyTyping("“a", "“a”", 3))
        assertEquals(Edit("ab", 1), tidyTyping("a\nb", "ab", 1))
    }

    @Test fun highlightFindsWordsNotParts() {
        assertEquals(listOf(0..2 to Token.KEYWORD, 14..14 to Token.NUMBER, 17..20 to Token.COMMENT), highlight("for format in 5: # if").let { it.filter { t -> t.second != Token.KEYWORD || t.first.first == 0 } })
    }

    @Test fun commonErrorsHaveHelp() {
        val fallback = errorHelp("Whatever", "")
        listOf("NameError", "SyntaxError", "IndentationError", "TypeError", "ModuleNotFoundError", "NotFittedError").forEach { assertTrue(errorHelp(it, "") != fallback) }
    }
}
