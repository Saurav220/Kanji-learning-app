package com.kanjiforge.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kanjiforge.app.domain.DrawerStatsState
import com.kanjiforge.app.domain.GuidedStudyMetrics
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import com.kanjiforge.app.ui.icons.KanjiIcons

private val JLPT_DRAWER_ROWS = listOf(
    Triple(5, "N5", "Beginner"),
    Triple(4, "N4", "Basic"),
    Triple(3, "N3", "Intermediate"),
    Triple(2, "N2", "Advanced"),
    Triple(1, "N1", "Expert"),
)

@Composable
fun AppNavigationDrawerContent(
    stats: DrawerStatsState,
    currentRouteKey: AppRouteKey,
    isLightTheme: Boolean,
    onNavigateTopLevel: (Any) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenJlptLevel: (Int) -> Unit,
    onOpenAudioCommute: () -> Unit = {},
    onStartDailySrs: () -> Unit = {},
    onOpenBlitz: () -> Unit = {},
    onOpenRadicalForge: () -> Unit = {},
    onOpenTwinDuel: () -> Unit = {},
    onToggleDayMode: () -> Unit,
) {
    val colors = KanjiForgeTheme.colors
    val haptics = rememberKanjiHaptics()
    val selection = drawerSelectionFor(currentRouteKey)

    ModalDrawerSheet(
        modifier = Modifier.widthIn(max = 296.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            item(key = "drawer-header", contentType = "drawer-header") {
                DrawerStatsHeader(
                    stats = stats,
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        onNavigateTopLevel(ProgressRoute)
                    },
                )
            }

            item(key = "divider-top", contentType = "drawer-divider") {
                DrawerSectionDivider()
            }

            item(key = "drawer-group-core", contentType = "drawer-group") {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    DrawerMenuRow(
                        label = "Home",
                        icon = Icons.Outlined.Home,
                        badgeBackground = MaterialTheme.colorScheme.surfaceContainerHighest,
                        selected = selection == AppRouteKey.TODAY,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onNavigateTopLevel(TodayRoute)
                        },
                    )
                    DrawerMenuRow(
                        label = "Search",
                        icon = Icons.Outlined.Search,
                        badgeBackground = MaterialTheme.colorScheme.surfaceContainerHighest,
                        selected = selection == AppRouteKey.WORD_LIST || selection == AppRouteKey.KANJI_LIST,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onNavigateTopLevel(WordListRoute)
                        },
                    )
                    DrawerMenuRow(
                        label = "Favorites",
                        icon = Icons.Filled.Favorite,
                        badgeBackground = MaterialTheme.colorScheme.primary,
                        selected = false,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onOpenFavorites()
                        },
                    )
                    DrawerMenuRow(
                        label = "Progress",
                        icon = KanjiIcons.AutoMirrored.Outlined.FormatListBulleted,
                        badgeBackground = colors.modeQuizAccent,
                        selected = selection == AppRouteKey.PROGRESS,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onNavigateTopLevel(ProgressRoute)
                        },
                    )

                    Spacer(Modifier.height(6.dp))

                    DrawerMenuRow(
                        label = "Kana",
                        badgeText = "カ",
                        badgeBackground = MaterialTheme.colorScheme.secondary,
                        selected = selection == AppRouteKey.KANA_LIBRARY,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onNavigateTopLevel(KanaLibraryRoute)
                        },
                    )
                    DrawerMenuRow(
                        label = "Radicals",
                        badgeText = "部",
                        badgeBackground = MaterialTheme.colorScheme.tertiary,
                        selected = selection == AppRouteKey.RADICALS_LIBRARY,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onNavigateTopLevel(RadicalsLibraryRoute)
                        },
                    )
                    DrawerMenuRow(
                        label = "Custom sets",
                        icon = Icons.Outlined.Menu,
                        badgeBackground = colors.modeCardsAccent,
                        selected = selection == AppRouteKey.COLLECTIONS,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onNavigateTopLevel(CollectionsRoute)
                        },
                    )
                }
            }

            item(key = "divider-jlpt", contentType = "drawer-divider") {
                DrawerSectionDivider()
            }

            item(key = "drawer-group-jlpt", contentType = "drawer-group") {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    JLPT_DRAWER_ROWS.forEach { (level, codeLabel, title) ->
                        val count = stats.jlptCounts[level] ?: 0
                        DrawerMenuRow(
                            label = title,
                            subtitle = "$count kanji",
                            badgeText = codeLabel,
                            badgeBackground = colors.jlptColor(level),
                            selected = false,
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                onOpenJlptLevel(level)
                            },
                        )
                    }
                    DrawerMenuRow(
                        label = "Other",
                        subtitle = "${stats.otherKanjiCount} kanji",
                        badgeText = "他",
                        badgeBackground = MaterialTheme.colorScheme.surfaceContainerHighest,
                        selected = false,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onNavigateTopLevel(KanjiListRoute())
                        },
                    )
                }
            }

            item(key = "divider-preferences", contentType = "drawer-divider") {
                DrawerSectionDivider()
            }

            item(key = "drawer-group-preferences", contentType = "drawer-group") {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    DrawerMenuRow(
                        label = "Kanji sequence",
                        icon = KanjiIcons.Outlined.Apps,
                        badgeBackground = MaterialTheme.colorScheme.surfaceContainerHighest,
                        selected = selection == AppRouteKey.STUDY_SEQUENCES,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onNavigateTopLevel(StudySequencesRoute)
                        },
                    )
                    DrawerMenuRow(
                        label = if (isLightTheme) "Dark Mode" else "Day Mode",
                        icon = if (isLightTheme) KanjiIcons.Outlined.DarkMode else KanjiIcons.Outlined.WbSunny,
                        badgeBackground = MaterialTheme.colorScheme.surfaceContainerHighest,
                        selected = false,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onToggleDayMode()
                        },
                    )
                    DrawerMenuRow(
                        label = "Settings",
                        icon = Icons.Outlined.Settings,
                        badgeBackground = MaterialTheme.colorScheme.surfaceContainerHighest,
                        selected = selection == AppRouteKey.SETTINGS,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onNavigateTopLevel(SettingsRoute)
                        },
                    )
                }
            }

            item(key = "divider-tools", contentType = "drawer-divider") {
                DrawerSectionDivider()
            }

            item(key = "drawer-group-tools", contentType = "drawer-group") {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    DrawerMenuRow(
                        label = "Guided Study",
                        badgeText = "SRS",
                        badgeBackground = colors.modeWritingAccent,
                        selected = currentRouteKey == AppRouteKey.STUDY_SESSION,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onStartDailySrs()
                        },
                    )
                    DrawerMenuRow(
                        label = "Graded Reading Sets",
                        badgeText = "読",
                        badgeBackground = MaterialTheme.colorScheme.primary,
                        selected = selection == AppRouteKey.SENTENCE_READER,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onNavigateTopLevel(SentenceReaderRoute())
                        },
                    )
                    DrawerMenuRow(
                        label = "Outlier Reference",
                        badgeText = "字",
                        badgeBackground = colors.modeQuizAccent,
                        selected = selection == AppRouteKey.OUTLIER_LIBRARY,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onNavigateTopLevel(OutlierLibraryRoute)
                        },
                    )
                    DrawerMenuRow(
                        label = "Text Analyzer",
                        badgeText = "文",
                        badgeBackground = MaterialTheme.colorScheme.surfaceContainerHighest,
                        selected = selection == AppRouteKey.TEXT_ANALYZER,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onNavigateTopLevel(TextAnalyzerRoute())
                        },
                    )
                    DrawerMenuRow(
                        label = "Kanji Wall",
                        badgeText = "壁",
                        badgeBackground = MaterialTheme.colorScheme.surfaceContainerHighest,
                        selected = selection == AppRouteKey.KANJI_WALL,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onNavigateTopLevel(KanjiWallRoute)
                        },
                    )
                    DrawerMenuRow(
                        label = "Audio Commute",
                        badgeText = "聴",
                        badgeBackground = colors.modeQuizAccent,
                        selected = false,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onOpenAudioCommute()
                        },
                    )
                    DrawerMenuRow(
                        label = "Kanji Blitz",
                        icon = KanjiIcons.Outlined.Bolt,
                        badgeBackground = MaterialTheme.colorScheme.primary,
                        selected = currentRouteKey == AppRouteKey.KANJI_BLITZ,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onOpenBlitz()
                        },
                    )
                    DrawerMenuRow(
                        label = "Radical Forge",
                        icon = KanjiIcons.Outlined.Extension,
                        badgeBackground = MaterialTheme.colorScheme.tertiary,
                        selected = currentRouteKey == AppRouteKey.RADICAL_FORGE,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onOpenRadicalForge()
                        },
                    )
                    DrawerMenuRow(
                        label = "Twin Duel",
                        icon = KanjiIcons.Outlined.SwapHoriz,
                        badgeBackground = MaterialTheme.colorScheme.secondary,
                        selected = currentRouteKey == AppRouteKey.TWIN_DUEL,
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onOpenTwinDuel()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerStatsHeader(
    stats: DrawerStatsState,
    onClick: () -> Unit,
) {
    val colors = KanjiForgeTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DrawerStarMetric(color = colors.modeWritingAccent, count = stats.learningCount)
            DrawerStarMetric(color = colors.modeQuizAccent, count = stats.youngCount)
            DrawerStarMetric(color = MaterialTheme.colorScheme.primary, count = stats.matureCount)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DottedStatRow(
                label = "Total time",
                value = GuidedStudyMetrics.formatJapaneseStudyDuration(stats.totalStudyMillis),
            )
            DottedStatRow(
                label = "Days studied",
                value = "${stats.daysStudied}日",
            )
        }
    }
}

