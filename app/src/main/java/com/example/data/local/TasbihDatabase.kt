package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        DhikrEntity::class,
        DhikrSessionEntity::class,
        DailyStatEntity::class,
        UserSettingsEntity::class,
        DailyGoalEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TasbihDatabase : RoomDatabase() {

    abstract fun tasbihDao(): TasbihDao

    companion object {
        @Volatile
        private var INSTANCE: TasbihDatabase? = null

        fun getInstance(context: Context): TasbihDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TasbihDatabase::class.java,
                    "tasbih_digital.db"
                )
                    .addCallback(SeedCallback())
                    .build()
                    .also { INSTANCE = it }
            }
        }

        val DEFAULT_DHIKR_LIST: List<DhikrEntity> = listOf(
            DhikrEntity(
                id = 1L,
                arabicText = "سُبْحَانَ اللَّهِ",
                transliteration = "Subhanallah",
                translationMs = "Maha Suci Allah",
                translationEn = "Glory be to Allah",
                suggestedTarget = 33,
                referenceSource = "Sahih Muslim 597",
                isCustom = false,
                isFavorite = true,
                sortOrder = 1
            ),
            DhikrEntity(
                id = 2L,
                arabicText = "الْحَمْدُ لِلَّهِ",
                transliteration = "Alhamdulillah",
                translationMs = "Segala puji bagi Allah",
                translationEn = "All praise is due to Allah",
                suggestedTarget = 33,
                referenceSource = "Sahih Muslim 597",
                isCustom = false,
                isFavorite = true,
                sortOrder = 2
            ),
            DhikrEntity(
                id = 3L,
                arabicText = "اللَّهُ أَكْبَرُ",
                transliteration = "Allahu Akbar",
                translationMs = "Allah Maha Besar",
                translationEn = "Allah is the Greatest",
                suggestedTarget = 34,
                referenceSource = "Sahih Muslim 597",
                isCustom = false,
                isFavorite = true,
                sortOrder = 3
            ),
            DhikrEntity(
                id = 4L,
                arabicText = "لَا إِلَٰهَ إِلَّا اللَّهُ",
                transliteration = "La ilaha illallah",
                translationMs = "Tiada Tuhan yang berhak disembah melainkan Allah",
                translationEn = "There is no deity worthy of worship except Allah",
                suggestedTarget = 100,
                referenceSource = "Sunan at-Tirmidhi 3383",
                isCustom = false,
                isFavorite = false,
                sortOrder = 4
            ),
            DhikrEntity(
                id = 5L,
                arabicText = "أَسْتَغْفِرُ اللَّهَ",
                transliteration = "Astaghfirullah",
                translationMs = "Aku memohon keampunan kepada Allah",
                translationEn = "I seek forgiveness from Allah",
                suggestedTarget = 100,
                referenceSource = "Sahih Muslim 591",
                isCustom = false,
                isFavorite = true,
                sortOrder = 5
            ),
            DhikrEntity(
                id = 6L,
                arabicText = "اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ",
                transliteration = "Allahumma salli 'ala Muhammad",
                translationMs = "Ya Allah, limpahkanlah selawat ke atas Nabi Muhammad",
                translationEn = "O Allah, send blessings upon Muhammad",
                suggestedTarget = 100,
                referenceSource = "Sahih Muslim 408",
                isCustom = false,
                isFavorite = false,
                sortOrder = 6
            ),
            DhikrEntity(
                id = 7L,
                arabicText = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
                transliteration = "La hawla wala quwwata illa billah",
                translationMs = "Tiada daya dan tiada upaya melainkan dengan kekuatan Allah",
                translationEn = "There is no power nor strength except with Allah",
                suggestedTarget = 33,
                referenceSource = "Sahih al-Bukhari 4205",
                isCustom = false,
                isFavorite = false,
                sortOrder = 7
            ),
            DhikrEntity(
                id = 8L,
                arabicText = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                transliteration = "Subhanallahi wa bihamdihi",
                translationMs = "Maha Suci Allah dan segala puji bagi-Nya",
                translationEn = "Glory be to Allah and praise Him",
                suggestedTarget = 100,
                referenceSource = "Sahih al-Bukhari 6405",
                isCustom = false,
                isFavorite = false,
                sortOrder = 8
            )
        )

        val DEFAULT_GOALS: List<DailyGoalEntity> = listOf(
            DailyGoalEntity(id = 1L, dhikrId = 1L, title = "Subhanallah", targetCount = 100, sortOrder = 1),
            DailyGoalEntity(id = 2L, dhikrId = 2L, title = "Alhamdulillah", targetCount = 100, sortOrder = 2),
            DailyGoalEntity(id = 3L, dhikrId = 3L, title = "Allahu Akbar", targetCount = 100, sortOrder = 3),
            DailyGoalEntity(id = 4L, dhikrId = 5L, title = "Istighfar", targetCount = 100, sortOrder = 4)
        )

        private class SeedCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        seedIfEmpty(database.tasbihDao())
                    }
                }
            }
        }

        suspend fun seedIfEmpty(dao: TasbihDao) {
            if (dao.getUser() == null) {
                dao.upsertUser(UserEntity(id = 1L, displayName = "Muslim"))
            }
            if (dao.getAllDhikrOnce().isEmpty()) {
                dao.insertAllDhikr(DEFAULT_DHIKR_LIST)
            }
            if (dao.getAllGoalsOnce().isEmpty()) {
                dao.insertAllGoals(DEFAULT_GOALS)
            }
            if (dao.getSettings() == null) {
                dao.upsertSettings(
                    UserSettingsEntity(
                        id = 1L,
                        isDarkMode = false,
                        soundEnabled = true,
                        vibrationEnabled = true,
                        dailyTarget = 400,
                        reminderEnabled = false,
                        reminderHour = 6,
                        reminderMinute = 30,
                        language = "ms",
                        lastActiveDhikrId = 1L,
                        currentCounterValue = 0,
                        currentCounterTarget = 33
                    )
                )
            }
        }
    }
}
