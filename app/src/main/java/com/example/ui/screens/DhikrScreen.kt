package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.DhikrEntity
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.GoldAccentDivider
import com.example.ui.components.IllustratedEmptyState
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.ArabicCardStyle
import com.example.ui.theme.GoldAntique
import com.example.ui.viewmodel.TasbihUiState

private enum class DhikrFilter {
    ALL,
    FAVORITES,
    CUSTOM
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DhikrScreen(
    uiState: TasbihUiState,
    strings: AppStrings,
    onCountDhikr: (DhikrEntity) -> Unit,
    onToggleFavorite: (DhikrEntity) -> Unit,
    onAddDhikr: (arabic: String, translit: String, transMs: String, transEn: String, target: Int, ref: String) -> Unit,
    onUpdateDhikr: (DhikrEntity) -> Unit,
    onDeleteDhikr: (DhikrEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(DhikrFilter.ALL) }
    var editingDhikr by remember { mutableStateOf<DhikrEntity?>(null) }
    var showFormSheet by remember { mutableStateOf(false) }
    var deletingDhikr by remember { mutableStateOf<DhikrEntity?>(null) }

    val filtered = remember(uiState.allDhikr, searchQuery, selectedFilter) {
        uiState.allDhikr.filter { item ->
            val matchesFilter = when (selectedFilter) {
                DhikrFilter.ALL -> true
                DhikrFilter.FAVORITES -> item.isFavorite
                DhikrFilter.CUSTOM -> item.isCustom
            }
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                item.transliteration.lowercase().contains(q) ||
                item.arabicText.contains(q) ||
                item.translationMs.lowercase().contains(q) ||
                item.translationEn.lowercase().contains(q) ||
                item.referenceSource.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingDhikr = null
                    showFormSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("dhikr_add_fab")
            ) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = strings.addDhikrTitle)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 14.dp,
                    bottom = 88.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = strings.navDhikr,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                // Search bar
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchHint) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(imageVector = Icons.Filled.Close, contentDescription = strings.cancelLabel)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dhikr_search_input")
                    )
                }

                // Filter chips
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedFilter == DhikrFilter.ALL,
                            onClick = { selectedFilter = DhikrFilter.ALL },
                            label = { Text(strings.filterAll) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("dhikr_filter_all")
                        )
                        FilterChip(
                            selected = selectedFilter == DhikrFilter.FAVORITES,
                            onClick = { selectedFilter = DhikrFilter.FAVORITES },
                            label = { Text(strings.filterFavorites) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier.testTag("dhikr_filter_favorites")
                        )
                        FilterChip(
                            selected = selectedFilter == DhikrFilter.CUSTOM,
                            onClick = { selectedFilter = DhikrFilter.CUSTOM },
                            label = { Text(strings.filterCustom) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("dhikr_filter_custom")
                        )
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        IllustratedEmptyState(
                            title = strings.emptyDhikrTitle,
                            body = strings.emptyDhikrBody,
                            actionLabel = strings.addDhikrTitle,
                            onAction = {
                                editingDhikr = null
                                showFormSheet = true
                            }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { dhikr ->
                        DhikrCollectionCard(
                            dhikr = dhikr,
                            strings = strings,
                            onCount = { onCountDhikr(dhikr) },
                            onToggleFavorite = { onToggleFavorite(dhikr) },
                            onEdit = {
                                editingDhikr = dhikr
                                showFormSheet = true
                            },
                            onDelete = { deletingDhikr = dhikr }
                        )
                    }
                }
            }
        }
    }

    if (showFormSheet) {
        DhikrFormBottomSheet(
            initial = editingDhikr,
            strings = strings,
            onDismiss = { showFormSheet = false },
            onSave = { arabic, translit, transMs, transEn, target, ref ->
                val current = editingDhikr
                if (current == null) {
                    onAddDhikr(arabic, translit, transMs, transEn, target, ref)
                } else {
                    onUpdateDhikr(
                        current.copy(
                            arabicText = arabic,
                            transliteration = translit,
                            translationMs = transMs,
                            translationEn = transEn,
                            suggestedTarget = target,
                            referenceSource = ref
                        )
                    )
                }
                showFormSheet = false
            }
        )
    }

    deletingDhikr?.let { target ->
        ConfirmationDialog(
            title = strings.deleteDhikrTitle,
            body = strings.deleteDhikrBody,
            confirmLabel = strings.deleteLabel,
            cancelLabel = strings.cancelLabel,
            isDestructive = true,
            onConfirm = {
                onDeleteDhikr(target)
                deletingDhikr = null
            },
            onDismiss = { deletingDhikr = null }
        )
    }
}

