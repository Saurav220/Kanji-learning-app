package com.kanjiforge.app.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.data.reference.CatalogBootstrap
import com.kanjiforge.app.data.reference.CatalogBootstrapState
import com.kanjiforge.app.domain.QuizPrompt
import com.kanjiforge.app.domain.SessionSpec
import com.kanjiforge.app.domain.StudyPreferences
import com.kanjiforge.app.domain.StudyStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppUiState(
    val bootstrapState: CatalogBootstrapState = CatalogBootstrapState.Copying(0f),
    val preferences: StudyPreferences = StudyPreferences(),
    val pendingQuizSpec: SessionSpec? = null,
)

class AppViewModel(
    private val catalogBootstrap: CatalogBootstrap,
    private val studyStore: StudyStore,
) : ViewModel() {
    private val pendingQuizSpec = MutableStateFlow<SessionSpec?>(null)

    val uiState: StateFlow<AppUiState> = combine(
        catalogBootstrap.state,
        studyStore.preferences,
        pendingQuizSpec,
    ) { bootstrap, preferences, pendingQuiz ->
        AppUiState(
            bootstrapState = bootstrap,
            preferences = preferences,
            pendingQuizSpec = pendingQuiz,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppUiState(bootstrapState = catalogBootstrap.state.value),
    )

    fun retryBootstrap() {
        catalogBootstrap.retry()
    }

    fun requestQuizFocus(spec: SessionSpec) {
        pendingQuizSpec.value = spec
    }

    fun dismissQuizFocusPicker() {
        pendingQuizSpec.value = null
    }

    fun updateQuizPromptPreference(quizFocus: QuizPrompt) {
        pendingQuizSpec.value = null
        viewModelScope.launch {
            studyStore.updatePreferences { it.copy(quizPrompt = quizFocus) }
        }
    }
}
