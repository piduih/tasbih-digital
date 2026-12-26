package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TasbihDao {

    // Users
    @Query("SELECT * FROM users WHERE id = 1 LIMIT 1")
    fun observeUser(): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = 1 LIMIT 1")
    suspend fun getUser(): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity)

    // Settings
    @Query("SELECT * FROM user_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<UserSettingsEntity?>

    @Query("SELECT * FROM user_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): UserSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: UserSettingsEntity)

    // Dhikr collection
    @Query("SELECT * FROM dhikr ORDER BY isFavorite DESC, sortOrder ASC, id ASC")
    fun observeAllDhikr(): Flow<List<DhikrEntity>>

    @Query("SELECT * FROM dhikr ORDER BY id ASC")
    suspend fun getAllDhikrOnce(): List<DhikrEntity>

    @Query("SELECT * FROM dhikr WHERE id = :id LIMIT 1")
    suspend fun getDhikrById(id: Long): DhikrEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDhikr(dhikr: DhikrEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllDhikr(items: List<DhikrEntity>)

    @Update
    suspend fun updateDhikr(dhikr: DhikrEntity)

    @Delete
    suspend fun deleteDhikr(dhikr: DhikrEntity)

    @Query("UPDATE dhikr SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setDhikrFavorite(id: Long, isFavorite: Boolean, updatedAt: Long)

    // Sessions
    @Query("SELECT * FROM dhikr_sessions ORDER BY updatedAt DESC")
    suspend fun getAllSessionsOnce(): List<DhikrSessionEntity>

    @Query(
        """
        SELECT * FROM dhikr_sessions
        WHERE dhikrId = :dhikrId AND dateKey = :dateKey AND isCompleted = 0
        ORDER BY updatedAt DESC LIMIT 1
        """
    )
    suspend fun getOpenSessionForDhikrToday(dhikrId: Long, dateKey: String): DhikrSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: DhikrSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSessions(sessions: List<DhikrSessionEntity>)

    @Update
    suspend fun updateSession(session: DhikrSessionEntity)

    @Query(
        """
        SELECT s.id AS sessionId, s.dhikrId AS dhikrId, d.arabicText AS arabicText,
               d.transliteration AS transliteration, s.count AS count,
               s.targetCount AS targetCount, s.dateKey AS dateKey,
               s.updatedAt AS updatedAt, s.isCompleted AS isCompleted
        FROM dhikr_sessions s
        INNER JOIN dhikr d ON s.dhikrId = d.id
        WHERE s.count > 0
        ORDER BY s.updatedAt DESC
        LIMIT :limit
        """
    )
    fun observeRecentActivity(limit: Int = 12): Flow<List<RecentActivityRow>>

    // Daily statistics
    @Query("SELECT * FROM daily_statistics ORDER BY dateKey DESC")
    suspend fun getAllDailyStatsOnce(): List<DailyStatEntity>

    @Query("SELECT * FROM daily_statistics WHERE dateKey = :dateKey AND dhikrId = :dhikrId LIMIT 1")
    suspend fun getDailyStat(dateKey: String, dhikrId: Long): DailyStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyStat(stat: DailyStatEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllDailyStats(stats: List<DailyStatEntity>)

    @Query("SELECT COALESCE(SUM(totalCount), 0) FROM daily_statistics WHERE dateKey = :dateKey")
    fun observeTotalForDate(dateKey: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(totalCount), 0) FROM daily_statistics WHERE dateKey >= :startDateKey")
    fun observeTotalSince(startDateKey: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(totalCount), 0) FROM daily_statistics")
    fun observeLifetimeTotal(): Flow<Int>

    @Query(
        """
        SELECT dateKey, COALESCE(SUM(totalCount), 0) AS totalCount
        FROM daily_statistics
        WHERE dateKey >= :startDateKey
        GROUP BY dateKey
        ORDER BY dateKey ASC
        """
    )
    fun observeDailyTotalsSince(startDateKey: String): Flow<List<DateTotalRow>>

    @Query(
        """
        SELECT dateKey, COALESCE(SUM(totalCount), 0) AS totalCount
        FROM daily_statistics
        GROUP BY dateKey
        ORDER BY dateKey DESC
        LIMIT :limit
        """
    )
    fun observeHistoryDays(limit: Int = 60): Flow<List<DateTotalRow>>

    @Query(
        """
        SELECT d.id AS dhikrId, d.arabicText AS arabicText,
               d.transliteration AS transliteration,
               COALESCE(SUM(s.totalCount), 0) AS totalCount
        FROM daily_statistics s
        INNER JOIN dhikr d ON s.dhikrId = d.id
        GROUP BY s.dhikrId
        ORDER BY totalCount DESC
        LIMIT :limit
        """
    )
    fun observeTopDhikr(limit: Int = 5): Flow<List<DhikrFrequencyRow>>

    // Daily goals
    @Query("SELECT * FROM daily_goals ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllGoalsOnce(): List<DailyGoalEntity>

    @Query(
        """
        SELECT g.id AS goalId, g.dhikrId AS dhikrId, g.title AS title,
               d.arabicText AS arabicText, d.transliteration AS transliteration,
               g.targetCount AS targetCount, g.isEnabled AS isEnabled,
               COALESCE(st.totalCount, 0) AS todayCount
        FROM daily_goals g
        INNER JOIN dhikr d ON g.dhikrId = d.id
        LEFT JOIN daily_statistics st ON st.dhikrId = g.dhikrId AND st.dateKey = :dateKey
        ORDER BY g.sortOrder ASC, g.id ASC
        """
    )
    fun observeGoalsWithProgress(dateKey: String): Flow<List<GoalWithProgressRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: DailyGoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllGoals(goals: List<DailyGoalEntity>)

    @Update
    suspend fun updateGoal(goal: DailyGoalEntity)

    @Query("DELETE FROM daily_goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long)

    // Clear for restore
    @Query("DELETE FROM daily_goals")
    suspend fun clearGoals()

    @Query("DELETE FROM daily_statistics")
    suspend fun clearDailyStats()

    @Query("DELETE FROM dhikr_sessions")
    suspend fun clearSessions()

    @Query("DELETE FROM dhikr")
    suspend fun clearDhikr()

    @Transaction
    suspend fun recordDelta(
        dhikrId: Long,
        delta: Int,
        newCounterValue: Int,
        targetCount: Int,
        dateKey: String,
        now: Long
    ) {
        val currentSettings = getSettings() ?: UserSettingsEntity()
        upsertSettings(
            currentSettings.copy(
                lastActiveDhikrId = dhikrId,
                currentCounterValue = newCounterValue.coerceAtLeast(0),
                currentCounterTarget = targetCount.coerceAtLeast(1),
                updatedAt = now
            )
        )

        if (delta == 0) return

        val existingStat = getDailyStat(dateKey, dhikrId)
        val updatedTotal = ((existingStat?.totalCount ?: 0) + delta).coerceAtLeast(0)
        upsertDailyStat(
            DailyStatEntity(
                dateKey = dateKey,
                dhikrId = dhikrId,
                totalCount = updatedTotal,
                updatedAt = now
            )
        )

        val openSession = getOpenSessionForDhikrToday(dhikrId, dateKey)
        if (openSession != null) {
            val updatedCount = (openSession.count + delta).coerceAtLeast(0)
            updateSession(
                openSession.copy(
                    count = updatedCount,
                    targetCount = targetCount,
                    updatedAt = now,
                    isCompleted = updatedCount >= targetCount && targetCount > 0 && delta > 0
                )
            )
        } else if (delta > 0) {
            insertSession(
                DhikrSessionEntity(
                    dhikrId = dhikrId,
                    count = delta,
                    targetCount = targetCount,
                    dateKey = dateKey,
                    startedAt = now,
                    updatedAt = now,
                    isCompleted = delta >= targetCount && targetCount > 0
                )
            )
        }
    }

    @Transaction
    suspend fun resetAllAndRestore(
        user: UserEntity?,
        settings: UserSettingsEntity?,
        dhikrItems: List<DhikrEntity>,
        sessions: List<DhikrSessionEntity>,
        stats: List<DailyStatEntity>,
        goals: List<DailyGoalEntity>
    ) {
        clearGoals()
        clearDailyStats()
        clearSessions()
        clearDhikr()
        if (user != null) upsertUser(user)
        if (dhikrItems.isNotEmpty()) insertAllDhikr(dhikrItems)
        if (sessions.isNotEmpty()) insertAllSessions(sessions)
        if (stats.isNotEmpty()) insertAllDailyStats(stats)
        if (goals.isNotEmpty()) insertAllGoals(goals)
        if (settings != null) upsertSettings(settings)
    }
}
