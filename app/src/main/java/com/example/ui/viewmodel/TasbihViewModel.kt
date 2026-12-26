package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DateTotalRow
import com.example.data.local.DhikrEntity
import com.example.data.local.DhikrFrequencyRow
import com.example.data.local.GoalWithProgressRow
import com.example.data.local.RecentActivityRow
import com.example.data.local.UserEntity
import com.example.data.local.UserSettingsEntity
import com.example.data.repository.TasbihRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FeedbackEvent {
    TAP,
    TARGET_REACHED
}

data class TasbihUiState(
    val user: UserEntity = UserEntity(),
    val settings: UserSettingsEntity = UserSettingsEntity(),
    val allDhikr: List<DhikrEntity> = emptyList(),
    val recentActivity: List<RecentActivityRow> = emptyList(),
    val todayTotal: Int = 0,
    val weekTotal: Int = 0,
    val monthTotal: Int = 0,
    val lifetimeTotal: Int = 0,
    val last7Days: List<DateTotalRow> = emptyList(),
    val historyDays: List<DateTotalRow> = emptyList(),
    val topDhikr: List<DhikrFrequencyRow> = emptyList(),
    val goals: List<GoalWithProgressRow> = emptyList(),
    val activeCount: Int = 0,
    val activeTarget: Int = 33,
    val activeDhikrId: Long = 1L,
    val isFullScreen: Boolean = false,
    val canUndo: Boolean = false,
    val isLoaded: Boolean = false
) {
    val activeDhikr: DhikrEntity?
        get() = allDhikr.firstOrNull { it.id == activeDhikrId } ?: allDhikr.firstOrNull()

    val dailyProgressFraction: Float
        get() {
            val target = settings.dailyTarget.coerceAtLeast(1)
            return (todayTotal.toFloat() / target.toFloat()).coerceIn(0f, 1f)
        }

    val dailyProgressPercent: Int
        get() = (dailyProgressFraction * 100f).toInt().coerceIn(0, 999)

    val counterProgressFraction: Float
        get() {
            val target = activeTarget.coerceAtLeast(1)
            return (activeCount.toFloat() / target.toFloat()).coerceIn(0f, 1f)
        }
}

private data class CoreBundle(
    val user: UserEntity?,
    val settings: UserSettingsEntity?,
    val dhikr: List<DhikrEntity>,
    val recent: List<RecentActivityRow>,
    val goals: List<GoalWithProgressRow>
)

private data class StatsBundle(
    val today: Int,
    val week: Int,
    val month: Int,
    val lifetime: Int,
    val last7Days: List<DateTotalRow>,
    val historyDays: List<DateTotalRow>,
    val topDhikr: List<DhikrFrequencyRow>
)

class TasbihViewModel(private val repository: TasbihRepository) : ViewModel() {

    private val _isFullScreen = MutableStateFlow(false)
    private val _localCount = MutableStateFlow<Int?>(null)
    private val _localTarget = MutableStateFlow<Int?>(null)
    private val _localDhikrId = MutableStateFlow<Long?>(null)
    private val _canUndo = MutableStateFlow(false)

    private val _feedbackEvents = MutableSharedFlow<FeedbackEvent>(extraBufferCapacity = 8)
    val feedbackEvents: SharedFlow<FeedbackEvent> = _feedbackEvents.asSharedFlow()

    private val _statusMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val statusMessages: SharedFlow<String> = _statusMessages.asSharedFlow()

    private val undoStack = ArrayDeque<Int>()
    private var lastTapElapsedMs: Long = 0L

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private val coreFlow = combine(
        repository.observeUser(),
        repository.observeSettings(),
        repository.observeAllDhikr(),
        repository.observeRecentActivity(12),
        repository.observeGoalsWithProgress()
    ) { user, settings, dhikr, recent, goals ->
        CoreBundle(user, settings, dhikr, recent, goals)
    }

    private val statsFlow = combine(
        repository.observeTodayTotal(),
        repository.observeWeekTotal(),
        repository.observeMonthTotal(),
        repository.observeLifetimeTotal(),
        repository.observeLast7DaysTotals(),
        repository.observeHistoryDays(45),
        repository.observeTopDhikr(6)
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        StatsBundle(
            today = values[0] as Int,
            week = values[1] as Int,
            month = values[2] as Int,
            lifetime = values[3] as Int,
            last7Days = values[4] as List<DateTotalRow>,
            historyDays = values[5] as List<DateTotalRow>,
            topDhikr = values[6] as List<DhikrFrequencyRow>
        )
    }

