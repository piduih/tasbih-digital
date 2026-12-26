package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: Long = 1L,
    val displayName: String = "Muslim",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "dhikr")
data class DhikrEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val arabicText: String,
    val transliteration: String,
    val translationMs: String,
    val translationEn: String,
    val suggestedTarget: Int = 33,
    val referenceSource: String = "",
    val isCustom: Boolean = false,
    val isFavorite: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "dhikr_sessions",
    foreignKeys = [
        ForeignKey(
            entity = DhikrEntity::class,
            parentColumns = ["id"],
            childColumns = ["dhikrId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("dhikrId"), Index("dateKey")]
)
data class DhikrSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dhikrId: Long,
    val count: Int = 0,
    val targetCount: Int = 33,
    val dateKey: String, // YYYY-MM-DD
    val startedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "daily_statistics",
    primaryKeys = ["dateKey", "dhikrId"],
    foreignKeys = [
        ForeignKey(
            entity = DhikrEntity::class,
            parentColumns = ["id"],
            childColumns = ["dhikrId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("dhikrId")]
)
data class DailyStatEntity(
    val dateKey: String, // YYYY-MM-DD
    val dhikrId: Long,
    val totalCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val id: Long = 1L,
    val isDarkMode: Boolean = false,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val dailyTarget: Int = 400,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 6,
    val reminderMinute: Int = 30,
    val language: String = "ms", // "ms" or "en"
    val lastActiveDhikrId: Long = 1L,
    val currentCounterValue: Int = 0,
    val currentCounterTarget: Int = 33,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "daily_goals",
    foreignKeys = [
        ForeignKey(
            entity = DhikrEntity::class,
            parentColumns = ["id"],
            childColumns = ["dhikrId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("dhikrId")]
)
data class DailyGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dhikrId: Long,
    val title: String,
    val targetCount: Int,
    val isEnabled: Boolean = true,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class RecentActivityRow(
    val sessionId: Long,
    val dhikrId: Long,
    val arabicText: String,
    val transliteration: String,
    val count: Int,
    val targetCount: Int,
    val dateKey: String,
    val updatedAt: Long,
    val isCompleted: Boolean
)

data class DhikrFrequencyRow(
    val dhikrId: Long,
    val arabicText: String,
    val transliteration: String,
    val totalCount: Int
)

data class DateTotalRow(
    val dateKey: String,
    val totalCount: Int
)

data class GoalWithProgressRow(
    val goalId: Long,
    val dhikrId: Long,
    val title: String,
    val arabicText: String,
    val transliteration: String,
    val targetCount: Int,
    val isEnabled: Boolean,
    val todayCount: Int
)
