package com.kanjiforge.app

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kanjiforge.app.domain.ThemeMode
import com.kanjiforge.app.ui.navigation.AppViewModel
import com.kanjiforge.app.ui.navigation.KanjiForgeApp
import com.kanjiforge.app.ui.theme.KanjiForgeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
            val themeMode = appUiState.preferences.effectiveThemeMode
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK, ThemeMode.AMOLED -> true
            }
            LaunchedEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }
            KanjiForgeTheme(themeMode = themeMode) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    KanjiForgeApp(
                        container = container,
                        uiState = appUiState,
                        onRetryBootstrap = appViewModel::retryBootstrap,
                        onRequestQuizFocus = appViewModel::requestQuizFocus,
                        onDismissQuizFocus = appViewModel::dismissQuizFocusPicker,
                        onUpdateQuizPrompt = appViewModel::updateQuizPromptPreference,
                    )
                }
            }
        }
    }
}