@Composable
private fun DrawerStarMetric(color: Color, count: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun DottedStatRow(label: String, value: String) {
    val dotColor = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .drawWithCache {
                    val y = size.height / 2f
                    val step = 10f
                    val endX = size.width - 2f
                    onDrawBehind {
                        var x = 2f
                        while (x < endX) {
                            drawCircle(
                                color = dotColor,
                                radius = 1.4f,
                                center = Offset(x, y),
                            )
                            x += step
                        }
                    }
                },
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun DrawerSectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        thickness = 0.75.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f),
    )
}

@Composable
private fun DrawerMenuRow(
    label: String,
    badgeBackground: Color,
    selected: Boolean,
    onClick: () -> Unit,
    subtitle: String? = null,
    icon: ImageVector? = null,
    badgeText: String? = null,
) {
    val foregroundColor = when {
        badgeBackground == MaterialTheme.colorScheme.surfaceContainerHighest -> MaterialTheme.colorScheme.onSurface
        badgeBackground.luminance() > 0.45f -> Color(0xFF1F1C18)
        else -> Color(0xFFFFFBF8)
    }
    val rowBg = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(rowBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(badgeBackground),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = foregroundColor,
                    modifier = Modifier.size(18.dp),
                )
            } else if (badgeText != null) {
                Text(
                    text = badgeText,
                    fontSize = if (badgeText.length >= 3) 10.sp else 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = foregroundColor,
                    maxLines = 1,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
