package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DateTotalRow
import com.example.data.local.DhikrEntity
import com.example.data.local.DhikrFrequencyRow
import com.example.data.local.GoalWithProgressRow
import com.example.data.repository.TasbihRepository
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.IllustratedEmptyState
import com.example.ui.components.MetricStatCard
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAntique
import com.example.ui.theme.GoldLuminous
import com.example.ui.theme.SuccessJade
import com.example.ui.viewmodel.TasbihUiState
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    uiState: TasbihUiState,
    strings: AppStrings,
    onAddGoal: (dhikrId: Long, title: String, target: Int) -> Unit,
    onUpdateGoal: (goalId: Long, dhikrId: Long, title: String, target: Int, enabled: Boolean) -> Unit,
    onDeleteGoal: (goalId: Long) -> Unit,
    onOpenDhikrInTasbih: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalWithProgressRow?>(null) }
    var deletingGoal by remember { mutableStateOf<GoalWithProgressRow?>(null) }

    val numberFmt = NumberFormat.getIntegerInstance()
    val locale = if (strings.languageCode == "en") Locale.ENGLISH else Locale.forLanguageTag("ms-MY")

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (selectedTab == 2 && uiState.allDhikr.isNotEmpty()) {
                FloatingActionButton(
                    onClick = {
                        editingGoal = null
                        showGoalDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("goals_add_fab")
                ) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = strings.addGoalTitle)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Text(
                    text = strings.navStats,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )

                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(strings.tabOverview) },
                        modifier = Modifier.testTag("stats_tab_overview")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(strings.tabHistory) },
                        modifier = Modifier.testTag("stats_tab_history")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text(strings.tabGoals) },
                        modifier = Modifier.testTag("stats_tab_goals")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        // Lifetime Total Hero Card
                        item {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(EmeraldDeep, EmeraldPrimary)
                                        )
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = strings.lifetimeTotalLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = GoldLuminous
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = numberFmt.format(uiState.lifetimeTotal),
                                            style = MaterialTheme.typography.displayLarge,
                                            color = Color.White
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(GoldAntique.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents,
                                            contentDescription = null,
                                            tint = GoldLuminous,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Today / Week / Month Row
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricStatCard(
                                    label = strings.todayLabel,
                                    value = numberFmt.format(uiState.todayTotal),
                                    modifier = Modifier.weight(1f)
                                )
                                MetricStatCard(
                                    label = strings.weekLabel,
                                    value = numberFmt.format(uiState.weekTotal),
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricStatCard(
                                    label = strings.monthLabel,
                                    value = numberFmt.format(uiState.monthTotal),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // 7-day bar chart
                        item {
                            WeeklyBarChartCard(
                                last7Days = uiState.last7Days,
                                dailyTarget = uiState.settings.dailyTarget,
                                title = strings.last7DaysTitle,
                                emptyMessage = strings.noStatsYet,
                                locale = locale
                            )
                        }

                        // Most Frequent Dhikr
                        item {
                            Text(
                                text = strings.topDhikrTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        if (uiState.topDhikr.isEmpty()) {
                            item {
                                IllustratedEmptyState(
                                    title = strings.noActivityTitle,
                                    body = strings.noStatsYet
                                )
                            }
                        } else {
                            val maxCount = uiState.topDhikr.maxOfOrNull { it.totalCount }?.coerceAtLeast(1) ?: 1
                            items(uiState.topDhikr, key = { it.dhikrId }) { row ->
                                TopDhikrRowCard(
                                    row = row,
                                    maxCount = maxCount,
                                    onClick = { onOpenDhikrInTasbih(row.dhikrId) }
                                )
                            }
                        }
                    }

                    1 -> {
                        if (uiState.historyDays.isEmpty()) {
                            item {
                                IllustratedEmptyState(
                                    title = strings.noActivityTitle,
                                    body = strings.noStatsYet
                                )
                            }
                        } else {
                            items(uiState.historyDays, key = { it.dateKey }) { day ->
                                val reached = day.totalCount >= uiState.settings.dailyTarget
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = TasbihRepository.readableDateLabel(day.dateKey, locale),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${strings.dailyTargetLabel}: ${numberFmt.format(uiState.settings.dailyTarget)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (reached) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = strings.completedBadge,
                                                    tint = SuccessJade,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Text(
                                                text = numberFmt.format(day.totalCount),
                                                style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (reached) SuccessJade else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        val completedCount = uiState.goals.count { it.todayCount >= it.targetCount }
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    Text(
                                        text = strings.dailyGoalsTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = strings.goalsCompletedSummary(completedCount, uiState.goals.size),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }

                        if (uiState.goals.isEmpty()) {
                            item {
                                IllustratedEmptyState(
                                    title = strings.emptyGoalsTitle,
                                    body = strings.emptyGoalsBody,
                                    actionLabel = strings.addGoalTitle,
                                    onAction = {
                                        editingGoal = null
                                        showGoalDialog = true
                                    }
                                )
                            }
                        } else {
                            items(uiState.goals, key = { it.goalId }) { goal ->
                                GoalProgressCard(
                                    goal = goal,
                                    strings = strings,
                                    onTapCount = { onOpenDhikrInTasbih(goal.dhikrId) },
                                    onEdit = {
                                        editingGoal = goal
                                        showGoalDialog = true
                                    },
                                    onDelete = { deletingGoal = goal }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGoalDialog && uiState.allDhikr.isNotEmpty()) {
        GoalFormDialog(
            initial = editingGoal,
            dhikrList = uiState.allDhikr,
            strings = strings,
            onDismiss = { showGoalDialog = false },
            onSave = { dhikrId, title, target ->
                val current = editingGoal
                if (current == null) {
                    onAddGoal(dhikrId, title, target)
                } else {
                    onUpdateGoal(current.goalId, dhikrId, title, target, current.isEnabled)
                }
                showGoalDialog = false
            }
        )
    }

    deletingGoal?.let { target ->
        ConfirmationDialog(
            title = strings.deleteGoalTitle,
            body = strings.deleteGoalBody,
            confirmLabel = strings.deleteLabel,
            cancelLabel = strings.cancelLabel,
            isDestructive = true,
            onConfirm = {
                onDeleteGoal(target.goalId)
                deletingGoal = null
            },
            onDismiss = { deletingGoal = null }
        )
    }
}

@Composable
private fun WeeklyBarChartCard(
    last7Days: List<DateTotalRow>,
    dailyTarget: Int,
    title: String,
    emptyMessage: String,
    locale: Locale
) {
    val map = remember(last7Days) { last7Days.associate { it.dateKey to it.totalCount } }
    val days = remember {
        (6 downTo 0).map { offset ->
            val key = TasbihRepository.daysAgoKey(offset)
            key to (map[key] ?: 0)
        }
    }
    val hasData = days.any { it.second > 0 }
    val maxVal = maxOf(days.maxOfOrNull { it.second } ?: 1, dailyTarget.coerceAtLeast(1))
    val primaryColor = MaterialTheme.colorScheme.primary
    val goldColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                val barCount = days.size
                val slotWidth = size.width / barCount
                val barWidth = (slotWidth * 0.46f).coerceAtMost(32.dp.toPx())
                val chartHeight = size.height - 8.dp.toPx()

                days.forEachIndexed { idx, (_, count) ->
                    val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                    // Track pill
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(x, 0f),
                        size = Size(barWidth, chartHeight),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    if (count > 0) {
                        val ratio = (count.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                        val barH = chartHeight * ratio
                        drawRoundRect(
                            color = if (count >= dailyTarget) goldColor else primaryColor,
                            topLeft = Offset(x, chartHeight - barH),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                days.forEach { (key, count) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = TasbihRepository.shortDayLabel(key, locale),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (count >= dailyTarget) goldColor else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (!hasData) {
                Text(
                    text = emptyMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TopDhikrRowCard(
    row: DhikrFrequencyRow,
    maxCount: Int,
    onClick: () -> Unit
) {
    val progress = (row.totalCount.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = row.transliteration,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${row.totalCount}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
private fun GoalProgressCard(
    goal: GoalWithProgressRow,
    strings: AppStrings,
    onTapCount: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val progress = (goal.todayCount.toFloat() / goal.targetCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val completed = goal.todayCount >= goal.targetCount

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onTapCount)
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
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = goal.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (completed) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = strings.completedBadge,
                                tint = SuccessJade,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = "${goal.todayCount} / ${goal.targetCount}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (completed) SuccessJade else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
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

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (completed) SuccessJade else GoldAntique,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalFormDialog(
    initial: GoalWithProgressRow?,
    dhikrList: List<DhikrEntity>,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (dhikrId: Long, title: String, target: Int) -> Unit
) {
    var selectedDhikr by remember {
        mutableStateOf(
            dhikrList.firstOrNull { it.id == initial?.dhikrId } ?: dhikrList.first()
        )
    }
    var title by remember { mutableStateOf(initial?.title ?: selectedDhikr.transliteration) }
    var targetStr by remember { mutableStateOf((initial?.targetCount ?: 100).toString()) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addGoalTitle else strings.editGoalTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedDhikr.transliteration,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.chooseDhikrLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        dhikrList.forEach { d ->
                            DropdownMenuItem(
                                text = { Text(d.transliteration) },
                                onClick = {
                                    selectedDhikr = d
                                    if (initial == null) title = d.transliteration
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text(strings.goalTitleHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetStr,
                    onValueChange = { targetStr = it.filter { c -> c.isDigit() }.take(6); error = null },
                    label = { Text(strings.targetFieldLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val t = targetStr.toIntOrNull()
                    if (t == null || t <= 0) {
                        error = strings.validationPositiveNumber
                    } else {
                        onSave(selectedDhikr.id, title.trim().ifEmpty { selectedDhikr.transliteration }, t)
                    }
                },
                modifier = Modifier.testTag("goal_form_save")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel)
            }
        }
    )
}
