package org.navgurukul.mllab

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.webkit.WebView
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

sealed interface LabState {
    /** [bytes] already on the phone from a download that stopped. */
    data class NotDownloaded(val bytes: Long) : LabState
    data class Downloading(val bytes: Long) : LabState
    data object Off : LabState // downloaded, Python not started
    data object Starting : LabState
    data object Ready : LabState
}

data class CellResult(val output: String = "", val error: String? = null, val help: String? = null, val ms: Long? = null)

sealed interface Screen {
    data object Login : Screen
    data object Start : Screen
    data object Home : Screen
    data object Badges : Screen
    data object Revision : Screen
    data object Own : Screen
    data class OwnOpen(val id: String) : Screen
    data object OwnNew : Screen
    data object Bugs : Screen
    data object BugOpen : Screen
    data class Cards(val deck: Deck) : Screen
    data object Tables : Screen
    data object TableNew : Screen
    data class TableOpen(val id: String) : Screen
    data object Interview : Screen
    data class Certified(val track: Track) : Screen
    data object Notes : Screen
    data class NoteOpen(val id: String) : Screen
    data class Lessons(val track: Track) : Screen
    data object LessonOpen : Screen
}

class LessonViewModel(private val app: Application) : AndroidViewModel(app), RunnerEvents {
    val account = Account(app)
    val catalog = Catalog.parse(asset("courses.json"), ::asset)
    val lab = CodeLab(asset("codelab.json"), app.noBackupFilesDir, if (BuildConfig.PYTHON_INSIDE) { name -> app.assets.open("codelab/$name") } else null)
    private val saved = app.getSharedPreferences("cells", Context.MODE_PRIVATE)
    private val progress = app.getSharedPreferences("progress", Context.MODE_PRIVATE)
    val own = OwnModels(app.getSharedPreferences("own_model", Context.MODE_PRIVATE))
    val tables = OwnTables(app.getSharedPreferences("own_data", Context.MODE_PRIVATE))
    val notebooks = Notebooks(app.getSharedPreferences("notebooks", Context.MODE_PRIVATE))
    private val runner = PythonRunner(app, lab, this)

    /** Set at the end of init, as it depends on what is saved. */
    var screen by mutableStateOf<Screen>(Screen.Login)
        private set
    var lesson by mutableStateOf(catalog.tracks.first().lessons.first())
        private set
    /** Ids of lessons whose challenge was solved. */
    var done by mutableStateOf(progress.getStringSet("done", emptySet())!!.mapNotNull { it.toIntOrNull() }.toSet())
        private set
    fun finished(track: Track) = catalog.finished(track.lessons, done)
    /** Ids of the deck cards the learner once knew. Like quiz questions they come back after some days: see [isKnown]. */
    var known by mutableStateOf(progress.getStringSet("known", emptySet())!!.mapNotNull { it.toIntOrNull() }.toSet())
        private set
    fun isKnown(card: DeckCard) = card.id in known && reviews[cardKey(card.id)]?.isDue(today) != true
    /** Cards the learner knew that are waiting for another look. */
    fun isAgain(card: DeckCard) = card.id in known && !isKnown(card)
    fun again(deck: Deck) = deck.cards.count(::isAgain)

    fun know(card: DeckCard, yes: Boolean) {
        remember(cardKey(card.id), yes)
        keepKnown(if (yes) known + card.id else known - card.id)
        if (!yes) return
        // A handful of cards is a day's work, like a quiz.
        val before = progress.getString("cards", "")!!.split(' ').takeIf { it.first() == "$today" }?.drop(1).orEmpty().toSet()
        val seen = before + "${card.id}"
        progress.edit().putString("cards", (listOf("$today") + seen).joinToString(" ")).apply()
        cardsToday = seen.size
        if (seen.size == CARDS_A_DAY) countToday()
    }
    /** Different cards marked as known today. */
    var cardsToday by mutableIntStateOf(progress.getString("cards", "")!!.split(' ').let { if (it.first() == "${dayOf(System.currentTimeMillis())}") it.size - 1 else 0 })
        private set
    private fun keepKnown(ids: Set<Int>) {
        known = ids
        progress.edit().putStringSet("known", ids.map { it.toString() }.toSet()).apply()
    }
    val next get() = catalog.after(lesson)
    /** Nothing is left to do in the open lesson's track; its last lesson alone is not enough. */
    val trackDone get() = catalog.trackOf(lesson).lessons.none(::isOpen)

    /** Id of the lesson opened last, or -1. */
    private var last by mutableIntStateOf(progress.getInt("last", -1))
    val started get() = last >= 0 || quizBest.isNotEmpty() || catalog.lessons.any { it.id in done }
    /** What to do next: the lesson left unfinished, or the first unfinished one of its track, or of any track. */
    val suggested: Lesson?
        get() {
            val all = catalog.tracks.flatMap { it.lessons }
            val recent = all.find { it.id == last }
            if (recent != null && recent.id !in done) return recent
            val track = recent?.let(catalog::trackOf) ?: catalog.tracks.find { it.id == path } ?: catalog.tracks.first { it.id == "ml" }
            // After a track comes the one below it, not the one before.
            val onwards = catalog.tracks.dropWhile { it != track }.flatMap { it.lessons }
            return (onwards + all).firstOrNull(::isOpen)
        }

