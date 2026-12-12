package com.kanjiforge.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.packInts
import androidx.compose.ui.util.unpackInt1
import androidx.compose.ui.util.unpackInt2
import com.kanjiforge.app.ui.theme.KanjiForgeTheme

@Composable
fun SearchBarField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Search,
    onImeAction: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = { Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        leadingIcon = {
            Icon(
                Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingIcon = if (value.isNotEmpty()) {
            {
                IconButton(
                    onClick = {
                        haptics(KanjiHaptic.TICK)
                        onValueChange("")
                    },
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = colors.cardBorder,
        ),
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        keyboardActions = KeyboardActions(
            onSearch = {
                focusManager.clearFocus()
                onImeAction()
            },
            onDone = {
                focusManager.clearFocus()
                onImeAction()
            },
        ),
    )
}

@Composable
fun SearchModeTabsRow(
    wordsSelected: Boolean,
    wordsLabel: String = "WORDS",
    kanjiLabel: String = "KANJI",
    onSelectWords: () -> Unit,
    onSelectKanji: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = KanjiForgeTheme.colors
    val haptics = rememberKanjiHaptics()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            SearchTabCell(
                label = wordsLabel,
                selected = wordsSelected,
                onClick = {
                    if (!wordsSelected) {
                        haptics(KanjiHaptic.TICK)
                        onSelectWords()
                    }
                },
                modifier = Modifier.weight(1f),
            )
            SearchTabCell(
                label = kanjiLabel,
                selected = !wordsSelected,
                onClick = {
                    if (wordsSelected) {
                        haptics(KanjiHaptic.TICK)
                        onSelectKanji()
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }
        HorizontalDivider(thickness = 0.75.dp, color = colors.dockBorder.copy(alpha = 0.75f))
    }
}

@Composable
private fun SearchTabCell(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp, horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Surface(
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
            modifier = Modifier.fillMaxWidth().height(2.5.dp),
        ) {}
    }
}

@Composable
fun AutoLoadMoreEffect(
    listState: LazyListState,
    enabled: Boolean,
    threshold: Int = 8,
    onLoadMore: () -> Unit,
) {
    if (!enabled) return
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState, threshold) {
        var triggeredForCount = -1
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            packInts(totalItems, lastVisible)
        }.collect { packed ->
            val totalItems = unpackInt1(packed)
            val lastVisible = unpackInt2(packed)
            if (totalItems > 0 && lastVisible >= totalItems - 1 - threshold && triggeredForCount != totalItems) {
                triggeredForCount = totalItems
                currentOnLoadMore()
            }
        }
    }
}
