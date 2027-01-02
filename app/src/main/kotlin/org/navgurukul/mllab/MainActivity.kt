package org.navgurukul.mllab

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.saveable.rememberSaveableStateHolder

class MainActivity : ComponentActivity() {
    private val vm: LessonViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // The app is always light, also on a phone in dark mode, so the clock and battery must always be dark.
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        super.onCreate(savedInstanceState)
        setContent {
            MlTheme {
                BackHandler(!vm.atRoot) { vm.back() }
                FreeToTurn(vm)
                // A lesson list keeps its place while a lesson is open. Home does not: it opens at the streak.
                val places = rememberSaveableStateHolder()
                // In place of the lesson, not over it: the lesson must not be read out or tapped behind the video.
                if (vm.watching != null) VideoScreen(vm) else when (val screen = vm.screen) {
                    Screen.Login -> LoginScreen(vm)
                    Screen.Start -> StartScreen(vm)
                    Screen.Home -> HomeScreen(vm)
                    Screen.Badges -> BadgesScreen(vm)
                    Screen.Revision -> RevisionScreen(vm)
                    Screen.Own -> OwnModelsScreen(vm)
                    Screen.Bugs -> BugsScreen(vm)
                    Screen.BugOpen -> BugScreen(vm)
                    Screen.Tables -> TablesScreen(vm)
                    Screen.Interview -> InterviewScreen(vm)
                    is Screen.Certified -> CertificateScreen(vm, screen.track)
                    Screen.Notes -> NotebooksScreen(vm)
                    is Screen.NoteOpen -> androidx.compose.runtime.key(screen.id) { NotebookScreen(vm, screen.id) }
                    Screen.TableNew -> NewTableScreen(vm)
                    is Screen.TableOpen -> androidx.compose.runtime.key(screen.id) { TableScreen(vm, screen.id) }
                    is Screen.Cards -> places.SaveableStateProvider(screen.deck.id) { DeckScreen(vm, screen.deck) }
                    Screen.OwnNew -> NewModelScreen(vm)
                    is Screen.OwnOpen -> androidx.compose.runtime.key(screen.id) { OwnModelScreen(vm, screen.id) }
                    is Screen.Lessons -> places.SaveableStateProvider(screen.track.id) { LessonsScreen(vm, screen.track) }
                    Screen.LessonOpen -> LessonScreen(vm)
                }
                vm.unlocked.firstOrNull()?.let { BadgeUnlocked(it, vm::closeUnlocked) }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Reminder.inFront = true
    }

    override fun onStop() {
        super.onStop()
        Reminder.inFront = false
    }

    override fun onResume() {
        super.onResume()
        vm.onShown()
    }
}
