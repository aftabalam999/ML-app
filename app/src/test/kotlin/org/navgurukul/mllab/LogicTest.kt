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
    private companion object { val DBSCAN = mapOf(0.1 to (0 to 63), 0.2 to (9 to 18), 0.3 to (2 to 3), 0.5 to (1 to 3), 0.8 to (1 to 0)) }

    @get:Rule val tmp = TemporaryFolder()
    private val lesson = Lesson.parse("linear-regression", File("src/main/assets/lessons/linear-regression.json").readText())
    private val points = lesson.points!!
    private val catalog = Catalog.parse(File("src/main/assets/courses.json").readText()) { File("src/main/assets/$it").readText() }

    @Test fun everyLessonLoads() {
        val all = catalog.tracks.flatMap { it.lessons }
        assertEquals(listOf("python", "ml", "data", "unsupervised", "reinforcement", "pytorch", "aiengineer", "software"), catalog.tracks.map { it.id })
        assertEquals("supervised learning lessons", 32, catalog.tracks[1].lessons.size)
        assertEquals("data science lessons", 14, catalog.tracks[2].lessons.size)
        assertEquals("unsupervised learning lessons", 33, catalog.tracks[3].lessons.size)
        assertEquals("reinforcement learning lessons", 29, catalog.tracks[4].lessons.size)
        assertEquals("ids are never reused", all.size, all.map { it.id }.toSet().size)
        assertEquals("every lesson file is in the catalog", File("src/main/assets/lessons").list()!!.size, all.size)
        all.forEach {
            assertTrue(it.slug, it.cells.isNotEmpty() && it.challenge.cell.watch == "answer" && it.challenge.answer.isFinite())
            assertTrue(it.slug, it.cards.size >= 3 && it.cards.all { c -> c.title.isNotEmpty() })
            // A picture the app cannot read would silently vanish from the lesson.
            val written = org.json.JSONObject(File("src/main/assets/lessons/${it.slug}.json").readText()).getJSONArray("cards")
            assertEquals(it.slug + " pictures", (0 until written.length()).count { i -> written.getJSONObject(i).has("figure") }, it.cards.count { c -> c.figure != null })
            assertTrue(it.slug + " graphs need a caption, read aloud by screen readers", it.cards.none { c -> (c.figure is Figure.Scatter || c.figure is Figure.Bars || c.figure is Figure.Lines || c.figure is Figure.Grid || c.figure is Figure.Pixels || c.figure is Figure.Network || c.figure == Figure.Sigmoid) && c.caption.isEmpty() })
            assertEquals(it.slug + " quiz", 4, it.quiz.size)
            assertTrue(it.slug + " has a picture", it.cards.any { c -> c.figure != null })
            val help = it.challenge
            assertTrue(it.slug, help.hints.size == 2 && help.solution.isNotBlank() && help.tolerance > 0)
            assertTrue(it.slug + " hints: an open backtick", help.hints.all { h -> h.count { c -> c == '`' } % 2 == 0 })
        }
        val ml = catalog.tracks[1]
        assertEquals(ml.lessons[1], catalog.after(ml.lessons[0]))
        assertEquals(null, catalog.after(ml.lessons.last()))
        assertEquals(ml, catalog.trackOf(lesson.let { l -> ml.lessons.first { it.id == l.id } }))
    }

    /** Whoever always taps the longest option, or always the shortest, must do no better than by guessing. */
    @Test fun theLengthOfAnOptionDoesNotGiveTheAnswerAway() {
        catalog.tracks.forEach { track ->
            val quiz = track.lessons.flatMap { it.quiz }
            for ((name, pick) in listOf<Pair<String, (List<Int>) -> Int>>("longest" to { it.max() }, "shortest" to { it.min() })) {
                val right = quiz.sumOf { q ->
                    val lengths = q.options.map { it.length }
                    if (lengths[0] == pick(lengths)) 1.0 / lengths.count { it == lengths[0] } else 0.0
                }
                assertTrue("${track.id}: always the $name option gets ${(100 * right / quiz.size).toInt()}%", right / quiz.size < 0.42)
            }
            track.lessons.forEach { l -> l.quiz.forEachIndexed { i, q ->
                val next = q.options.drop(1).maxOf { it.length }
                assertTrue("${l.slug} question ${i + 1}: the right option stands out", q.right.length < next * 1.3 || q.right.length < next + 6)
            } }
        }
    }

    @Test fun lessonsAreMostlyPictures() {
        catalog.tracks.flatMap { it.lessons }.forEach { lesson ->
            val figures = lesson.cards.mapNotNull { it.figure }
            assertTrue("${lesson.slug} has ${figures.size} pictures", figures.size >= 8)
            assertTrue("${lesson.slug} ends with a way to remember it", figures.last() is Figure.Trick && lesson.cards.last().figure is Figure.Trick)
            // A name that is not in Icons.kt would leave an empty place.
            val icons = figures.flatMap { f ->
                when (f) {
                    is Figure.Story -> f.panels.flatMap { it.icons }
                    is Figure.Compare -> f.sides.map { it.icon }
                    is Figure.Crowd -> listOf(f.icon)
                    is Figure.Trick -> listOf(f.icon)
                    else -> emptyList()
                }
            }
            assertEquals(lesson.slug, emptyList<String>(), icons.filter { it !in PICTURES })
            figures.filterIsInstance<Figure.Lines>().forEach { f -> assertTrue(lesson.slug, f.curves.all { it.second.size == f.x.size }) }
            figures.filterIsInstance<Figure.Grid>().forEach { f ->
                assertTrue("${lesson.slug}: every row as long as the map's", f.map.all { it.length == f.map[0].length } && (f.values.isEmpty() || f.values.map { it.size } == f.map.map { it.length }) && (f.arrows.isEmpty() || f.arrows.map { it.length } == f.map.map { it.length }))
            }
            figures.filterIsInstance<Figure.Network>().forEach { f -> assertEquals(lesson.slug, f.layers.size, f.names.size) }
        }
    }

    @Test fun solutionShowsOnlyWhatChanged() {
        assertEquals("    if m >= 40:\n        answer = 1", newLines("answer = 0\nfor m in x:\n    pass\nprint(answer)", "answer = 0\nfor m in x:\n    if m >= 40:\n        answer = 1\nprint(answer)"))
        assertEquals("answer = model.predict([[1600]])", lesson.challenge.solution)
    }

    @Test fun bestLineMatchesScikitLearn() {
        // tools/test_runner.mjs runs the real scikit-learn on the same data and prints these.
        val best = points.bestLine()
        assertEquals(0.0371, best.slope, 0.00005)
        assertEquals(2.62, best.intercept, 0.005)
        assertEquals("the app and Python agree", lesson.challenge.answer, best.at(1600.0), 0.0005)
        assertTrue("the Dekho step asks for an error under 5", points.mse(best) * 1.5 < 5)
    }

    @Test fun curveMatchesPolynomialRegressionInPython() {
        val speed = Lesson.parse("polynomial-regression", File("src/main/assets/lessons/polynomial-regression.json").readText())
        val picture = speed.cards.firstNotNullOf { (it.figure as? Figure.Scatter)?.takeIf { f -> f.fit == "curve" } }
        // The lesson's challenge asks Python for the same curve at 100 km/h.
        assertEquals(speed.challenge.answer, picture.points.bestFit(2)(100.0), 0.001)
        assertEquals(5.0, Points(listOf(1.0, 2.0, 3.0), listOf(1.0, 3.0, 5.0)).bestFit(2)(3.0), 1e-9)
    }

    @Test fun playableGraphsMatchScikitLearn() {
        // The expected numbers were printed by scikit-learn in Pyodide on the same data.
        fun <T : Figure> figure(slug: String, type: Class<T>) = catalog.tracks.flatMap { it.lessons }.first { it.slug == slug }.cards.firstNotNullOf { c -> c.figure.takeIf(type::isInstance)?.let(type::cast) }
        val knn = figure("knn", Figure.Knn::class.java)
        assertEquals(listOf(4, 9, 6, 2, 5, 0, 8), knn.points.nearest(7, knn.at))
        val curve = figure("overfitting", Figure.Degree::class.java)
        listOf(6.96 to 8.893, 6.316 to 10.199, 0.642 to 2.129, 0.64 to 2.136, 0.582 to 2.555, 0.559 to 2.806, 0.483 to 2.759, 0.423 to 3.597, 0.086 to 9.68).forEachIndexed { i, (train, test) ->
            val fit = curve.train.bestFit(i + 1)
            assertEquals("train, degree ${i + 1}", train, curve.train.mse(fit), 0.001)
            assertEquals("test, degree ${i + 1}", test, curve.test.mse(fit), 0.001)
        }
        val scores = figure("confusion-matrix", Figure.Threshold::class.java)
        assertEquals("the lesson's own table", Counts(2, 2, 1, 7), Counts.of(scores.scores, scores.actual, 0.5))
        assertEquals(1.0, Counts.of(scores.scores, scores.actual, 0.2).recall!!, 1e-9)
        assertEquals(4 / 7.0, Counts.of(scores.scores, scores.actual, 0.2).precision!!, 1e-9)
        assertEquals("nobody called ill", null, Counts.of(scores.scores, scores.actual, 0.99).precision)
    }

    @Test fun unsupervisedGraphsMatchScikitLearn() {
        val all = catalog.tracks.flatMap { it.lessons }.associateBy { it.slug }
        fun figures(slug: String) = all.getValue(slug).cards.mapNotNull { it.figure }
        // K-Means from its first three dots ends where scikit-learn does, and stays there.
        val km = figures("kmeans").filterIsInstance<Figure.KMeans>().single().points
        var centers = List(3) { km.x[it] to km.y[it] }
        repeat(10) { centers = km.move(centers, km.join(centers)) }
        assertEquals(listOf(3.0 to 3.67, 3.5 to 18.5, 15.83 to 4.0), centers.map { (x, y) -> Math.round(x * 100) / 100.0 to Math.round(y * 100) / 100.0 }.sortedBy { it.first })
        assertEquals("a centre with no dots stays", 99.0 to 99.0, km.move(listOf(99.0 to 99.0), List(km.x.size) { 1 })[0])

        // Groups and lonely dots per reach, printed by scikit-learn's DBSCAN(min_samples=4) on the same rounded dots.
        val db = figures("dbscan").filterIsInstance<Figure.Dbscan>().single()
        fun seen(reach: Double) = db.points.dbscan(reach, db.minSamples).let { g -> g.filter { it >= 0 }.distinct().size to g.count { it < 0 } }
        assertEquals(DBSCAN, DBSCAN.keys.associateWith(::seen))
        assertEquals("the still picture beside it", figures("dbscan").filterIsInstance<Figure.Scatter>().last().group, db.points.dbscan(0.3, 4))

        val tree = figures("hierarchical").filterIsInstance<Figure.Dendrogram>().single()
        assertEquals(listOf(6, 4, 3, 2, 1), listOf(0.0, 1.0, 3.0, 7.0, 9.0).map { tree.cut(it).distinct().size })
        assertEquals("A with B, C with D, E with F", listOf(0, 0, 1, 1, 2, 2), tree.cut(3.0))

        val pca = figures("pca").filterIsInstance<Figure.Pca>().single().points
        assertEquals("two lines at a right angle share the whole spread", 1.0, pca.kept(30.0) + pca.kept(120.0), 1e-9)
        assertEquals("the best angle is near 45 degrees", 45.0, (0..11).map { it * 15.0 }.maxByOrNull(pca::kept)!!, 1e-9)
        assertTrue(pca.kept(45.0) > 0.98 && pca.kept(135.0) < 0.02)
    }

    @Test fun treesRoadsValleysAndNeurons() {
        fun <T : Figure> figure(slug: String, type: Class<T>) = catalog.lessons.first { it.slug == slug }.cards.firstNotNullOf { c -> c.figure.takeIf(type::isInstance)?.let(type::cast) }
        // Right answers and questions per depth, printed by scikit-learn's DecisionTreeClassifier on the same dots.
        val t = figure("decision-tree", Figure.TreePlay::class.java)
        assertEquals(listOf(28 to 1, 28 to 3, 28 to 5, 30 to 7), (1..4).map { d -> t.points.growTree(t.group, d).let { tree -> t.group.indices.count { tree.answer(t.points.x[it], t.points.y[it]) == t.group[it] } to tree.questions } })
        // The widest road is the one SVC(kernel="linear") finds: slope 0.05, 3.995 wide.
        val r = figure("svm", Figure.Road::class.java)
        fun wide(s: Double) = r.points.road(r.group, s).second / Math.sqrt(1 + s * s)
        assertEquals(0.05, r.slopes.maxBy(::wide), 1e-9)
        assertEquals(3.995, wide(0.05), 0.001)
        assertTrue("some tilts leave no road", r.slopes.any { wide(it) <= 0 } && wide(r.slopes[0]) < wide(0.05))
        val v = figure("gradient-descent", Figure.Valley::class.java)
        fun far(rate: Double) = v.points.slopeSteps(rate, 100).last().let { Math.abs(it - v.points.bestLine().slope) }
        assertTrue("small steps get there, the biggest leaps out", far(0.01) < 1e-6 && far(v.rates.last()) > 100 && far(v.rates[0]) > 0.01)
        val n = figure("neural-network", Figure.Neuron::class.java)
        fun right(w1: Int, w2: Int, b: Int) = n.group.indices.count { (neuron(n.points.x[it], n.points.y[it], w1.toDouble(), w2.toDouble(), b.toDouble()) > 0.5) == (n.group[it] == 1) }
        val solved = (-3..3).flatMap { a -> (-3..3).flatMap { c -> (-6..6).map { b -> right(a, c, b) } } }.count { it == n.group.size }
        assertTrue("it can be solved, but not by any turn of the knobs: $solved of 637", solved in 1..60 && right(0, 0, 0) == 8)
    }

    @Test fun lessonsBringTheirFiles() {
        val lesson = catalog.lessons.first { it.slug == "project-fasal" }
        val files = org.json.JSONObject(lesson.pythonJson).getJSONObject("files")
        assertTrue(files.getString("fasal.csv").startsWith("saal,khaad,upaj\n1961,"))
        // CC BY asks for the source where the data is used, and the licence.
        for (slug in listOf("project-fasal", "project-barish", "project-chai", "project-mausam")) {
            val card = catalog.lessons.first { it.slug == slug }.cards.first { it.title == "Data kahan se aaya" }.toString()
            assertTrue(slug, ("World Bank" in card || "Open-Meteo" in card) && "CC BY 4.0" in card)
        }
        val licences = File("src/main/assets/licences.txt").readText()
        assertTrue("World Bank" in licences && "Open-Meteo" in licences && "creativecommons.org/licenses/by/4.0" in licences)
    }

    @Test fun pythonFromBeforePandasStillCounts() {
        val lab = CodeLab(manifest.replace("\"size\":5,", "\"size\":5,\"extra\":true,"), tmp.root, sleep = {}) { url, _ -> CodeLab.Response(ByteArrayInputStream(content(url)), false) }
        File(tmp.root, "codelab/1").mkdirs()
        File(tmp.root, "codelab/1/a").writeBytes(a)
        assertTrue("it runs, and only the extra is missing", lab.isReady && !lab.isComplete && lab.totalBytes - lab.downloadedBytes == 5L)
        lab.download({}, { true })
        assertTrue(lab.isComplete)
    }

    @Test fun theMazeMatchesTheOneInPython() {
        val figures = catalog.tracks[4].lessons.flatMap { l -> l.cards.mapNotNull { it.figure } }
        val maze = Maze(figures.filterIsInstance<Figure.GridPlay>().first().map)
        fun rows(sweeps: Int) = maze.values(sweeps).let { v -> maze.map.indices.map { r -> maze.map[r].indices.map { c -> v[r to c]?.let { Math.round(it * 10) / 10.0 } } } }
        // Printed by the value-iteration lesson's own code.
        assertEquals(listOf(listOf(-1.9, 8.0, 10.0, null), listOf(-1.9, null, 8.0, null), listOf(-1.9, -1.9, -1.9, -1.9)), rows(2))
        val end = listOf(listOf(6.2, 8.0, 10.0, null), listOf(4.6, null, 8.0, null), listOf(3.1, 4.6, 6.2, 4.6))
        assertEquals(end, rows(6))
        assertTrue("the still pictures show the same", figures.filterIsInstance<Figure.Grid>().any { it.values == end })

        assertEquals("into the wall: stay and pay", Maze.Step(2 to 1, -1.0, false), maze.step(2 to 1, 0))
        assertEquals(Maze.Step(0 to 3, 10.0, true), maze.step(0 to 2, 3))
        assertEquals("nothing learned before the first game", 0.0, maze.learn(0).q.values.maxOf { it.max() }, 0.0)
        assertTrue("the same games every time", maze.learn(5).last == maze.learn(5).last)
        val learned = maze.learn(300)
        var at = maze.start
        val way = generateSequence { maze.step(at, Maze.best(learned.q.getValue(at))).also { at = it.to } }.take(5).toList()
        assertTrue("five steps to the treasure", way.last().end && way.last().reward == 10.0)
    }

    @Test fun theBestMachineShowsItselfSoon() {
        val f = catalog.tracks[4].lessons.flatMap { l -> l.cards.mapNotNull { it.figure } }.filterIsInstance<Figure.Bandit>().single()
        val runs = f.chances.indices.map { banditWins(('A' + it).toString().repeat(30), f.chances) }
        val near = runs.zip(f.chances).map { (run, chance) -> run.count { it } - 30 * chance }
        assertTrue("wins near the true chance in 30 plays: $near", near.all { it in -4.0..4.0 })
        assertTrue("no long streaks: $runs", runs.all { run -> run.windowed(12).none { w -> w.all { it } || w.none { it } } })
        assertEquals("ten of each already rank them", listOf(0, 1, 2), runs.map { r -> r.take(10).count { it } }.withIndex().sortedBy { it.value }.map { it.index })
        assertEquals("order of play does not change a machine's luck", banditWins("AAA", f.chances), banditWins("ABACA", f.chances).filterIndexed { i, _ -> i % 2 == 0 })
    }

    @Test fun numbersInPicturesAreShort() {
        assertEquals(listOf("42", "0.5", "3.14", "917", "-0.9", "1333"), listOf(42.0, 0.5, 3.14159, 917.27, -0.896, 1333.3).map(::short))
        assertEquals(null, Figure.parse(org.json.JSONObject("""{"type":"hologram"}""")))
    }

    @Test fun descentAlwaysImprovesAndReachesTheBest() {
        var line = Line(0.0, 10.0)
        repeat(60) {
            val next = points.descend(line)
            assertTrue(points.mse(next) <= points.mse(line))
            line = next
        }
        assertEquals(points.mse(points.bestLine()), points.mse(line), 0.001)
    }

    private val a = ByteArray(200_000) { (it % 251).toByte() }
    private val b = "hello".toByteArray()
    private fun sha(x: ByteArray) = MessageDigest.getInstance("SHA-256").digest(x).joinToString("") { "%02x".format(it) }
    private val manifest = """{"version":"1","baseUrl":"u/","files":[{"name":"a","size":${a.size},"sha256":"${sha(a)}"},{"name":"b","size":5,"sha256":"${sha(b)}"}]}"""
    private fun content(url: String) = if (url == "u/a") a else b

    @Test fun downloadResumesAndNeverFetchesTwice() {
        val asked = mutableListOf<Pair<String, Long>>()
        var cut = true
        val lab = CodeLab(manifest, tmp.root, sleep = {}) { url, from ->
            if (cut && from > 0) throw IOException("offline") // breaks after 70,000 bytes and stays away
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
        assertTrue(lab.open("a")!!.readBytes().contentEquals(a))
        assertEquals(null, lab.open("../b"))
    }

    @Test fun aWeakNetworkNeedsNoSecondTap() {
        var asked = 0
        // Every connection breaks after 1,000 bytes, and every third one never opens.
        val lab = CodeLab(manifest, tmp.root, sleep = {}) { url, from ->
            if (++asked % 3 == 0) throw IOException("timeout")
            CodeLab.Response(ByteArrayInputStream(content(url).drop(from.toInt()).take(1_000).toByteArray()), from > 0)
        }
        lab.download({}, { true })
        assertTrue(lab.isReady)
    }

    @Test fun retryingStopsWhenOfflineOrPaused() {
        var asked = 0
        val lab = CodeLab(manifest, tmp.root, sleep = {}) { _, _ -> asked++; throw IOException("offline") }
        assertThrows(IOException::class.java) { lab.download({}, { true }) }
        assertEquals(3, asked)
        lab.download({}, { asked < 4 }) // paused during the next try: no more tries, and no error
        assertEquals(4, asked)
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
        assertEquals("pasted from a chat app", Edit("a = 1", 5), tidyTyping("", "a\u00A0= 1", 5))
    }

    @Test fun highlightFindsWordsNotParts() {
        assertEquals(listOf(0..2 to Token.KEYWORD, 14..14 to Token.NUMBER, 17..20 to Token.COMMENT), highlight("for format in 5: # if").let { it.filter { t -> t.second != Token.KEYWORD || t.first.first == 0 } })
    }

    @Test fun commonErrorsHaveHelp() {
        val fallback = errorHelp("Whatever", "")
        assertTrue("[[1600]]" in errorHelp("ValueError", "Expected 2D array, got 1D array instead:\narray=[1600.]."))
        assertTrue("barabar" in errorHelp("ValueError", "Found input variables with inconsistent numbers of samples: [3, 2]"))
        assertTrue("a typo in a name is not a missing library", "Spelling" in errorHelp("ImportError", "cannot import name 'LinearRegresion' from 'sklearn.linear_model'"))
        assertEquals("input() yahan nahi chalta.", errorHelp("RuntimeError", "input() yahan nahi chalta."))
        listOf("UnboundLocalError", "RecursionError", "FileNotFoundError", "OverflowError", "LinAlgError", "NameError", "SyntaxError", "IndentationError", "TypeError", "ModuleNotFoundError", "NotFittedError").forEach { assertTrue(errorHelp(it, "") != fallback) }
    }
}
