package org.navgurukul.mllab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels

class MainActivity : ComponentActivity() {
    private val vm: LessonViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MlTheme {
                BackHandler(vm.screen != Screen.Login && vm.screen != Screen.Home) { vm.back() }
                when (val screen = vm.screen) {
                    Screen.Login -> LoginScreen(vm)
                    Screen.Home -> HomeScreen(vm)
                    Screen.Progress -> ProgressScreen(vm)
                    is Screen.Lessons -> LessonsScreen(vm, screen.track)
                    Screen.LessonOpen -> LessonScreen(vm)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshDay()
    }
}
