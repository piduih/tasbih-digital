package com.example.data.backup

import com.example.data.local.DailyGoalEntity
import com.example.data.local.DailyStatEntity
import com.example.data.local.DhikrEntity
import com.example.data.local.DhikrSessionEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserSettingsEntity
import org.json.JSONArray
import org.json.JSONObject

data class TasbihBackupPayload(
    val user: UserEntity?,
    val settings: UserSettingsEntity?,
    val dhikrItems: List<DhikrEntity>,
    val sessions: List<DhikrSessionEntity>,
    val stats: List<DailyStatEntity>,
    val goals: List<DailyGoalEntity>
)

object BackupManager {

    private const val BACKUP_VERSION = 1

    fun serialize(payload: TasbihBackupPayload): String {
        val root = JSONObject()
        root.put("app", "Tasbih Digital")
        root.put("version", BACKUP_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        payload.user?.let { u ->
            root.put(
                "user",
                JSONObject().apply {
                    put("id", u.id)
                    put("displayName", u.displayName)
                    put("createdAt", u.createdAt)
                    put("updatedAt", u.updatedAt)
                }
            )
        }

        payload.settings?.let { s ->
            root.put(
                "settings",
                JSONObject().apply {
                    put("id", s.id)
                    put("isDarkMode", s.isDarkMode)
                    put("soundEnabled", s.soundEnabled)
                    put("vibrationEnabled", s.vibrationEnabled)
                    put("dailyTarget", s.dailyTarget)
                    put("reminderEnabled", s.reminderEnabled)
                    put("reminderHour", s.reminderHour)
                    put("reminderMinute", s.reminderMinute)
                    put("language", s.language)
                    put("lastActiveDhikrId", s.lastActiveDhikrId)
                    put("currentCounterValue", s.currentCounterValue)
                    put("currentCounterTarget", s.currentCounterTarget)
                    put("updatedAt", s.updatedAt)
                }
            )
        }

        root.put("dhikr", JSONArray().apply {
            payload.dhikrItems.forEach { d ->
                put(
                    JSONObject().apply {
                        put("id", d.id)
                        put("arabicText", d.arabicText)
                        put("transliteration", d.transliteration)
                        put("translationMs", d.translationMs)
                        put("translationEn", d.translationEn)
                        put("suggestedTarget", d.suggestedTarget)
                        put("referenceSource", d.referenceSource)
                        put("isCustom", d.isCustom)
                        put("isFavorite", d.isFavorite)
                        put("sortOrder", d.sortOrder)
                        put("createdAt", d.createdAt)
                        put("updatedAt", d.updatedAt)
                    }
                )
            }
        })

        root.put("sessions", JSONArray().apply {
            payload.sessions.forEach { ss ->
                put(
                    JSONObject().apply {
                        put("id", ss.id)
                        put("dhikrId", ss.dhikrId)
                        put("count", ss.count)
                        put("targetCount", ss.targetCount)
                        put("dateKey", ss.dateKey)
                        put("startedAt", ss.startedAt)
                        put("updatedAt", ss.updatedAt)
                        put("isCompleted", ss.isCompleted)
                    }
                )
            }
        })

        root.put("dailyStatistics", JSONArray().apply {
            payload.stats.forEach { st ->
                put(
                    JSONObject().apply {
                        put("dateKey", st.dateKey)
                        put("dhikrId", st.dhikrId)
                        put("totalCount", st.totalCount)
                        put("updatedAt", st.updatedAt)
                    }
                )
            }
        })

        root.put("dailyGoals", JSONArray().apply {
            payload.goals.forEach { g ->
                put(
                    JSONObject().apply {
                        put("id", g.id)
                        put("dhikrId", g.dhikrId)
                        put("title", g.title)
                        put("targetCount", g.targetCount)
                        put("isEnabled", g.isEnabled)
                        put("sortOrder", g.sortOrder)
                        put("createdAt", g.createdAt)
                    }
                )
            }
        })

        return root.toString(2)
    }

    fun deserialize(rawJson: String): TasbihBackupPayload {
        val root = JSONObject(rawJson)
        val appName = root.optString("app", "")
        require(appName == "Tasbih Digital" || root.has("dhikr")) {
            "Invalid Tasbih Digital backup file"
        }

        val user = root.optJSONObject("user")?.let { u ->
            UserEntity(
                id = u.optLong("id", 1L),
                displayName = u.optString("displayName", "Muslim"),
                createdAt = u.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = u.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val settings = root.optJSONObject("settings")?.let { s ->
            UserSettingsEntity(
                id = s.optLong("id", 1L),
                isDarkMode = s.optBoolean("isDarkMode", false),
                soundEnabled = s.optBoolean("soundEnabled", true),
                vibrationEnabled = s.optBoolean("vibrationEnabled", true),
                dailyTarget = s.optInt("dailyTarget", 400).coerceAtLeast(1),
                reminderEnabled = s.optBoolean("reminderEnabled", false),
                reminderHour = s.optInt("reminderHour", 6).coerceIn(0, 23),
                reminderMinute = s.optInt("reminderMinute", 30).coerceIn(0, 59),
                language = s.optString("language", "ms").let { if (it == "en") "en" else "ms" },
                lastActiveDhikrId = s.optLong("lastActiveDhikrId", 1L),
                currentCounterValue = s.optInt("currentCounterValue", 0).coerceAtLeast(0),
                currentCounterTarget = s.optInt("currentCounterTarget", 33).coerceAtLeast(1),
                updatedAt = s.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val dhikrItems = mutableListOf<DhikrEntity>()
        val dhikrArray = root.optJSONArray("dhikr") ?: JSONArray()
        for (i in 0 until dhikrArray.length()) {
            val d = dhikrArray.getJSONObject(i)
            val id = d.optLong("id", 0L)
            val arabic = d.optString("arabicText", "").trim()
            val translit = d.optString("transliteration", "").trim()
            if (arabic.isEmpty() && translit.isEmpty()) continue
            dhikrItems.add(
                DhikrEntity(
                    id = id,
                    arabicText = arabic,
                    transliteration = translit,
                    translationMs = d.optString("translationMs", ""),
                    translationEn = d.optString("translationEn", ""),
                    suggestedTarget = d.optInt("suggestedTarget", 33).coerceAtLeast(1),
                    referenceSource = d.optString("referenceSource", ""),
                    isCustom = d.optBoolean("isCustom", false),
                    isFavorite = d.optBoolean("isFavorite", false),
                    sortOrder = d.optInt("sortOrder", i),
                    createdAt = d.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = d.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }
        require(dhikrItems.isNotEmpty()) { "Backup contains no dhikr entries" }
        val validDhikrIds = dhikrItems.map { it.id }.toSet()

        val sessions = mutableListOf<DhikrSessionEntity>()
        val sessionArray = root.optJSONArray("sessions") ?: JSONArray()
        for (i in 0 until sessionArray.length()) {
            val ss = sessionArray.getJSONObject(i)
            val dhikrId = ss.optLong("dhikrId", -1L)
            if (dhikrId !in validDhikrIds) continue
            sessions.add(
                DhikrSessionEntity(
                    id = ss.optLong("id", 0L),
                    dhikrId = dhikrId,
                    count = ss.optInt("count", 0).coerceAtLeast(0),
                    targetCount = ss.optInt("targetCount", 33).coerceAtLeast(1),
                    dateKey = ss.optString("dateKey", ""),
                    startedAt = ss.optLong("startedAt", System.currentTimeMillis()),
                    updatedAt = ss.optLong("updatedAt", System.currentTimeMillis()),
                    isCompleted = ss.optBoolean("isCompleted", false)
                )
            )
        }

        val stats = mutableListOf<DailyStatEntity>()
        val statsArray = root.optJSONArray("dailyStatistics") ?: JSONArray()
        for (i in 0 until statsArray.length()) {
            val st = statsArray.getJSONObject(i)
            val dhikrId = st.optLong("dhikrId", -1L)
            val dateKey = st.optString("dateKey", "")
            if (dhikrId !in validDhikrIds || dateKey.isBlank()) continue
            stats.add(
                DailyStatEntity(
                    dateKey = dateKey,
                    dhikrId = dhikrId,
                    totalCount = st.optInt("totalCount", 0).coerceAtLeast(0),
                    updatedAt = st.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }

        val goals = mutableListOf<DailyGoalEntity>()
        val goalsArray = root.optJSONArray("dailyGoals") ?: JSONArray()
        for (i in 0 until goalsArray.length()) {
            val g = goalsArray.getJSONObject(i)
            val dhikrId = g.optLong("dhikrId", -1L)
            if (dhikrId !in validDhikrIds) continue
            goals.add(
                DailyGoalEntity(
                    id = g.optLong("id", 0L),
                    dhikrId = dhikrId,
                    title = g.optString("title", "Dhikr"),
                    targetCount = g.optInt("targetCount", 33).coerceAtLeast(1),
                    isEnabled = g.optBoolean("isEnabled", true),
                    sortOrder = g.optInt("sortOrder", i),
                    createdAt = g.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        return TasbihBackupPayload(
            user = user,
            settings = settings,
            dhikrItems = dhikrItems,
            sessions = sessions,
            stats = stats,
            goals = goals
        )
    }
}