    /** Still to do. The very first lesson came later: whoever solved another Python lesson does not need it. */
    fun isOpen(lesson: Lesson) = lesson.id !in done && !(lesson.slug == "py-start" && catalog.trackOf(lesson).lessons.any { it.id in done })

    // Where to start. Asked once, before the first lesson, and again whenever the learner wants to change it.
    /** Id of the track to start with, [Backup.LATER] if the learner did not want to say, or null if not asked yet. */
    var path by mutableStateOf(progress.getString("path", null))
        private set
    /** The short check for those who know some Python, while it is open. */
    var check by mutableStateOf<QuizRun?>(null)
        private set
    /** True once a path is chosen, to show it before the first lesson. */
    var pathShown by mutableStateOf(false)
        private set
    private val firstScreen get() = if (path == null && last < 0 && done.isEmpty() && quizBest.isEmpty()) Screen.Start else Screen.Home
    /** Nowhere to go back to: the phone's back button closes the app. */
    val atRoot get() = screen == Screen.Login || screen == Screen.Home || (screen == Screen.Start && check == null && !pathShown && firstScreen == Screen.Start)

    fun askPath() { check = null; pathShown = false; screen = Screen.Start }
    /** One question from each of four Python lessons, already in this app and known to be right. */
    fun startCheck() { check = QuizRun(CHECK.map { (id, i) -> catalog.lessons.first { it.id == id }.quiz[i] }) }
    fun nextCheck() {
        val quiz = check ?: return
        quiz.next()
        if (quiz.finished) choosePath(if (quiz.score >= CHECK.size - 1) "ml" else "python")
    }
    fun choosePath(id: String) {
        path = id
        pathShown = true
        // On another track the home screen suggests the new path; on the same one the learner keeps their place.
        if (catalog.lessons.find { it.id == last }?.let { catalog.trackOf(it).id } != id) last = -1
        progress.edit().putString("path", id).putInt("last", last).apply()
    }
    fun skipPath() {
        if (path == null) { path = Backup.LATER; progress.edit().putString("path", path).apply() }
        screen = Screen.Home
    }

    // Updates. The app looks for one only when the learner taps the button on the home screen.
    private val updater by lazy { Updater(app) }
    /** What the last look found, or null before the first. */
    var updateCheck by mutableStateOf<Updater.Result?>(null)
        private set
    var updating by mutableStateOf(false)
        private set
    /** Bytes of the update downloaded so far, or null when no download is running. */
    var updateBytes by mutableStateOf<Long?>(null)
        private set
    var updateFailed by mutableStateOf(false)
        private set

