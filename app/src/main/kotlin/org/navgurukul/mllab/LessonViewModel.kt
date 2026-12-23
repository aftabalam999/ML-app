package org.navgurukul.mllab

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

sealed interface LabState {
    data object NotDownloaded : LabState
    data class Downloading(val bytes: Long) : LabState
    data object Off : LabState // downloaded, Python not started
    data object Starting : LabState
    data object Ready : LabState
}

data class CellResult(val output: String = "", val error: String? = null, val help: String? = null, val ms: Long? = null)

class LessonViewModel(private val app: Application) : AndroidViewModel(app), RunnerEvents {
    val lesson = Lesson.parse(asset("lessons/linear-regression.json"))
    val lab = CodeLab(asset("codelab.json"), app.noBackupFilesDir)
    private val saved = app.getSharedPreferences("cells", Context.MODE_PRIVATE)
    private val runner = PythonRunner(app, lab, lesson.json, this)

    // One line for the whole lesson: fingers, gradient descent and Python all move the same one.
    var line by mutableStateOf(Line(0.02, 20.0))
    var steps by mutableStateOf(0)
        private set
    val bestError = lesson.points.mse(lesson.points.bestLine())
    val error get() = lesson.points.mse(line)

    var labState by mutableStateOf(if (lab.isReady) LabState.Off else LabState.NotDownloaded)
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

    private var waiting: Cell? = null
    private var runId = 0
    private var download: Job? = null
    private val measured = linkedMapOf<String, String>()

    private fun asset(path: String) = app.assets.open(path).bufferedReader().use { it.readText() }
    private val allCells = lesson.cells + lesson.challenge

    // Gradient descent
    fun restartDescent() { steps = 0; line = Line(0.0, 10.0) }
    fun descend(times: Int) { repeat(times) { line = lesson.points.descend(line) }; steps += times }

    // Code
    fun code(cell: Cell) = saved.getString(cell.id, null) ?: cell.code
    fun saveCode(cell: Cell, code: String) = saved.edit().putString(cell.id, code).apply()
    fun resetCode(cell: Cell) { saved.edit().remove(cell.id).apply(); results.remove(cell.id) }

    fun run(cell: Cell) {
        if (runningCell != null) return
        problem = null
        when (labState) {
            LabState.Ready -> runNow(cell)
            LabState.NotDownloaded -> { waiting = cell; askDownload = true }
            is LabState.Downloading -> waiting = cell
            LabState.Starting -> { waiting = cell; runningCell = cell.id }
            LabState.Off -> { waiting = cell; runningCell = cell.id; startPython() }
        }
    }

    private fun runNow(cell: Cell) {
        runningCell = cell.id
        loadingPackage = false
        results[cell.id] = CellResult()
        if (cell.watch != null) challengeCorrect = null
        runner.run(++runId, code(cell), cell.watch)
    }

    fun stop() {
        if (labState == LabState.Ready) runner.stop()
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
        labState = LabState.Downloading(lab.downloadedBytes)
        download = viewModelScope.launch {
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
            if (failure == null && lab.isReady) {
                measured["Download"] = "${mb(lab.totalBytes - had)} MB, ${(SystemClock.elapsedRealtime() - began) / 1000} s"
                labState = LabState.Off
                waiting?.let(::run)
            } else {
                labState = LabState.NotDownloaded
                waiting = null
                problem = if (failure is CodeLab.NoSpace) "Phone mein jagah kam hai. Kareeb ${mb(lab.totalBytes) + 20} MB khaali karo, phir dobara try karo."
                else "Download ruk gaya. Internet check karke dobara try karo, jitna ho chuka hai wahin se aage badhega."
            }
        }
    }

    fun pauseDownload() {
        download?.cancel()
        waiting = null
        labState = LabState.NotDownloaded
    }

    // From Python
    private fun current(id: Int) = runningCell?.takeIf { id == runId }

    override fun onReady(startMs: Long) {
        measured["Python start"] = "$startMs ms"
        labState = LabState.Ready
        val next = waiting
        waiting = null
        if (next != null) runNow(next) else runningCell = null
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
        if (loadingPackage) measured["$cell (pehli baar)"] = "$ms ms" else measured[cell] = "$ms ms"
        measured["Python memory"] = "$heapMb MB"
        allCells.first { it.id == cell }.watch?.let { name ->
            challengeCorrect = values[name]?.let { abs(it - lesson.challengeAnswer) < 0.5 } ?: false
        }
        finish()
    }

    override fun onError(runId: Int, name: String, message: String, line: Int) {
        val cell = current(runId) ?: return
        val where = if (line > 0) "Line $line: " else ""
        results[cell] = (results[cell] ?: CellResult()).copy(error = "$where$name: $message", help = errorHelp(name, message))
        finish()
    }

    override fun onStopped(runId: Int?, timedOut: Boolean) {
        runningCell?.let { cell ->
            results[cell] = (results[cell] ?: CellResult()).copy(
                error = if (timedOut) "60 second se zyada chala, isliye rok diya." else "Rok diya.",
                help = "Python naya shuru hua hai. Pehle wale cells dobara chalao.",
            )
        }
        labState = LabState.Starting
        finish()
    }

    override fun onBroken(message: String, outOfMemory: Boolean) {
        labState = LabState.Off
        val cell = runningCell ?: lesson.cells.first().id
        waiting = null
        measured["Problem"] = if (outOfMemory) "out of memory" else message.take(300)
        val help = if (outOfMemory) "Phone ki memory kam pad gayi, isliye Android ne Python band kar diya. Doosre apps band karke dobara Run karo."
        else "Dobara Run karo. Phir bhi na chale toh Play Store se Chrome aur Android System WebView update karo."
        // Shown at the cell the learner is looking at, not at the top of the page.
        results[cell] = (results[cell] ?: CellResult()).copy(error = "Python band ho gaya.", help = help)
        finish()
    }

    private fun finish() { runningCell = null; loadingPackage = false }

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
}

fun mb(bytes: Long) = (bytes + 500_000) / 1_000_000