    private val localUiFlow = combine(
        _localCount,
        _localTarget,
        _localDhikrId,
        _isFullScreen,
        _canUndo
    ) { count, target, dhikrId, fullScreen, canUndo ->
        LocalOverlay(count, target, dhikrId, fullScreen, canUndo)
    }

    private data class LocalOverlay(
        val count: Int?,
        val target: Int?,
        val dhikrId: Long?,
        val isFullScreen: Boolean,
        val canUndo: Boolean
    )

    val uiState: StateFlow<TasbihUiState> = combine(
        coreFlow,
        statsFlow,
        localUiFlow
    ) { core, stats, local ->
        val settings = core.settings ?: UserSettingsEntity()
        val effectiveDhikrId = local.dhikrId ?: settings.lastActiveDhikrId
        val resolvedDhikrId = core.dhikr.firstOrNull { it.id == effectiveDhikrId }?.id
            ?: core.dhikr.firstOrNull()?.id
            ?: 1L
        val effectiveCount = local.count ?: settings.currentCounterValue
        val effectiveTarget = local.target ?: settings.currentCounterTarget.coerceAtLeast(1)

        TasbihUiState(
            user = core.user ?: UserEntity(),
            settings = settings,
            allDhikr = core.dhikr,
            recentActivity = core.recent,
            todayTotal = stats.today,
            weekTotal = stats.week,
            monthTotal = stats.month,
            lifetimeTotal = stats.lifetime,
            last7Days = stats.last7Days,
            historyDays = stats.historyDays,
            topDhikr = stats.topDhikr,
            goals = core.goals,
            activeCount = effectiveCount,
            activeTarget = effectiveTarget,
            activeDhikrId = resolvedDhikrId,
            isFullScreen = local.isFullScreen,
            canUndo = local.canUndo,
            isLoaded = core.settings != null || core.dhikr.isNotEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TasbihUiState()
    )

    fun incrementCounter() {
        val now = System.currentTimeMillis()
        // Prevent accidental duplicate double-taps within 95ms
        if (now - lastTapElapsedMs < 95L) return
        lastTapElapsedMs = now

        val state = uiState.value
        val previous = state.activeCount
        val next = previous + 1
        val target = state.activeTarget.coerceAtLeast(1)

        pushUndo(previous)
        _localCount.value = next
        _localDhikrId.value = state.activeDhikrId
        _localTarget.value = target

        if (next == target) {
            _feedbackEvents.tryEmit(FeedbackEvent.TARGET_REACHED)
        } else {
            _feedbackEvents.tryEmit(FeedbackEvent.TAP)
        }

        viewModelScope.launch {
            repository.recordCountDelta(
                dhikrId = state.activeDhikrId,
                delta = 1,
                newCounterValue = next,
                targetCount = target
            )
        }
    }

    fun undoLastCount() {
        val state = uiState.value
        if (state.activeCount <= 0 && undoStack.isEmpty()) return

        val previous = if (undoStack.isNotEmpty()) {
            undoStack.removeLast()
        } else {
            (state.activeCount - 1).coerceAtLeast(0)
        }
        val delta = previous - state.activeCount
        _canUndo.value = undoStack.isNotEmpty() || previous > 0
        _localCount.value = previous

        viewModelScope.launch {
            repository.recordCountDelta(
                dhikrId = state.activeDhikrId,
                delta = delta,
                newCounterValue = previous,
                targetCount = state.activeTarget
            )
        }
    }

    fun resetCounter() {
        val state = uiState.value
        undoStack.clear()
        _canUndo.value = false
        _localCount.value = 0

        viewModelScope.launch {
            // Only resets live counter display; saved daily statistics stay intact
            repository.saveCounterState(
                dhikrId = state.activeDhikrId,
                counterValue = 0,
                targetCount = state.activeTarget
            )
        }
    }

    fun setTarget(target: Int) {
        val safeTarget = target.coerceIn(1, 100_000)
        val state = uiState.value
        _localTarget.value = safeTarget
        viewModelScope.launch {
            repository.saveCounterState(
                dhikrId = state.activeDhikrId,
                counterValue = state.activeCount,
                targetCount = safeTarget
            )
        }
    }

    fun selectActiveDhikr(dhikr: DhikrEntity, resetLiveCount: Boolean = false) {
        val current = uiState.value
        val newCount = if (resetLiveCount || dhikr.id != current.activeDhikrId) 0 else current.activeCount
        val newTarget = dhikr.suggestedTarget.coerceAtLeast(1)
        if (resetLiveCount || dhikr.id != current.activeDhikrId) {
            undoStack.clear()
            _canUndo.value = false
        }
        _localDhikrId.value = dhikr.id
        _localCount.value = newCount
        _localTarget.value = newTarget
        viewModelScope.launch {
            repository.saveCounterState(
                dhikrId = dhikr.id,
                counterValue = newCount,
                targetCount = newTarget
            )
        }
    }

    fun setFullScreen(enabled: Boolean) {
        _isFullScreen.value = enabled
    }

    fun toggleFavorite(dhikr: DhikrEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(dhikr)
        }
    }

