package org.navgurukul.mllab

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.net.Uri
import android.view.accessibility.AccessibilityManager
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay

/** On top of the long explanation: the video of the lesson, to download once and then watch. */
@Composable
fun VideoCard(vm: LessonViewModel) {
    val video = vm.video ?: return
    Panel {
        Label("Video, ${clock(video.seconds)}", Ink.brand)
        Text("Ella se samjho", style = MaterialTheme.typography.titleLarge)
        val bytes = vm.videoBytes.takeIf { vm.videoLoading == video.slug }
        if (!BuildConfig.INTERNET) {
            // This version has no internet of its own; the browser does.
            val context = LocalContext.current
            Text("Ella blackboard par poora topic samjhaati hai. Video browser mein khulega, ${mb(video.size)} MB.", style = MaterialTheme.typography.bodyLarge)
            MainButton("Browser mein video kholo") { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(vm.videos.url(video)))) } }
        } else if (vm.videoHere) {
            Text("Video phone mein hai. Bina internet ke bhi chalega.", style = MaterialTheme.typography.bodyLarge)
            MainButton("Video dekho", onClick = vm::watch)
            TextButton(vm::removeVideo, Modifier.fillMaxWidth()) { Text("Phone se hatao (${mb(video.size)} MB)") }
        } else if (bytes != null) {
            Text("Download ho raha hai: ${mb(bytes)} / ${mb(video.size)} MB", style = MaterialTheme.typography.titleMedium)
            LinearProgressIndicator({ bytes.toFloat() / video.size }, Modifier.fillMaxWidth())
            TextButton(vm::pauseVideo) { Text("Roko") }
        } else {
            Text("Ella blackboard par poora topic samjhaati hai. Ek baar download karo, phir bina internet ke dekho.", style = MaterialTheme.typography.bodyLarge)
            vm.videoProblem?.let { Text(it, color = Ink.miss, style = MaterialTheme.typography.bodyLarge) }
            MainButton("Video download karo (${mb(video.size)} MB)", onClick = vm::getVideo)
        }
    }
}

/** The video alone, on its side, over the whole screen. A tap shows and hides the buttons. */
@Composable
fun VideoScreen(vm: LessonViewModel) {
    val file = vm.watching ?: return
    val activity = LocalActivity.current
    val context = LocalContext.current
    var player by remember { mutableStateOf<VideoView?>(null) }
    var ready by remember { mutableStateOf(false) }
    var broken by remember { mutableStateOf(false) }
    var length by remember { mutableIntStateOf(0) }
    var buttons by remember { mutableStateOf(true) }
    var touched by remember { mutableIntStateOf(0) }
    val playing = vm.videoPlaying
    fun play(on: Boolean) {
        vm.videoPlaying = on
        touched++
        if (!on) buttons = true // a still picture without them looks broken
        if (!ready) return
        if (on) player?.start() else player?.pause()
    }
    fun seek(to: Int) {
        vm.watchedTo = to
        touched++
        if (ready) player?.seekTo(to)
    }
    val upright = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    BackHandler { vm.closeVideo() }
    DisposableEffect(activity) {
        // Asked only once: after the turn this screen is made anew, and then the request is already there.
        if (activity != null && activity.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) vm.uprightBefore = upright
        activity?.sideways(true)
        // When the phone turns, Android makes this screen anew: the picture stays sideways unless the learner closed it.
        onDispose { if (vm.watching == null) activity?.sideways(false, vm.uprightBefore) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { if (activity?.isChangingConfigurations != true) play(false) }
    // Headphones pulled out: stop, or the phone's speaker would go on aloud.
    DisposableEffect(context) {
        val unplugged = object : BroadcastReceiver() { override fun onReceive(c: Context, intent: Intent) = play(false) }
        ContextCompat.registerReceiver(context, unplugged, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(unplugged) }
    }
    LaunchedEffect(ready, playing) {
        while (ready && playing) {
            player?.let { if (it.isPlaying) vm.watchedTo = it.currentPosition }
            delay(250)
        }
    }
    LaunchedEffect(buttons, playing, touched) {
        // Someone who listens to the screen needs the buttons to stay.
        val listening = (context.getSystemService(AccessibilityManager::class.java))?.isTouchExplorationEnabled == true
        if (buttons && playing && !listening) { delay(3_000); buttons = false }
    }
    Box(
        Modifier.fillMaxSize().background(Color.Black).clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Buttons dikhao ya chhupao") { buttons = !buttons },
        Alignment.Center,
    ) {
        AndroidView({ c ->
            VideoView(c).apply {
                setOnPreparedListener {
                    length = it.duration
                    ready = true
                    seekTo(vm.watchedTo)
                    if (vm.videoPlaying) start()
                }
                setOnCompletionListener {
                    vm.videoPlaying = false
                    vm.watchedTo = 0
                    seekTo(0)
                    buttons = true
                }
                setOnErrorListener { _, _, _ -> broken = true; vm.videoPlaying = false; buttons = true; true }
                setVideoPath(file.path)
                player = this
            }
        }, Modifier.aspectRatio(16f / 9f), update = { it.keepScreenOn = playing }, // a paused video must not drain the battery
            onRelease = { it.stopPlayback() })
        if (broken) Text("Yeh video is phone par nahi chala. Ise hatakar dobara download karo.", Modifier.padding(32.dp), color = Color.White, style = MaterialTheme.typography.titleMedium)
        if (buttons) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)).safeDrawingPadding().padding(8.dp)) {
            IconButton(vm::closeVideo, Modifier.align(Alignment.TopStart).size(56.dp)) { Icon(Icons.Rounded.Close, "Video band karo", tint = Color.White) }
            if (!broken) {
                IconButton({ play(!playing) }, Modifier.align(Alignment.Center).size(88.dp)) {
                    Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) "Roko" else "Chalao", Modifier.size(72.dp), Color.White)
                }
                Column(Modifier.align(Alignment.BottomCenter).padding(horizontal = 12.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Text(clock(vm.watchedTo / 1000), color = Color.White)
                        Slider(vm.watchedTo.toFloat().coerceAtMost(length.toFloat()), { seek(it.toInt()) }, Modifier.weight(1f).semantics { contentDescription = "Video mein jagah" }, valueRange = 0f..length.coerceAtLeast(1).toFloat())
                        Text(clock(length / 1000), color = Color.White)
                    }
                }
            }
        }
    }
}

/**
 * After a video, lets the phone turn freely again. "Any direction" alone is not enough: a phone lying flat does not know which
 * way is up and stays sideways. So the app first asks for upright, and lets go once it has turned.
 */
@Composable
fun FreeToTurn(vm: LessonViewModel) {
    val activity = LocalActivity.current ?: return
    val upright = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    LaunchedEffect(vm.watching == null, upright) {
        if (vm.watching != null || activity.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) return@LaunchedEffect
        // Still sideways without a video: Android closed the app during one, and kept the request.
        if (activity.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        delay(if (upright) 1_000 else 3_000) // a large screen may never turn: let go all the same
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
}

private fun Activity.sideways(on: Boolean, upright: Boolean = false) {
    requestedOrientation = when {
        on -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        upright -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    WindowCompat.getInsetsController(window, window.decorView).run {
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (on) hide(WindowInsetsCompat.Type.systemBars()) else show(WindowInsetsCompat.Type.systemBars())
    }
}