@Composable
private fun DhikrCollectionCard(
    dhikr: DhikrEntity,
    strings: AppStrings,
    onCount: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dhikr_card_${dhikr.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "${dhikr.suggestedTarget}x",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (dhikr.isCustom) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = strings.customBadge,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (dhikr.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = strings.filterFavorites,
                            tint = if (dhikr.isFavorite) GoldAntique else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    if (dhikr.isCustom) {
                        IconButton(onClick = onEdit) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = strings.editLabel,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = strings.deleteLabel,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (dhikr.arabicText.isNotBlank()) {
                Text(
                    text = dhikr.arabicText,
                    style = ArabicCardStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            GoldAccentDivider()

            Text(
                text = dhikr.transliteration,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            val translation = if (strings.languageCode == "en" && dhikr.translationEn.isNotBlank()) {
                dhikr.translationEn
            } else {
                dhikr.translationMs.ifBlank { dhikr.translationEn }
            }
            if (translation.isNotBlank()) {
                Text(
                    text = translation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (dhikr.referenceSource.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = dhikr.referenceSource,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                Button(
                    onClick = onCount,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("dhikr_count_button_${dhikr.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.countNow, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DhikrFormBottomSheet(
    initial: DhikrEntity?,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (arabic: String, translit: String, transMs: String, transEn: String, target: Int, ref: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var arabic by remember { mutableStateOf(initial?.arabicText ?: "") }
    var translit by remember { mutableStateOf(initial?.transliteration ?: "") }
    var transMs by remember { mutableStateOf(initial?.translationMs ?: "") }
    var transEn by remember { mutableStateOf(initial?.translationEn ?: "") }
    var targetStr by remember { mutableStateOf((initial?.suggestedTarget ?: 33).toString()) }
    var reference by remember { mutableStateOf(initial?.referenceSource ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) strings.addDhikrTitle else strings.editDhikrTitle,
                style = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value = arabic,
                onValueChange = { arabic = it; errorMsg = null },
                label = { Text(strings.arabicFieldLabel) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dhikr_form_arabic")
            )
            OutlinedTextField(
                value = translit,
                onValueChange = { translit = it; errorMsg = null },
                label = { Text(strings.translitFieldLabel) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dhikr_form_translit")
            )
            OutlinedTextField(
                value = transMs,
                onValueChange = { transMs = it },
                label = { Text(strings.translationMsFieldLabel) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = transEn,
                onValueChange = { transEn = it },
                label = { Text(strings.translationEnFieldLabel) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = targetStr,
                onValueChange = { targetStr = it.filter { ch -> ch.isDigit() }.take(6); errorMsg = null },
                label = { Text(strings.targetFieldLabel) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = reference,
                onValueChange = { reference = it },
                label = { Text(strings.referenceFieldLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.cancelLabel)
                }
                Button(
                    onClick = {
                        val target = targetStr.toIntOrNull()
                        when {
                            arabic.isBlank() && translit.isBlank() -> {
                                errorMsg = strings.validationRequired
                            }
                            target == null || target <= 0 -> {
                                errorMsg = strings.validationPositiveNumber
                            }
                            else -> {
                                onSave(
                                    arabic.trim(),
                                    translit.trim().ifEmpty { arabic.trim() },
                                    transMs.trim(),
                                    transEn.trim(),
                                    target,
                                    reference.trim()
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dhikr_form_save")
                ) {
                    Text(strings.saveLabel)
                }
            }
        }
    }
}