    fun addCustomDhikr(
        arabicText: String,
        transliteration: String,
        translationMs: String,
        translationEn: String,
        suggestedTarget: Int,
        referenceSource: String
    ) {
        viewModelScope.launch {
            repository.addCustomDhikr(
                arabicText = arabicText,
                transliteration = transliteration,
                translationMs = translationMs,
                translationEn = translationEn,
                suggestedTarget = suggestedTarget,
                referenceSource = referenceSource
            )
        }
    }

    fun updateDhikr(dhikr: DhikrEntity) {
        viewModelScope.launch {
            repository.updateDhikr(dhikr)
        }
    }

    fun deleteDhikr(dhikr: DhikrEntity) {
        viewModelScope.launch {
            repository.deleteDhikr(dhikr)
            if (_localDhikrId.value == dhikr.id) {
                _localDhikrId.value = null
                _localCount.value = null
                _localTarget.value = null
            }
        }
    }

    fun addGoal(dhikrId: Long, title: String, targetCount: Int) {
        viewModelScope.launch {
            repository.addGoal(dhikrId, title, targetCount)
        }
    }

    fun updateGoal(goalId: Long, dhikrId: Long, title: String, targetCount: Int, isEnabled: Boolean) {
        viewModelScope.launch {
            repository.updateGoal(goalId, dhikrId, title, targetCount, isEnabled)
        }
    }

    fun deleteGoal(goalId: Long) {
        viewModelScope.launch {
            repository.deleteGoal(goalId)
        }
    }

    fun updateDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(isDarkMode = enabled) }
        }
    }

    fun updateSound(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(soundEnabled = enabled) }
        }
    }

    fun updateVibration(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(vibrationEnabled = enabled) }
        }
    }

    fun updateLanguage(language: String) {
        val normalized = if (language == "en") "en" else "ms"
        viewModelScope.launch {
            repository.updateSettings { it.copy(language = normalized) }
        }
    }

    fun updateDailyTarget(target: Int) {
        val safeTarget = target.coerceIn(10, 100_000)
        viewModelScope.launch {
            repository.updateSettings { it.copy(dailyTarget = safeTarget) }
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            repository.updateDisplayName(name)
        }
    }

    fun updateReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    reminderEnabled = enabled,
                    reminderHour = hour.coerceIn(0, 23),
                    reminderMinute = minute.coerceIn(0, 59)
                )
            }
        }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(rawJson: String, onSuccess: (Int) -> Unit, onError: () -> Unit) {
        viewModelScope.launch {
            val result = repository.importBackupJson(rawJson)
            result.fold(
                onSuccess = { count ->
                    _localCount.value = null
                    _localTarget.value = null
                    _localDhikrId.value = null
                    undoStack.clear()
                    _canUndo.value = false
                    onSuccess(count)
                },
                onFailure = { onError() }
            )
        }
    }

    fun postMessage(msg: String) {
        _statusMessages.tryEmit(msg)
    }

    private fun pushUndo(value: Int) {
        if (undoStack.size >= 50) undoStack.removeFirst()
        undoStack.addLast(value)
        _canUndo.value = true
    }

    class Factory(private val repository: TasbihRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TasbihViewModel(repository) as T
        }
    }
}