    /** Looks for a newer version and, if there is one, downloads it and opens Android's installer. */
    fun checkForUpdate() {
        if (!BuildConfig.SELF_UPDATE) return // Play updates its version, and forbids any other way
        if (updating) return
        updating = true
        updateFailed = false
        updateCheck = null
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { updater.check() }
                updateCheck = result
                if (result is Updater.Result.Newer) install(result.update)
            } finally {
                updateBytes = null
                updating = false
            }
        }
    }

    private suspend fun install(update: Update) {
        updateBytes = 0
        val apk = withContext(Dispatchers.IO) {
            val job = coroutineContext
            var shown = 0L
            runCatching {
                updater.download(update, { bytes -> if (bytes - shown > 100_000) { shown = bytes; viewModelScope.launch { if (updateBytes != null) updateBytes = bytes } } }, { job.isActive })
            }.getOrNull()
        }
        updateFailed = apk == null || runCatching { updater.install(apk) }.isFailure
    }

    fun enter() { if (account.signedIn) screen = firstScreen }
    fun leave() { screen = Screen.Login }
    fun showBadges() { screen = Screen.Badges }
    fun showOwn() { screen = Screen.Own }
    fun showBugs() { screen = Screen.Bugs }

    /** Opens a bug to repair. It is no lesson: where the learner was in the lessons stays as it is. */
    fun openBug(bug: Bug) {
        val was = last
        open(bug.lesson)
        last = was
        progress.edit().putInt("last", was).apply()
        screen = Screen.BugOpen
    }
    private val bugIds = catalog.bugs.flatMap { g -> g.bugs.map { it.lesson.id } }.toSet()
    val bugsFixed get() = done.count { it in bugIds }
    /** The bug after the open one that is not repaired yet, or null. */
    val nextBug: Bug? get() = catalog.bugs.flatMap { it.bugs }.let { all -> (all.dropWhile { it.lesson != lesson }.drop(1) + all).firstOrNull { it.lesson.id !in done && it.lesson != lesson } }
    fun openOwn(id: String) { newStreak = null; screen = Screen.OwnOpen(id) }
    fun newOwn() { screen = Screen.OwnNew }
    fun createOwn(name: String, things: List<String>) { own.create(name, things, clock())?.let { openOwn(it.id) } }
    fun showTables() { screen = Screen.Tables }
    fun newTable() { screen = Screen.TableNew }
    fun openTable(id: String) { screen = Screen.TableOpen(id) }
    fun createTable(name: String, x: String, y: String, rows: List<Entry> = emptyList(), more: List<String> = emptyList(), yesNo: Boolean = false) { tables.create(name, x, y, rows, clock(), more, yesNo)?.let { openTable(it.id) } }
    fun openSample(sample: OwnTable) = tables.copyOf(sample)?.let { openTable(it.id) } ?: createTable(sample.name, sample.xName, sample.yName, sample.rows, sample.more, sample.yesNo)

    // Mock interview (Interview.kt)
    /** The interview under way or just finished, or null before the first. */
    var interview by mutableStateOf<MockInterview?>(null)
        private set
    fun showInterview() {
        if (interview?.finished == true) interview = null
        newStreak = null
        screen = Screen.Interview
    }
    fun startInterview() { newStreak = null; interview = MockInterview.from(catalog.decks.first { it.id == "interview" }, ::isKnown) }
    /** A good answer marks the card as known, so it comes back later like any other; the others are to be learned again. */
    fun markInterview(mark: Mark) {
        val run = interview ?: return
        val card = run.cards.getOrNull(run.index) ?: return
        if (!run.mark(mark)) return
        know(card, mark == Mark.WELL)
        if (run.finished) countToday()
    }
    /** The card to show open when its deck opens. */
    var cardToOpen = -1
        private set
    fun showCard(card: DeckCard) {
        cardToOpen = card.id
        show(catalog.decks.first { card in it.cards })
        cardsFromInterview = true
    }
    fun cardOpened() { cardToOpen = -1 }
    private var cardsFromInterview = false

    // Certificate of a finished track (Certificate.kt)
    /** The name on certificates. It stays on this phone and is not in the backup file. */
    var certificateName by mutableStateOf(progress.getString("certificate-name", null))
        private set
    fun nameCertificate(name: String) {
        certificateName = Certificate.tidyName(name).ifEmpty { return }
        progress.edit().putString("certificate-name", certificateName).apply()
    }
    fun hasCertificate(track: Track) = finished(track) == track.lessons.size
    /** The day a track was finished, or, for one finished before certificates existed, the day this was first asked. */
    fun finishedOn(track: Track): Long {
        val key = "finished/${track.id}"
        return progress.getLong(key, 0).takeIf { it > 0 } ?: clock().also { progress.edit().putLong(key, it).apply() }
    }
    fun showCertificate(track: Track) { if (hasCertificate(track)) screen = Screen.Certified(track) }

    // Khaali notebook (Notebook.kt)
    fun showNotebooks() { screen = Screen.Notes }
    fun newNotebook() { notebooks.create(clock())?.let { openNotebook(it.id) } }
    /** Like a bug, a notebook is no lesson: the learner's place in the lessons stays as it is. */
    fun openNotebook(id: String) {
        load((notebooks.all[id] ?: return).asLesson())
        screen = Screen.NoteOpen(id)
    }
    fun addNotebookCell() = changeCells { notebooks.addCell(it) }
    fun removeNotebookCell(cell: Cell) {
        if (runningCell != null) return // the button is off then, but a tap may be on its way
        changeCells { notebooks.removeCell(it, cell.id) }
        results.remove(cell.id)
        ran -= cell.id
        failed -= cell.id
    }
    private fun changeCells(how: (String) -> Unit) {
        val id = notebook ?: return
        how(id)
        notebooks.all[id]?.let { lesson = it.asLesson() }
    }
    fun deleteNotebook(id: String) {
        if (runningCell != null) stop()
        notebooks.forget(id)
        screen = Screen.Notes
    }
    /** Id of the open notebook, or null when a lesson or a bug is open. */
    private val notebook get() = lesson.slug.takeIf { lesson.id == Notebook.LESSON_ID }
    /**
     * Cells of the open notebook that stopped with an error or were stopped, and not changed since. They do not run by
     * themselves before a later cell: a loop without an end would come back each time.
     */
    private val failed = mutableSetOf<String>()

    fun show(track: Track) { screen = Screen.Lessons(track) }
    fun show(deck: Deck) { newStreak = null; cardsFromInterview = false; screen = Screen.Cards(deck) }

    /** One step back. False on the first screen, where the phone's back button should close the app. */
    fun back(): Boolean {
        screen = when (val now = screen) {
            Screen.LessonOpen -> cardsBehind ?: Screen.Lessons(catalog.trackOf(lesson))
            is Screen.Lessons, Screen.Badges, Screen.Revision, Screen.Own -> Screen.Home
            is Screen.OwnOpen, Screen.OwnNew -> Screen.Own
            is Screen.Certified -> Screen.Lessons(now.track)
            is Screen.Cards -> if (cardsFromInterview) Screen.Interview.also { cardsFromInterview = false } else Screen.Home
            Screen.Bugs, Screen.Tables, Screen.Notes, Screen.Interview -> Screen.Home
            is Screen.TableOpen, Screen.TableNew -> Screen.Tables
            Screen.BugOpen -> Screen.Bugs
            is Screen.NoteOpen -> Screen.Notes
            Screen.Start -> if (check != null && !pathShown) { check = null; Screen.Start } else if (firstScreen == Screen.Home) Screen.Home else return false
            else -> return false
        }
        return true
    }

    /** The cards from which the open lesson was opened: back leads there. */
    private var cardsBehind: Screen.Cards? = null

    fun open(lesson: Lesson) {
        cardsBehind = screen as? Screen.Cards // going on to the next lesson leaves the cards behind
        load(lesson)
        // A lesson looked up from a card does not move the learner's place in their own track.
        if (cardsBehind == null) {
            last = lesson.id
            progress.edit().putInt("last", lesson.id).apply()
        }
        screen = Screen.LessonOpen
    }

    /** The long explanation of the open lesson, or null if it has none. Read when the lesson opens: all of them at once would slow the start. */
    var detail by mutableStateOf<Detail?>(null)
        private set
    private val details = app.assets.list("details").orEmpty().toSet()
    private val films = app.assets.list("films").orEmpty().toSet()

    // The video of the open lesson. A download goes on when the learner opens another lesson.
    val videos = Videos(asset("videos.json"), app.noBackupFilesDir)
    var video by mutableStateOf<Videos.Video?>(null)
        private set
    /** The open lesson's video is on the phone. */
    var videoHere by mutableStateOf(false)
        private set
    /** The lesson whose video is downloading, and how much of it is there. */
    var videoLoading by mutableStateOf<String?>(null)
        private set
    var videoBytes by mutableStateOf(0L)
        private set
    var videoProblem by mutableStateOf<String?>(null)
        private set
    /** The file on screen, or null. */
    var watching by mutableStateOf<File?>(null)
        private set
    var watchedTo by mutableIntStateOf(0)
    var videoPlaying by mutableStateOf(false)
    private var videoJob: Job? = null
    private val videoTurn = Mutex()

    fun getVideo() {
        val video = video ?: return
        if (videoLoading == video.slug) return
        videoJob?.cancel()
        videoProblem = null
        val loader = videos.loader(video)
        videoLoading = video.slug
        videoBytes = loader.downloadedBytes
        // One at a time; a cancelled one may still be writing its last piece.
        videoJob = viewModelScope.launch { videoTurn.withLock {
            val failure = withContext(Dispatchers.IO) {
                val job = coroutineContext
                var shown = 0L
                runCatching {
                    loader.download({ bytes -> if (bytes - shown > 200_000) { shown = bytes; viewModelScope.launch { if (videoLoading == video.slug) videoBytes = bytes } } }, { job.isActive })
                }.exceptionOrNull()
            }
            videoLoading = null
            if (this@LessonViewModel.video == video) {
                videoHere = videos.file(video) != null
                if (!videoHere) videoProblem = if (failure is CodeLab.NoSpace) "Phone mein jagah kam hai. Kareeb ${mb(video.size) + 20} MB khaali karo, phir dobara try karo."
                else "Download ruk gaya. Internet check karke dobara try karo, jitna ho chuka hai wahin se aage badhega."
            }
        } }
    }

    fun pauseVideo() { videoJob?.cancel(); videoLoading = null }

    fun removeVideo() {
        video?.let(videos::remove)
        videoHere = false
    }

    fun watch() {
        watchedTo = 0
        videoPlaying = true
        watching = video?.let(videos::file)
    }

    /** Was the phone upright when the video began? Then the app goes back to that when it closes. */
    var uprightBefore = true

    fun closeVideo() { watching = null; videoPlaying = false }

    /** Puts [lesson] on the table: nothing run yet, and a clean Python. */
    private fun load(lesson: Lesson) {
        if (runningCell != null) stop()
        finish()
        waiting = null
        ran.clear()
        failed.clear()
        places.clear()
        this.lesson = lesson
        detail = if ("${lesson.slug}.json" in details) Detail.parse(asset("details/${lesson.slug}.json"), if ("${lesson.slug}.json" in films) Film.parseAll(asset("films/${lesson.slug}.json")) else emptyMap()) else null
        video = videos[lesson.slug].takeIf { detail != null }
        videoHere = video?.let { videos.file(it) } != null
        videoProblem = null
        quiz = QuizRun(lesson.quiz)
        step = if (lesson.id in done) null else progress.getString("step/${lesson.id}", null)
        results.clear()
        newStreak = null
        challengeCorrect = null
        helpOpen = 0
        problem = null
        line = FIRST
        steps = 0
        errorBefore = null
        descentLine = START
        runner.setLesson(lesson.pythonJson)
    }

    /** Name of the open lesson's step, or null for its first. Saved, so an unfinished lesson opens where it was left. */
    var step by mutableStateOf<String?>(null)
        private set
    /** How far each step of the open lesson is scrolled, so a look at another step does not lose the place. */
    private val places = mutableMapOf<String, ScrollState>()
    fun place(step: String) = places.getOrPut(step) { ScrollState(0) }
    fun moveTo(step: String) {
        this.step = step
        progress.edit().putString("step/${lesson.id}", step).apply()
    }

    // One line for the whole lesson: fingers, gradient descent and Python all move the same one.
    var line by mutableStateOf(FIRST)
    var steps by mutableIntStateOf(0)
        private set
    /** Error before the last press of Next, or null at the start. */
    var errorBefore by mutableStateOf<Double?>(null)
        private set
    private var descentLine = START
    /** The house-price data, for the lessons that draw it. */
    private val points get() = lesson.points ?: NO_POINTS
    val bestError get() = points.mse(points.bestLine())
    val error get() = points.mse(line)

    var labState by mutableStateOf(if (lab.isReady) LabState.Off else LabState.NotDownloaded(lab.downloadedBytes))
        private set
    var problem by mutableStateOf<String?>(null)
        private set
    var askDownload by mutableStateOf(false)
    var runningCell by mutableStateOf<String?>(null)
        private set
    var loadingPackage by mutableStateOf(false)
        private set
    val results = mutableStateMapOf<String, CellResult>()
    var challengeCorrect by mutableStateOf<Boolean?>(null)
        private set
    /** How much help for the challenge is open: first the hints, then the solution. */
    var helpOpen by mutableIntStateOf(0)
        private set
    fun openHelp() { helpOpen = (helpOpen + 1).coerceAtMost(lesson.challenge.hints.size + 1) }

    private var waiting: Cell? = null
    /** Cells of this lesson that have run in the Python that is open now, so their variables exist. */
    private val ran = mutableSetOf<String>()
    private val queue = ArrayDeque<Cell>()
    private var target: Cell? = null
    private var runId = 0
    private var download: Job? = null
    private val downloading = Mutex()
    private val measured = linkedMapOf<String, String>()

    private fun asset(path: String) = app.assets.open(path).bufferedReader().use { it.readText() }

    // Quiz
    var quiz by mutableStateOf(QuizRun(emptyList()))
        private set
    /** Best quiz score per lesson id. */
    val quizBest = mutableStateMapOf<Int, Int>().apply {
        catalog.tracks.flatMap { it.lessons }.forEach { l -> progress.getInt("quiz/${l.id}", -1).let { if (it >= 0) put(l.id, it) } }
    }

    fun pick(option: String) {
        val i = quiz.index
        if (quiz.finished || quiz.picked != null) return
        quiz.pick(option)
        remember("${lesson.id}/$i", quiz.picked == quiz.question.right)
    }

    fun nextQuestion() {
        quiz.next()
        if (quiz.finished && quiz.score > (quizBest[lesson.id] ?: -1)) {
            quizBest[lesson.id] = quiz.score
            progress.edit().putInt("quiz/${lesson.id}", quiz.score).apply()
        }
        if (quiz.finished) countToday()
    }

    fun restartQuiz() { quiz = QuizRun(lesson.quiz); newStreak = null }

    // Revision: quiz questions the learner answered come back after some days (Review.kt).
    private val reviews = mutableStateMapOf<String, Review>()
    var revision by mutableStateOf(QuizRun(emptyList()))
        private set
    var revisionItems by mutableStateOf(emptyList<ReviewItem>())
        private set
    val due: List<ReviewItem>
        get() = catalog.tracks.flatMap { it.lessons }.flatMap { l -> l.quiz.mapIndexed { i, q -> ReviewItem("${l.id}/$i", l, q) } }
            .filter { item -> reviews[item.key]?.isDue(today) == true }

    private fun remember(key: String, right: Boolean) {
        refreshDay()
        val next = Review.after(reviews[key], right, today)
        reviews[key] = next
        progress.edit().putString("review/$key", next.toString()).apply()
    }

    fun startRevision() {
        // What went wrong last time first, as promised for the next day, but it may fill only half the sitting. Then the
        // longest waiting; those due on the same day in a new order each time.
        val waiting = due.shuffled().sortedBy { reviews.getValue(it.key).due }
        val wrong = waiting.filter { reviews.getValue(it.key).box == 0 }.sortedByDescending { reviews.getValue(it.key).due }.take(Review.SITTING / 2)
        revisionItems = (wrong + (waiting - wrong.toSet())).take(Review.SITTING)
        if (revisionItems.isEmpty()) return
        revision = QuizRun(revisionItems.map { it.question })
        newStreak = null
        screen = Screen.Revision
    }

    fun pickRevision(option: String) {
        if (revision.finished || revision.picked != null) return
        val item = revisionItems[revision.index]
        revision.pick(option)
        remember(item.key, option == item.question.right)
    }

    fun nextRevision() {
        if (revision.finished) return
        revision.next()
        if (revision.finished) countToday()
    }

    // Backup
    private fun work() = Backup(done, days, earned, quizBest.toMap(), reviews.toMap(), saved.all.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap(), last, own.all, own.right, path, known, tables.all, notebooks.all)
    fun backup(): String = work().toJson()

    /** Adds the work in a backup file to what is on this phone. False if [json] is not a backup of this app. */
    fun restore(json: String): Boolean {
        refreshDay()
        val other = Backup.parse(json, catalog, today) ?: return false
        val all = work() + other
        path = all.path
        keepKnown(all.known)
        tables.restore(all.tables)
        notebooks.restore(all.notebooks)
        saved.edit().apply { all.code.forEach { (key, code) -> putString(key, code) } }.apply()
        progress.edit().apply {
            putStringSet("done", all.done.map { it.toString() }.toSet())
            putStringSet("days", all.days.map { it.toString() }.toSet())
            putStringSet("badges", all.badges)
            all.quiz.forEach { (id, score) -> putInt("quiz/$id", score) }
            all.review.forEach { (key, review) -> putString("review/$key", review.toString()) }
            putInt("last", all.last)
            putString("path", all.path)
        }.apply()
        done = all.done
        days = all.days
        earned = all.badges
        quizBest.putAll(all.quiz)
        reviews.putAll(all.review)
        last = all.last
        own.restore(all.models, all.guessed)
        startReviews()
        award() // badges this version gives for that work
        return true
    }

    /** Questions of quizzes finished before revision existed, or whose record is missing, wait from today. */
    private fun startReviews() {
        // Cards marked before version 0.24, when none came back yet. Spread over two weeks, not all on one day.
        val old = known.sorted().map(::cardKey).filter { it !in reviews }.withIndex().associate { (i, key) -> key to Review(1, today + Review.WAIT[1] + i % 14) }
        if (old.isNotEmpty()) progress.edit().apply { old.forEach { (key, review) -> putString("review/$key", "$review") } }.apply()
        reviews.putAll(old)
        val missing = catalog.tracks.flatMap { it.lessons }.filter { it.id in quizBest }.flatMap { l -> l.quiz.indices.map { "${l.id}/$it" } }.filter { it !in reviews }
        if (missing.isEmpty()) return
        progress.edit().apply { missing.forEach { putString("review/$it", Review(0, today).toString()) } }.apply()
        missing.forEach { reviews[it] = Review(0, today) }
    }

    // Streak and badges
    /** Replaced in tests. */
    internal var clock: () -> Long = System::currentTimeMillis
    private var days by mutableStateOf(progress.getStringSet("days", emptySet())!!.mapNotNull { it.toIntOrNull() }.toSet())
    private var today by mutableIntStateOf(dayOf(clock()))
    val streak get() = Streak(days, today)
    val work get() = Work(done - bugIds, catalog.lessons.count { quizBest[it.id] == it.quiz.size }, streak.best, own.right, bugsFixed)
    val badges = badgesFor(catalog)
    /** Ids of earned badges. Saved, so a badge stays even if its section gets more lessons later. */
    var earned by mutableStateOf(progress.getStringSet("badges", emptySet())!!.toSet())
        private set
    /** Badges earned just now and not seen yet, shown one at a time over whatever screen is open. */
    var unlocked by mutableStateOf(emptyList<Badge>())
        private set
    fun closeUnlocked() { unlocked = unlocked.drop(1) }
    /** The streak, when the quiz or challenge on screen was the first of the day. */
    var newStreak by mutableStateOf<Int?>(null)
        private set

    init {
        award() // work done before badges existed counts too
        progress.all.forEach { (key, value) -> if (key.startsWith("review/")) Review.parse(value.toString())?.let { reviews[key.removePrefix("review/")] = it } }
        startReviews()
        enter()
    }

    /** Called when the app comes back to the screen: it may be another day by now. */
    fun refreshDay() {
        val now = dayOf(clock())
        if (now != today) { cardsToday = 0; newStreak = null }
        today = now
    }

    // The daily reminder (Reminder.kt).
    val reminder = Reminder(app)
    /** Whether the phone lets the app show it. The learner can change that outside the app, so it is looked up again on return. */
    var reminderAllowed by mutableStateOf(reminder.isAllowed())
        private set
    /** The offer on the home screen. After a choice it stays until closed, to show what was set, or that the phone refuses. */
    var reminderOffer by mutableStateOf(!reminder.answered)
        private set
    fun closeReminderOffer() { if (!reminder.answered) reminder.decline(); reminderOffer = false }
    fun checkReminderAllowed() { reminderAllowed = reminder.isAllowed() }
    fun setReminder(minutes: Int?) { reminder.set(minutes, clock()); checkReminderAllowed() }
    /** The learner is in the app: the reminder has done its work, and a phone that dropped the alarm gets it again. */
    fun onShown() {
        refreshDay()
        checkReminderAllowed()
        reminder.hide()
        reminder.schedule()
    }

    private fun award(): List<Badge> {
        val fresh = badges.filter { it.id !in earned && it.isEarned(work) }
        if (fresh.isNotEmpty()) {
            earned = earned + fresh.map { it.id }
            progress.edit().putStringSet("badges", earned).apply()
        }
        return fresh
    }

    /** A quiz was finished or a challenge solved. */
    private fun countToday() {
        refreshDay()
        val first = today !in days
        if (first) {
            days = days + today
            progress.edit().putStringSet("days", days.map { it.toString() }.toSet()).apply()
        }
        newStreak = if (first) streak.current else null
        reminder.hide()
        unlocked = unlocked + award()
    }

    /** An answer of the learner's own model in its quiz. */
    fun judgeGuess(id: String, wasRight: Boolean) {
        own.judge(id, wasRight)
        unlocked = unlocked + award()
    }

    /** The quiz of one of the learner's own models is over. It counts for the day like any quiz. */
    var ownQuiz by mutableStateOf<OwnQuiz?>(null)
        private set
    /** The quiz of [project] that is under way, or a new one. */
    fun quizOf(project: Project): OwnQuiz = ownQuiz?.takeIf { it.id == project.id } ?: startOwnQuiz(project)
    fun startOwnQuiz(project: Project): OwnQuiz { newStreak = null; return OwnQuiz(project.id, project.questions()).also { ownQuiz = it } }
    fun finishOwnQuiz() = countToday()

    // Gradient descent
    fun restartDescent() { steps = 0; errorBefore = null; descentLine = START; line = START }

    /** Fingers or Python may have moved the line since; go back to where the steps left it. */
    fun openDescent() { line = descentLine }

    fun descend(times: Int) {
        errorBefore = points.mse(descentLine)
        repeat(times) { descentLine = points.descend(descentLine) }
        line = descentLine
        steps += times
    }

    // Code
    private fun key(cell: Cell) = "${lesson.id}/${cell.id}"
    fun code(cell: Cell) = notebook?.let { notebooks.code(it, cell.id) } ?: saved.getString(key(cell), null) ?: cell.code
    fun saveCode(cell: Cell, code: String) {
        val id = notebook ?: return saved.edit().putString(key(cell), code).apply()
        failed -= cell.id
        notebooks.setCode(id, cell.id, code)
    }
    fun resetCode(cell: Cell) { saved.edit().remove(key(cell)).apply(); results.remove(cell.id); if (cell.watch != null) challengeCorrect = null }

    fun run(cell: Cell) {
        if (runningCell != null) return
        problem = null
        // Python from before pandas was added to it: the rest is asked for only when the code needs it.
        if (lab.isReady && !lab.isComplete && (labState == LabState.Ready || labState == LabState.Off) && (before(cell) + cell).any { PANDAS.containsMatchIn(code(it)) }) {
            waiting = cell
            askDownload = true
            return
        }
        when (labState) {
            LabState.Ready -> runNow(cell)
            is LabState.NotDownloaded -> { waiting = cell; askDownload = true }
            is LabState.Downloading -> waiting = cell
            LabState.Starting -> { waiting = cell; runningCell = cell.id }
            LabState.Off -> { waiting = cell; runningCell = cell.id; startPython() }
        }
    }

    private fun before(cell: Cell) = lesson.cells.takeWhile { it.id != cell.id }.filter { cell in lesson.cells && it.id !in ran && it.id !in failed && code(it).isNotBlank() }

    /** Runs [cell], and before it any earlier cells whose variables Python does not have (after a restart, or skipped). */
    private fun runNow(cell: Cell) {
        target = cell
        queue.clear()
        queue += before(cell)
        queue += cell
        runNext()
    }

    private fun runNext() {
        val cell = queue.removeFirst()
        runningCell = cell.id
        loadingPackage = false
        results[cell.id] = CellResult()
        if (cell.watch != null) { challengeCorrect = null; newStreak = null }
        runner.run(++runId, code(cell), cell.watch)
    }

    fun stop() {
        if (labState == LabState.Ready) return runner.stop()
        // Still starting: Python may be slow or stuck, so shut it down. The next Run starts it again.
        val cell = runningCell ?: return
        runner.close()
        labState = LabState.Off
        waiting = null
        results[cell] = CellResult(error = "Rok diya.")
        finish()
    }

    private fun startPython() {
        labState = LabState.Starting
        runner.start()
    }

    // Download
    fun cancelAsk() { askDownload = false; waiting = null }

    fun startDownload() {
        askDownload = false
        problem = null
        if (download?.isActive == true) return
        if (labState == LabState.Ready) { runner.close(); ran.clear() } // it starts again with the new files
        labState = LabState.Downloading(lab.downloadedBytes)
        // A paused download may still be writing its last piece; never let two write the same file.
        download = viewModelScope.launch { downloading.withLock {
            val began = SystemClock.elapsedRealtime()
            val had = lab.downloadedBytes
            val failure = withContext(Dispatchers.IO) {
                val job = coroutineContext
                var shown = 0L
                runCatching {
                    lab.download(
                        onProgress = { bytes ->
                            if (bytes - shown > 300_000) { shown = bytes; viewModelScope.launch { if (labState is LabState.Downloading) labState = LabState.Downloading(bytes) } }
                        },
                        keepGoing = { job.isActive },
                    )
                }.exceptionOrNull()
            }
            if (failure == null && lab.isComplete) {
                measured["Download"] = "${mb(lab.totalBytes - had)} MB, ${(SystemClock.elapsedRealtime() - began) / 1000} s"
                labState = LabState.Off
                waiting?.let(::run)
            } else {
                labState = if (lab.isReady) LabState.Off else LabState.NotDownloaded(lab.downloadedBytes)
                waiting = null
                problem = if (failure is CodeLab.NoSpace) "Phone mein jagah kam hai. Kareeb ${mb(lab.totalBytes) + 20} MB khaali karo, phir dobara try karo."
                else "Download ruk gaya. Internet check karke dobara try karo, jitna ho chuka hai wahin se aage badhega."
            }
        } }
    }

    fun pauseDownload() {
        download?.cancel()
        waiting = null
        labState = if (lab.isReady) LabState.Off else LabState.NotDownloaded(lab.downloadedBytes)
    }

    // From Python
    private fun current(id: Int) = runningCell?.takeIf { id == runId }

    override fun onReady(startMs: Long) {
        measured["Python start"] = "$startMs ms"
        labState = LabState.Ready
        val next = waiting
        waiting = null
        runningCell = null
        if (next != null) run(next) // not runNow: it may need pandas, which is asked for only now
    }

    override fun onLoadingPackage(runId: Int) { loadingPackage = true }

    override fun onOutput(runId: Int, text: String) {
        val cell = current(runId) ?: return
        results[cell] = (results[cell] ?: CellResult()).let { it.copy(output = it.output + text) }
    }

    override fun onDraw(line: Line) { this.line = line }

    override fun onDone(runId: Int, ms: Long, heapMb: Int, values: Map<String, Double>) {
        val cell = current(runId) ?: return
        results[cell] = (results[cell] ?: CellResult()).copy(ms = ms)
        failed -= cell
        val name = if (notebook != null) "Notebook" else cell
        if (loadingPackage) measured["$name (pehli baar)"] = "$ms ms" else measured[name] = "$ms ms"
        measured["Python memory"] = "$heapMb MB"
        val challenge = lesson.challenge
        if (cell != challenge.cell.id) ran += cell
        else {
            ran.clear() // the challenge gives names like model and y other values; the cells must not read those
            val correct = values[challenge.cell.watch]?.let { abs(it - challenge.answer) < challenge.tolerance } ?: false
            challengeCorrect = correct
            if (correct && lesson.id !in done) {
                done = done + lesson.id
                progress.edit().putStringSet("done", done.map { it.toString() }.toSet()).apply()
                catalog.tracks.find { lesson in it.lessons }?.takeIf(::hasCertificate)?.let(::finishedOn) // its certificate carries this day
            }
            if (correct) countToday()
        }
        if (queue.isNotEmpty()) runNext() else finish()
    }

    override fun onError(runId: Int, name: String, message: String, line: Int) {
        val cell = current(runId) ?: return
        if (cell == lesson.challenge.cell.id) ran.clear() // it may have changed some before it failed
        if (notebook != null) failed += cell
        val where = if (line > 0) "Line $line: " else ""
        results[cell] = (results[cell] ?: CellResult()).copy(error = "$where$name: $message", help = if (lesson.id in bugIds) null else errorHelp(name, message)) // a bug's help would give its answer away: it has hints
        target?.takeIf { it.id != cell }?.let {
            val number = lesson.cells.indexOfFirst { c -> c.id == cell } + 1
            results[it.id] = CellResult(error = "Cell $number mein error hai.", help = if (notebook != null) "Is cell se pehle upar wale cells chalte hain. Cell $number theek karo, ya dobara Run dabao: tab yeh cell uske bina chalega."
            else "Yeh cell uske variables use karta hai. Pehle cell $number theek karo.")
        }
        finish()
    }

    override fun onStopped(runId: Int?, timedOut: Boolean) {
        runningCell?.let { cell ->
            if (notebook != null) failed += cell
            results[cell] = (results[cell] ?: CellResult()).copy(
                error = if (timedOut) "Bahut der chala, isliye rok diya." else "Rok diya.",
                help = "Python naya shuru hua hai. Zaroorat padne par pehle wale cells apne aap chal jaayenge.",
            )
        }
        ran.clear() // a new Python knows none of the old variables
        labState = LabState.Starting
        finish()
    }

    override fun onBroken(message: String, outOfMemory: Boolean) {
        labState = LabState.Off
        ran.clear()
        waiting = null
        measured["Problem"] = if (outOfMemory) "out of memory" else message.take(300)
        // Android often closes an idle Python in the background. Nothing was running, so there is nothing to report.
        val cell = runningCell ?: return finish()
        if (notebook != null) failed += cell
        val help = if (outOfMemory) "Phone ki memory kam pad gayi, isliye Android ne Python band kar diya. Doosre apps band karke dobara Run karo."
        else "Dobara Run karo. Phir bhi na chale toh Play Store se Chrome aur Android System WebView update karo."
        // Shown at the cell the learner is looking at, not at the top of the page.
        results[cell] = (results[cell] ?: CellResult()).copy(error = "Python band ho gaya.", help = help)
        finish()
    }

    private fun finish() { queue.clear(); target = null; runningCell = null; loadingPackage = false }

    /** For the prototype test on cheap phones. Shown on screen and copied by hand; never sent anywhere. */
    fun report(): String {
        val memory = ActivityManager.MemoryInfo().also { (app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it) }
        val web = if (Build.VERSION.SDK_INT >= 26) runCatching { WebView.getCurrentWebViewPackage()?.versionName }.getOrNull() else null
        return (listOf(
            "Phone" to "${Build.MANUFACTURER} ${Build.MODEL}",
            "Android" to "${Build.VERSION.RELEASE} (${Build.SUPPORTED_ABIS.firstOrNull()})",
            "RAM" to "${mb(memory.totalMem)} MB, khaali ${mb(memory.availMem)} MB",
            "WebView" to (web ?: "pata nahi"),
        ) + measured.toList()).joinToString("\n") { "${it.first}: ${it.second}" }
    }

    override fun onCleared() = runner.close()

    private companion object {
        val PANDAS = Regex("""(?m)^\s*(import|from)\s[^#\n]*\bpandas\b""")
        /** Lesson id and place in its quiz: **, index 0, == and return. School maths alone answers none of them. */
        val CHECK = listOf(1 to 1, 2 to 0, 3 to 0, 4 to 1)
        fun cardKey(id: Int) = "$CARD_KEY$id"
        val START = Line(0.0, 10.0)
        val FIRST = Line(0.02, 20.0)
        val NO_POINTS = Points(listOf(0.0, 1.0), listOf(0.0, 1.0))
    }
}

fun mb(bytes: Long) = (bytes + 500_000) / 1_000_000
