package com.example.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.feedback.HapticSoundFeedback
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.DhikrScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.TasbihScreen
import com.example.ui.viewmodel.FeedbackEvent
import com.example.ui.viewmodel.TasbihViewModel
import kotlinx.coroutines.flow.collectLatest

enum class TasbihDestination(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TASBIH("tasbih", Icons.Filled.RadioButtonChecked, Icons.Outlined.RadioButtonChecked, "nav_tasbih"),
    DHIKR("dhikr", Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "nav_dhikr"),
    STATS("stats", Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_stats"),
    SETTINGS("settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
}

@Composable
fun TasbihAppRoot(
    viewModel: TasbihViewModel,
    onDarkThemeChanged: (Boolean) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = stringsFor(uiState.settings.language)
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var currentDest by rememberSaveable { mutableStateOf(TasbihDestination.HOME) }

    val feedback = remember { HapticSoundFeedback(context) }
    DisposableEffect(Unit) {
        onDispose { feedback.release() }
    }

    LaunchedEffect(uiState.settings.isDarkMode) {
        onDarkThemeChanged(uiState.settings.isDarkMode)
    }

    LaunchedEffect(Unit) {
        viewModel.feedbackEvents.collectLatest { event ->
            val currentSettings = viewModel.uiState.value.settings
            when (event) {
                FeedbackEvent.TAP -> feedback.onTap(
                    soundEnabled = currentSettings.soundEnabled,
                    vibrationEnabled = currentSettings.vibrationEnabled
                )
                FeedbackEvent.TARGET_REACHED -> feedback.onTargetReached(
                    soundEnabled = currentSettings.soundEnabled,
                    vibrationEnabled = currentSettings.vibrationEnabled
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.statusMessages.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val showChrome = !(currentDest == TasbihDestination.TASBIH && uiState.isFullScreen)

    fun labelFor(dest: TasbihDestination): String = when (dest) {
        TasbihDestination.HOME -> strings.navHome
        TasbihDestination.TASBIH -> strings.navTasbih
        TasbihDestination.DHIKR -> strings.navDhikr
        TasbihDestination.STATS -> strings.navStats
        TasbihDestination.SETTINGS -> strings.navSettings
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        TasbihDestination.entries.forEach { dest ->
                            val selected = currentDest == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (currentDest != dest && dest != TasbihDestination.TASBIH) {
                                        viewModel.setFullScreen(false)
                                    }
                                    currentDest = dest
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = labelFor(dest)
                                    )
                                },
                                label = {
                                    Text(
                                        text = labelFor(dest),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        TasbihDestination.entries.forEach { dest ->
                            val selected = currentDest == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDest = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = labelFor(dest)
                                    )
                                },
                                label = { Text(labelFor(dest), maxLines = 1) },
                                modifier = Modifier.testTag("${dest.testTag}_rail")
                            )
                        }
                    }
                }

                Crossfade(
                    targetState = currentDest,
                    label = "screen_transition",
                    modifier = Modifier.weight(1f)
                ) { dest ->
                    when (dest) {
                        TasbihDestination.HOME -> HomeScreen(
                            uiState = uiState,
                            strings = strings,
                            onOpenTasbih = { currentDest = TasbihDestination.TASBIH },
                            onOpenStats = { currentDest = TasbihDestination.STATS },
                            onOpenActivityDhikr = { dhikrId ->
                                uiState.allDhikr.firstOrNull { it.id == dhikrId }?.let {
                                    viewModel.selectActiveDhikr(it)
                                }
                                currentDest = TasbihDestination.TASBIH
                            }
                        )

                        TasbihDestination.TASBIH -> TasbihScreen(
                            uiState = uiState,
                            strings = strings,
                            onIncrement = viewModel::incrementCounter,
                            onUndo = viewModel::undoLastCount,
                            onReset = viewModel::resetCounter,
                            onSetTarget = viewModel::setTarget,
                            onSelectDhikr = { viewModel.selectActiveDhikr(it) },
                            onToggleSound = viewModel::updateSound,
                            onToggleVibration = viewModel::updateVibration,
                            onSetFullScreen = viewModel::setFullScreen
                        )

                        TasbihDestination.DHIKR -> DhikrScreen(
                            uiState = uiState,
                            strings = strings,
                            onCountDhikr = { dhikr ->
                                viewModel.selectActiveDhikr(dhikr, resetLiveCount = true)
                                currentDest = TasbihDestination.TASBIH
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onAddDhikr = viewModel::addCustomDhikr,
                            onUpdateDhikr = viewModel::updateDhikr,
                            onDeleteDhikr = viewModel::deleteDhikr
                        )

                        TasbihDestination.STATS -> StatisticsScreen(
                            uiState = uiState,
                            strings = strings,
                            onAddGoal = viewModel::addGoal,
                            onUpdateGoal = viewModel::updateGoal,
                            onDeleteGoal = viewModel::deleteGoal,
                            onOpenDhikrInTasbih = { dhikrId ->
                                uiState.allDhikr.firstOrNull { it.id == dhikrId }?.let {
                                    viewModel.selectActiveDhikr(it)
                                }
                                currentDest = TasbihDestination.TASBIH
                            }
                        )

                        TasbihDestination.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            strings = strings,
                            onToggleDarkMode = viewModel::updateDarkMode,
                            onToggleSound = viewModel::updateSound,
                            onToggleVibration = viewModel::updateVibration,
                            onSelectLanguage = viewModel::updateLanguage,
                            onUpdateDailyTarget = viewModel::updateDailyTarget,
                            onUpdateDisplayName = viewModel::updateDisplayName,
                            onUpdateReminder = viewModel::updateReminder,
                            onExportJson = viewModel::exportBackupJson,
                            onImportJson = viewModel::importBackupJson,
                            onShowMessage = viewModel::postMessage
                        )
                    }
                }
            }
        }
    }
}
