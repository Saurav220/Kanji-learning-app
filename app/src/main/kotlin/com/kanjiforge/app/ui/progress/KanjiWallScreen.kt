package com.kanjiforge.app.ui.progress

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.data.reference.model.StudySequenceFamily
import com.kanjiforge.app.domain.KanjiMasteryTier
import com.kanjiforge.app.domain.KanjiWallState
import com.kanjiforge.app.domain.KanjiWallTile
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.ui.components.EmptyMessage
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.ForgeProgressBar
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.ScreenHeading
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.theme.KanjiForgeColors
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

@Composable
internal fun buildingColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFF8CBDFC) else Color(0xFF255A98)

enum class WallTierFilter(val label: String) {
    ALL("All"),
    DUE("Due"),
    MATURE("Learned"),
    YOUNG("Building"),
    LEARNING("Learning"),
    TROUBLE("Needs work"),
    UNSEEN("Unseen"),
}

data class KanjiWallUiState(
    val selectedFamily: StudySequenceFamily = StudySequenceFamily.JLPT,
    val filter: WallTierFilter = WallTierFilter.ALL,
    val content: KanjiWallState = KanjiWallState.Loading,
)

@OptIn(ExperimentalCoroutinesApi::class)
class KanjiWallViewModel(
    private val studyCatalog: StudyCatalog,
) : ViewModel() {
    private val selectedFamily = MutableStateFlow(StudySequenceFamily.JLPT)
    private val filter = MutableStateFlow(WallTierFilter.ALL)

    val uiState: StateFlow<KanjiWallUiState> = combine(
        selectedFamily,
        filter,
        selectedFamily.flatMapLatest { studyCatalog.observeKanjiWall(it) },
    ) { family, activeFilter, content ->
        KanjiWallUiState(
            selectedFamily = family,
            filter = activeFilter,
            content = content,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KanjiWallUiState())

    fun selectFamily(family: StudySequenceFamily) {
        selectedFamily.value = family
    }

    fun selectFilter(tierFilter: WallTierFilter) {
        filter.value = tierFilter
    }
}

@Composable
fun KanjiWallScreen(
    viewModel: KanjiWallViewModel,
    onOpenKanji: (Int) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    val families = remember {
        listOf(
            StudySequenceFamily.JLPT to "JLPT",
            StudySequenceFamily.SCHOOL_GRADES to "School Grades",
            StudySequenceFamily.MEDIA_FREQUENCY to "Frequency",
        )
    }
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    val readyContent = uiState.content as? KanjiWallState.Ready
    val filteredTiles = remember(readyContent, uiState.filter) {
        readyContent?.tiles?.filter { tile ->
            when (uiState.filter) {
                WallTierFilter.ALL -> true
                WallTierFilter.DUE -> tile.isDue
                WallTierFilter.MATURE -> tile.tier == KanjiMasteryTier.MATURE
                WallTierFilter.YOUNG -> tile.tier == KanjiMasteryTier.YOUNG
                WallTierFilter.LEARNING -> tile.tier == KanjiMasteryTier.LEARNING
                WallTierFilter.TROUBLE -> tile.tier == KanjiMasteryTier.TROUBLE
                WallTierFilter.UNSEEN -> tile.tier == KanjiMasteryTier.UNSEEN
            }
        }.orEmpty()
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 48.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "wall-heading") {
            ScreenHeading(
                "MASTERY MAP",
                "Kanji wall",
                "Colors show review progress and recent practice. An orange border means a review is due.",
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }, key = "wall-families") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                families.forEach { (family, label) ->
                    FilterChip(
                        selected = uiState.selectedFamily == family,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            viewModel.selectFamily(family)
                        },
                        colors = chipColors,
                        label = { Text(label) },
                    )
                }
            }
        }

        when (val content = uiState.content) {
            KanjiWallState.Loading -> {
                item(span = { GridItemSpan(maxLineSpan) }, key = "wall-loading") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is KanjiWallState.Error -> {
                item(span = { GridItemSpan(maxLineSpan) }, key = "wall-error") {
                    EmptyMessage("Could not load Kanji Wall", content.message)
                }
            }
            is KanjiWallState.Ready -> {
                item(span = { GridItemSpan(maxLineSpan) }, key = "wall-summary") {
                    ForgeCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "${content.studiedCount} / ${content.totalCount} studied",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "${content.matureCount} learned · ${content.dueCount} due",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            ForgeProgressBar(
                                progress = if (content.totalCount > 0) {
                                    content.studiedCount.toFloat() / content.totalCount
                                } else {
                                    0f
                                },
                                height = 5.dp,
                            )
                            WallLegendRow()
                        }
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }, key = "wall-filters") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WallTierFilter.entries.forEach { tierFilter ->
                            FilterChip(
                                selected = uiState.filter == tierFilter,
                                onClick = {
                                    haptics(KanjiHaptic.TICK)
                                    viewModel.selectFilter(tierFilter)
                                },
                                colors = chipColors,
                                label = { Text(tierFilter.label) },
                            )
                        }
                    }
                }

                if (filteredTiles.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "wall-empty") {
                        EmptyMessage("No kanji in this filter", "Study cards or switch back to All.")
                    }
                } else {
                    items(
                        items = filteredTiles,
                        key = { it.code },
                        contentType = { "wall-tile" },
                    ) { tile ->
                        WallKanjiTileCell(
                            tile = tile,
                            colors = colors,
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                onOpenKanji(tile.code)
                            },
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }, key = "wall-spacer") {
            Spacer(Modifier.height(20.dp))
        }
    }
}

