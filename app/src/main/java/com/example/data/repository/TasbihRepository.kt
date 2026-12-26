package com.example.data.repository

import com.example.data.backup.BackupManager
import com.example.data.backup.TasbihBackupPayload
import com.example.data.local.DailyGoalEntity
import com.example.data.local.DateTotalRow
import com.example.data.local.DhikrEntity
import com.example.data.local.DhikrFrequencyRow
import com.example.data.local.GoalWithProgressRow
import com.example.data.local.RecentActivityRow
import com.example.data.local.TasbihDao
import com.example.data.local.TasbihDatabase
import com.example.data.local.UserEntity
import com.example.data.local.UserSettingsEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class TasbihRepository(private val dao: TasbihDao) {

    fun observeUser(): Flow<UserEntity?> = dao.observeUser()
    fun observeSettings(): Flow<UserSettingsEntity?> = dao.observeSettings()
    fun observeAllDhikr(): Flow<List<DhikrEntity>> = dao.observeAllDhikr()
    fun observeRecentActivity(limit: Int = 10): Flow<List<RecentActivityRow>> = dao.observeRecentActivity(limit)
    fun observeTodayTotal(): Flow<Int> = dao.observeTotalForDate(todayKey())
    fun observeWeekTotal(): Flow<Int> = dao.observeTotalSince(daysAgoKey(6))
    fun observeMonthTotal(): Flow<Int> = dao.observeTotalSince(startOfMonthKey())
    fun observeLifetimeTotal(): Flow<Int> = dao.observeLifetimeTotal()
    fun observeLast7DaysTotals(): Flow<List<DateTotalRow>> = dao.observeDailyTotalsSince(daysAgoKey(6))
    fun observeHistoryDays(limit: Int = 45): Flow<List<DateTotalRow>> = dao.observeHistoryDays(limit)
    fun observeTopDhikr(limit: Int = 5): Flow<List<DhikrFrequencyRow>> = dao.observeTopDhikr(limit)
    fun observeGoalsWithProgress(): Flow<List<GoalWithProgressRow>> = dao.observeGoalsWithProgress(todayKey())

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        TasbihDatabase.seedIfEmpty(dao)
    }

    suspend fun recordCountDelta(
        dhikrId: Long,
        delta: Int,
        newCounterValue: Int,
        targetCount: Int
    ) = withContext(Dispatchers.IO) {
        dao.recordDelta(
            dhikrId = dhikrId,
            delta = delta,
            newCounterValue = newCounterValue,
            targetCount = targetCount,
            dateKey = todayKey(),
            now = System.currentTimeMillis()
        )
    }

    suspend fun saveCounterState(
        dhikrId: Long,
        counterValue: Int,
        targetCount: Int
    ) = withContext(Dispatchers.IO) {
        val current = dao.getSettings() ?: UserSettingsEntity()
        dao.upsertSettings(
            current.copy(
                lastActiveDhikrId = dhikrId,
                currentCounterValue = counterValue.coerceAtLeast(0),
                currentCounterTarget = targetCount.coerceAtLeast(1),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateSettings(transform: (UserSettingsEntity) -> UserSettingsEntity) =
        withContext(Dispatchers.IO) {
            val current = dao.getSettings() ?: UserSettingsEntity()
            dao.upsertSettings(transform(current).copy(updatedAt = System.currentTimeMillis()))
        }

    suspend fun updateDisplayName(name: String) = withContext(Dispatchers.IO) {
        val current = dao.getUser() ?: UserEntity()
        dao.upsertUser(current.copy(displayName = name.trim().ifEmpty { "Muslim" }, updatedAt = System.currentTimeMillis()))
    }

    suspend fun addCustomDhikr(
        arabicText: String,
        transliteration: String,
        translationMs: String,
        translationEn: String,
        suggestedTarget: Int,
        referenceSource: String
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.insertDhikr(
            DhikrEntity(
                arabicText = arabicText.trim(),
                transliteration = transliteration.trim(),
                translationMs = translationMs.trim(),
                translationEn = translationEn.trim(),
                suggestedTarget = suggestedTarget.coerceAtLeast(1),
                referenceSource = referenceSource.trim(),
                isCustom = true,
                isFavorite = false,
                sortOrder = 100,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateDhikr(dhikr: DhikrEntity) = withContext(Dispatchers.IO) {
        dao.updateDhikr(dhikr.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteDhikr(dhikr: DhikrEntity) = withContext(Dispatchers.IO) {
        dao.deleteDhikr(dhikr)
    }

    suspend fun toggleFavorite(dhikr: DhikrEntity) = withContext(Dispatchers.IO) {
        dao.setDhikrFavorite(dhikr.id, !dhikr.isFavorite, System.currentTimeMillis())
    }

    suspend fun addGoal(dhikrId: Long, title: String, targetCount: Int): Long =
        withContext(Dispatchers.IO) {
            dao.insertGoal(
                DailyGoalEntity(
                    dhikrId = dhikrId,
                    title = title.trim(),
                    targetCount = targetCount.coerceAtLeast(1),
                    isEnabled = true,
                    sortOrder = 50
                )
            )
        }

    suspend fun updateGoal(goalId: Long, dhikrId: Long, title: String, targetCount: Int, isEnabled: Boolean) =
        withContext(Dispatchers.IO) {
            dao.updateGoal(
                DailyGoalEntity(
                    id = goalId,
                    dhikrId = dhikrId,
                    title = title.trim(),
                    targetCount = targetCount.coerceAtLeast(1),
                    isEnabled = isEnabled
                )
            )
        }

    suspend fun deleteGoal(goalId: Long) = withContext(Dispatchers.IO) {
        dao.deleteGoalById(goalId)
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val payload = TasbihBackupPayload(
            user = dao.getUser(),
            settings = dao.getSettings(),
            dhikrItems = dao.getAllDhikrOnce(),
            sessions = dao.getAllSessionsOnce(),
            stats = dao.getAllDailyStatsOnce(),
            goals = dao.getAllGoalsOnce()
        )
        BackupManager.serialize(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = BackupManager.deserialize(rawJson)
            dao.resetAllAndRestore(
                user = payload.user,
                settings = payload.settings,
                dhikrItems = payload.dhikrItems,
                sessions = payload.sessions,
                stats = payload.stats,
                goals = payload.goals
            )
            payload.dhikrItems.size
        }
    }

    companion object {
        private fun dateFormat(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        fun todayKey(): String = dateFormat().format(Date())

        fun daysAgoKey(daysAgo: Int): String {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            return dateFormat().format(cal.time)
        }

        fun startOfMonthKey(): String {
            val cal = Calendar.getInstance()
            cal.set(Calendar.DAY_OF_MONTH, 1)
            return dateFormat().format(cal.time)
        }

        fun shortDayLabel(dateKey: String, locale: Locale): String {
            return runCatching {
                val parsed = dateFormat().parse(dateKey) ?: return dateKey.takeLast(2)
                SimpleDateFormat("EEE", locale).format(parsed)
            }.getOrDefault(dateKey.takeLast(2))
        }

        fun readableDateLabel(dateKey: String, locale: Locale): String {
            return runCatching {
                val parsed = dateFormat().parse(dateKey) ?: return dateKey
                SimpleDateFormat("dd MMM yyyy", locale).format(parsed)
            }.getOrDefault(dateKey)
        }
    }
}
