package com.kanjiforge.app

import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kanjiforge.app.domain.ScreenOrientationMode
import com.kanjiforge.app.domain.ThemeMode
import com.kanjiforge.app.ui.navigation.AppViewModel
import com.kanjiforge.app.ui.navigation.ExternalLaunchRequest
import com.kanjiforge.app.ui.navigation.KanjiForgeApp
import com.kanjiforge.app.ui.navigation.LaunchTargets
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val pendingLaunch = MutableStateFlow<ExternalLaunchRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val container = (application as KanjiForgeApplication).container
        val appViewModelFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AppViewModel(container.catalogBootstrap, container.studyStore) as T
        }
        setContent {
            val appViewModel: AppViewModel = viewModel(factory = appViewModelFactory)
            val appUiState by appViewModel.uiState.collectAsStateWithLifecycle()
            val launchRequest by pendingLaunch.collectAsStateWithLifecycle()
            val themeMode = appUiState.preferences.effectiveThemeMode
            val orientationMode = appUiState.preferences.screenOrientation
            val colorblindSupport = appUiState.preferences.colorblindSupport
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK, ThemeMode.AMOLED -> true
            }
            var lastOrientation by remember { mutableStateOf<ScreenOrientationMode?>(null) }
            var lastIsDark by remember { mutableStateOf(true) }
            SideEffect {
                if (lastOrientation != orientationMode) {
                    lastOrientation = orientationMode
                    val desired = when (orientationMode) {
                        ScreenOrientationMode.SYSTEM -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        ScreenOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        ScreenOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    }
                    if (requestedOrientation != desired) {
                        requestedOrientation = desired
                    }
                }
                if (lastIsDark != isDark) {
                    lastIsDark = isDark
                    val barStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
                }
            }
            KanjiForgeTheme(themeMode = themeMode, colorblindSupport = colorblindSupport) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    KanjiForgeApp(
                        container = container,
                        uiState = appUiState,
                        pendingLaunch = launchRequest,
                        onLaunchHandled = { pendingLaunch.value = null },
                        onRetryBootstrap = appViewModel::retryBootstrap,
                        onRequestQuizFocus = appViewModel::requestQuizFocus,
                        onDismissQuizFocus = appViewModel::dismissQuizFocusPicker,
                        onUpdateQuizPrompt = appViewModel::updateQuizPromptPreference,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val request = when (intent.action) {
            LaunchTargets.ACTION_DAILY_REVIEW -> ExternalLaunchRequest.DailyReview
            LaunchTargets.ACTION_KANJI_SEARCH -> ExternalLaunchRequest.KanjiSearch
            LaunchTargets.ACTION_DUE_WORDS -> ExternalLaunchRequest.DueWords
            LaunchTargets.ACTION_TEXT_ANALYZER -> ExternalLaunchRequest.TextAnalyzer("")
            Intent.ACTION_SEND -> {
                val shared = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                if (shared.isNotBlank()) ExternalLaunchRequest.TextAnalyzer(shared) else null
            }
            Intent.ACTION_PROCESS_TEXT -> {
                val selected = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
                if (selected.isNotBlank()) ExternalLaunchRequest.TextAnalyzer(selected) else null
            }
            else -> null
        }
        if (request != null) {
            pendingLaunch.value = request
        }
    }
}