private val WALL_TILE_SHAPE = RoundedCornerShape(10.dp)

@Composable
private fun WallKanjiTileCell(
    tile: KanjiWallTile,
    colors: KanjiForgeColors,
    onClick: () -> Unit,
) {
    val bg: Color
    val fg: Color
    val border: Color
    when (tile.tier) {
        KanjiMasteryTier.MATURE -> {
            bg = colors.ratingGood.copy(alpha = 0.24f)
            fg = colors.ratingGood
            border = colors.ratingGood.copy(alpha = 0.55f)
        }
        KanjiMasteryTier.YOUNG -> {
            bg = buildingColor().copy(alpha = 0.16f)
            fg = buildingColor()
            border = buildingColor().copy(alpha = 0.40f)
        }
        KanjiMasteryTier.LEARNING -> {
            bg = colors.modeQuizAccent.copy(alpha = 0.18f)
            fg = colors.modeQuizAccent
            border = colors.modeQuizAccent.copy(alpha = 0.45f)
        }
        KanjiMasteryTier.TROUBLE -> {
            bg = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f)
            fg = MaterialTheme.colorScheme.error
            border = MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
        }
        KanjiMasteryTier.SUSPENDED -> {
            bg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            fg = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            border = Color.Transparent
        }
        KanjiMasteryTier.UNSEEN -> {
            bg = MaterialTheme.colorScheme.surfaceContainerLow
            fg = MaterialTheme.colorScheme.onSurfaceVariant
            border = colors.cardBorder.copy(alpha = 0.6f)
        }
    }

    val effectiveBorder = if (tile.isDue) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else if (border != Color.Transparent) {
        BorderStroke(0.75.dp, border)
    } else {
        null
    }

    Surface(
        onClick = onClick,
        shape = WALL_TILE_SHAPE,
        color = bg,
        border = effectiveBorder,
        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = tile.character,
                fontFamily = FontFamily.Serif,
                fontSize = 20.sp,
                color = fg,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WallLegendRow() {
    val colors = KanjiForgeTheme.colors
    val items = listOf(
        "Learned" to colors.ratingGood,
        "Building" to buildingColor(),
        "Learning" to colors.modeQuizAccent,
        "Needs work" to MaterialTheme.colorScheme.error,
        "Due ring" to MaterialTheme.colorScheme.primary,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEach { (label, dotColor) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
