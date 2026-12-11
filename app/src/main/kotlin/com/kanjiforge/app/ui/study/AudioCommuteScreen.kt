package com.kanjiforge.app.ui.study

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.domain.CommuteCard
import com.kanjiforge.app.domain.CommuteSource
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.ui.components.EmptyMessage
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.ForgeProgressBar
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LocalSpeechSpeaker
import com.kanjiforge.app.ui.components.MetaPill
import com.kanjiforge.app.ui.components.ScreenHeading
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AudioCommuteUiState(
    val source: CommuteSource = CommuteSource.KANJI,
    val loading: Boolean = true,
    val cards: List<CommuteCard> = emptyList(),
    val index: Int = 0,
    val isPlaying: Boolean = false,
    val revealed: Boolean = false,
    val pauseSeconds: Int = 3,
    val loop: Boolean = true,
) {
    val currentCard: CommuteCard?
        get() = cards.getOrNull(index)
}

class AudioCommuteViewModel(
    initialSource: CommuteSource,
    private val studyCatalog: StudyCatalog,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AudioCommuteUiState(source = initialSource))
    val uiState: StateFlow<AudioCommuteUiState> = _uiState.asStateFlow()

    init {
        loadCards(initialSource)
    }

    fun selectSource(source: CommuteSource) {
        if (source == _uiState.value.source && !_uiState.value.loading) return
        loadCards(source)
    }

    private fun loadCards(source: CommuteSource) {
        _uiState.value = _uiState.value.copy(
            source = source,
            loading = true,
            isPlaying = false,
            index = 0,
            revealed = false,
        )
        viewModelScope.launch {
            val loaded = runCatching { studyCatalog.loadCommuteCards(source, limit = 25) }.getOrDefault(emptyList())
            _uiState.value = _uiState.value.copy(
                loading = false,
                cards = loaded,
                index = 0,
                revealed = false,
            )
        }
    }

    fun togglePlaying() {
        val current = _uiState.value
        if (current.cards.isEmpty()) return
        _uiState.value = current.copy(isPlaying = !current.isPlaying)
    }

    fun setPauseSeconds(seconds: Int) {
        _uiState.value = _uiState.value.copy(pauseSeconds = seconds.coerceIn(1, 10))
    }

    fun toggleReveal() {
        _uiState.value = _uiState.value.copy(revealed = !_uiState.value.revealed)
    }

    fun setRevealed(revealed: Boolean) {
        _uiState.value = _uiState.value.copy(revealed = revealed)
    }

    fun previous() {
        val current = _uiState.value
        if (current.cards.isEmpty()) return
        val prev = (current.index - 1).coerceAtLeast(0)
        _uiState.value = current.copy(index = prev, revealed = false)
    }

    fun next(autoAdvance: Boolean = false) {
        val current = _uiState.value
        if (current.cards.isEmpty()) return
        val nextIdx = current.index + 1
        if (nextIdx >= current.cards.size) {
            _uiState.value = if (autoAdvance && !current.loop) {
                current.copy(isPlaying = false, revealed = true)
            } else {
                current.copy(index = 0, revealed = false)
            }
        } else {
            _uiState.value = current.copy(index = nextIdx, revealed = false)
        }
    }
}

@Composable
fun AudioCommuteScreen(
    viewModel: AudioCommuteViewModel,
    onDone: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val speech = LocalSpeechSpeaker.current
    val speechReady by speech.isReady.collectAsStateWithLifecycle()
    val haptics = rememberKanjiHaptics()
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    val activeCard = uiState.currentCard
    LaunchedEffect(uiState.isPlaying, uiState.index, uiState.source, uiState.pauseSeconds, speechReady, activeCard?.id) {
        if (!uiState.isPlaying || activeCard == null) return@LaunchedEffect
        viewModel.setRevealed(false)
        if (speechReady && activeCard.spokenText.isNotBlank()) {
            speech.speak(activeCard.spokenText)
        }
        delay(uiState.pauseSeconds * 1000L)
        viewModel.setRevealed(true)
        if (speechReady) {
            val followUp = activeCard.exampleJapanese?.takeIf(String::isNotBlank) ?: activeCard.spokenText
            if (followUp.isNotBlank()) speech.speak(followUp)
        }
        delay(2600L)
        viewModel.next(autoAdvance = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
            ScreenHeading(
                "HANDS-FREE AUDIO",
                "Audio commute",
                "Listen to Japanese readings, recall the meaning during the pause, then hear it again.",
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CommuteSource.entries.forEach { src ->
                FilterChip(
                    selected = uiState.source == src,
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        viewModel.selectSource(src)
                    },
                    colors = chipColors,
                    label = { Text(src.label) },
                )
            }
            listOf(2, 4, 6).forEach { sec ->
                FilterChip(
                    selected = uiState.pauseSeconds == sec,
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        viewModel.setPauseSeconds(sec)
                    },
                    colors = chipColors,
                    label = { Text("${sec}s pause") },
                )
            }
        }

        if (uiState.loading) {
            Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (activeCard == null) {
            EmptyMessage(
                "No cards ready",
                "Try switching between Kanji and Words or studying a beginner set first.",
            )
        } else {
            val progress = (uiState.index + 1).toFloat() / uiState.cards.size.coerceAtLeast(1)
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "${uiState.index + 1} / ${uiState.cards.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!speechReady) {
                        MetaPill("TTS initializing / unavailable")
                    }
                }
                ForgeProgressBar(progress = progress, height = 4.dp)
            }

            ForgeCard(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = activeCard.headline,
                        fontFamily = FontFamily.Serif,
                        fontSize = if (activeCard.headline.length <= 2) 72.sp else 40.sp,
                        lineHeight = if (activeCard.headline.length <= 2) 82.sp else 48.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (activeCard.reading.isNotBlank()) {
                        Text(
                            text = activeCard.reading,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (uiState.revealed) {
                        Text(
                            text = activeCard.meaning,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                        if (!activeCard.exampleJapanese.isNullOrBlank()) {
                            Text(
                                text = activeCard.exampleJapanese,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (!activeCard.exampleEnglish.isNullOrBlank()) {
                            Text(
                                text = activeCard.exampleEnglish,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                viewModel.toggleReveal()
                            },
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text("Reveal meaning")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        viewModel.previous()
                    },
                    enabled = uiState.index > 0,
                ) {
                    Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous")
                }

                FilledTonalIconButton(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        if (speechReady && activeCard.spokenText.isNotBlank()) {
                            speech.speak(activeCard.spokenText)
                        }
                    },
                    enabled = speechReady && activeCard.spokenText.isNotBlank(),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Repeat audio")
                }

                Button(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        viewModel.togglePlaying()
                    },
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 56.dp),
                ) {
                    Icon(
                        imageVector = if (uiState.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (uiState.isPlaying) "Pause" else "Auto-play")
                }

                IconButton(
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        viewModel.next()
                    },
                ) {
                    Icon(Icons.Outlined.SkipNext, contentDescription = "Next")
                }
            }

            OutlinedButton(
                onClick = onDone,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.widthIn(min = 160.dp).heightIn(min = 46.dp),
            ) {
                Text("Back")
            }
        }
    }
}
