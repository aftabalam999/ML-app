package org.navgurukul.mllab

import android.annotation.SuppressLint
import android.annotation.TargetApi
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.InputStream

/** What the Python side tells the app. All calls arrive on the main thread. */
interface RunnerEvents {
    fun onReady(startMs: Long)
    fun onLoadingPackage(runId: Int)
    fun onOutput(runId: Int, text: String)
    fun onDraw(line: Line)
    fun onDone(runId: Int, ms: Long, heapMb: Int, values: Map<String, Double>)
    fun onError(runId: Int, name: String, message: String, line: Int)
    fun onStopped(runId: Int?, timedOut: Boolean)
    /** Python could not start, or Android closed it (usually too little memory). */
    fun onBroken(message: String, outOfMemory: Boolean)
}

/** Python inside a hidden WebView. The WebView can only read the bundled runner and the Code Lab files. */
class PythonRunner(private val context: Context, private val lab: CodeLab, private val events: RunnerEvents) {
    private val main = Handler(Looper.getMainLooper())
    private val config = JSONObject(context.assets.open("runner/headers.json").bufferedReader().use { it.readText() })
    private val headers = config.getJSONObject("headers").let { h -> h.keys().asSequence().associateWith { h.getString(it) } }
    private val mime = config.getJSONObject("mime")
    private var web: WebView? = null
    private var lessonJson = "{}"

    /**
     * The first WebView of an app blocks the main thread while it loads. Let the tap finish and "starting" appear
     * first, or a slow phone reports "app isn't responding".
     */
    fun start() {
        close()
        main.postDelayed(::open, 100)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun open() {
        val view = try {
            WebView(context)
        } catch (e: Exception) { // no WebView on the phone, or it is being updated right now
            return events.onBroken(e.message ?: "WebView", outOfMemory = false)
        }
        web = view
        view.settings.javaScriptEnabled = true
        view.settings.allowFileAccess = false
        view.settings.allowContentAccess = false
        view.webViewClient = Client()
        view.addJavascriptInterface(Bridge(view), "Host")
        view.loadUrl("https://$HOST/runner/index.html")
    }

    /** Gives Python a clean notebook with this lesson's data. Python and its libraries stay loaded. */
    fun setLesson(json: String) {
        lessonJson = json
        js("runner.setLesson($json)")
    }

    fun run(runId: Int, code: String, watch: String?) =
        js("runner.run($runId, ${JSONObject.quote(code)}, ${JSONArray(listOfNotNull(watch))})")

    fun stop() = js("runner.stop()")

    fun close() {
        main.removeCallbacksAndMessages(null)
        web?.destroy()
        web = null
    }

    private fun js(code: String) {
        web?.evaluateJavascript(code, null)
    }

    private inner class Bridge(private val from: WebView) {
        @JavascriptInterface
        fun onMessage(json: String) {
            // Learner code can send odd messages; they must never close the app.
            val message = runCatching { JSONObject(json) }.getOrNull() ?: return
            main.post { if (from === web) handle(message) }
        }
    }

    private fun handle(m: JSONObject) {
        val runId = m.optInt("runId", -1)
        when (m.optString("type")) {
            "page_ready" -> js("runner.start(${lessonJson})")
            "status" -> if (m.optString("state") == "ready") events.onReady(m.optLong("ms"))
            "loading_package" -> events.onLoadingPackage(runId)
            "stdout" -> events.onOutput(runId, m.optString("text"))
            "draw" -> m.optJSONObject("draw")?.let { d ->
                val line = Line(d.optDouble("slope"), d.optDouble("intercept"))
                if (line.slope.isFinite() && line.intercept.isFinite()) events.onDraw(line)
            }
            "done" -> {
                val v = m.optJSONObject("values") ?: JSONObject()
                events.onDone(runId, m.optLong("ms"), m.optInt("heapMb"), v.keys().asSequence().associateWith { v.optDouble(it) })
            }
            "error" -> events.onError(runId, m.optString("name"), m.optString("message"), m.optInt("line"))
            "stopped" -> events.onStopped(runId.takeIf { it >= 0 }, m.optString("reason") == "timeout")
            "fatal" -> {
                close()
                events.onBroken(m.optString("message"), outOfMemory = false)
            }
        }
    }

    private inner class Client : WebViewClient() {
        // Called off the main thread. Answers every request itself, so nothing reaches the internet.
        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse {
            val url = request.url
            val name = url.lastPathSegment.orEmpty()
            val body: InputStream? = when {
                url.host != HOST -> null
                url.path == "/runner/$name" -> runCatching { context.assets.open("runner/$name") }.getOrNull()
                url.path == "/codelab/$name" -> lab.find(name)?.inputStream()
                else -> null
            }
            if (body == null) return WebResourceResponse("text/plain", "utf-8", 404, "Not Found", emptyMap(), ByteArrayInputStream(ByteArray(0)))
            val type = mime.optString("." + name.substringAfterLast('.')).ifEmpty { "application/octet-stream" }
            return WebResourceResponse(type, null, 200, "OK", headers, body)
        }

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true

        @TargetApi(26) // Android calls this only from 8.0
        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            if (view === web) {
                close()
                events.onBroken("render process gone", outOfMemory = !detail.didCrash())
            }
            return true // keep the app alive
        }
    }

    private companion object {
        const val HOST = "appassets.androidplatform.net" // reserved by Google for this use; it never resolves
    }
}
