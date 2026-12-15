package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.engine.GameMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.Calendar

private val Context.lumaLoopDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lumaloop_progress"
)

data class PlayerProgress(
    val connectLevel: Int = 1,
    val breakLevel: Int = 1,
    val activeMode: GameMode = GameMode.CONNECT,
    val themeId: String = "neon",
    val unlockedSilhouettes: Set<String> = emptySet(),
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val totalSolved: Int = 0,
    val dailyStreak: Int = 0,
    val lastDailyCompletedDate: Int = 0
) {
    fun currentLevelFor(mode: GameMode): Int = when (mode) {
        GameMode.CONNECT -> connectLevel
        GameMode.BREAK -> breakLevel
    }
}

object DailyDateUtil {
    fun todayDateKey(): Int {
        val cal = Calendar.getInstance()
        return toDateKey(cal)
    }

    fun yesterdayDateKey(): Int {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return toDateKey(cal)
    }

    private fun toDateKey(cal: Calendar): Int {
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return year * 10000 + month * 100 + day
    }
}

class ProgressRepository(private val context: Context) {

    private object Keys {
        val CONNECT_LEVEL = intPreferencesKey("connect_level")
        val BREAK_LEVEL = intPreferencesKey("break_level")
        val ACTIVE_MODE = stringPreferencesKey("active_mode")
        val THEME_ID = stringPreferencesKey("theme_id")
        val UNLOCKED_SILHOUETTES = stringSetPreferencesKey("unlocked_silhouettes")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val TOTAL_SOLVED = intPreferencesKey("total_solved")
        val DAILY_STREAK = intPreferencesKey("daily_streak")
        val LAST_DAILY_DATE = intPreferencesKey("last_daily_date")
    }

    val progressFlow: Flow<PlayerProgress> = context.lumaLoopDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            PlayerProgress(
                connectLevel = (prefs[Keys.CONNECT_LEVEL] ?: 1).coerceAtLeast(1),
                breakLevel = (prefs[Keys.BREAK_LEVEL] ?: 1).coerceAtLeast(1),
                activeMode = GameMode.fromKey(prefs[Keys.ACTIVE_MODE]),
                themeId = prefs[Keys.THEME_ID] ?: "neon",
                unlockedSilhouettes = prefs[Keys.UNLOCKED_SILHOUETTES] ?: emptySet(),
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                totalSolved = (prefs[Keys.TOTAL_SOLVED] ?: 0).coerceAtLeast(0),
                dailyStreak = (prefs[Keys.DAILY_STREAK] ?: 0).coerceAtLeast(0),
                lastDailyCompletedDate = prefs[Keys.LAST_DAILY_DATE] ?: 0
            )
        }

    suspend fun saveLevel(mode: GameMode, level: Int) {
        val safeLevel = level.coerceAtLeast(1)
        context.lumaLoopDataStore.edit { prefs ->
            when (mode) {
                GameMode.CONNECT -> prefs[Keys.CONNECT_LEVEL] = safeLevel
                GameMode.BREAK -> prefs[Keys.BREAK_LEVEL] = safeLevel
            }
        }
    }

    suspend fun saveMode(mode: GameMode) {
        context.lumaLoopDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_MODE] = mode.key
        }
    }

    suspend fun saveTheme(themeId: String) {
        context.lumaLoopDataStore.edit { prefs ->
            prefs[Keys.THEME_ID] = themeId
        }
    }

    suspend fun unlockSilhouette(silhouetteId: String) {
        context.lumaLoopDataStore.edit { prefs ->
            val current = prefs[Keys.UNLOCKED_SILHOUETTES] ?: emptySet()
            prefs[Keys.UNLOCKED_SILHOUETTES] = current + silhouetteId
        }
    }

    suspend fun incrementTotalSolved() {
        context.lumaLoopDataStore.edit { prefs ->
            prefs[Keys.TOTAL_SOLVED] = (prefs[Keys.TOTAL_SOLVED] ?: 0) + 1
        }
    }

    suspend fun recordDailyCompleted(todayKey: Int, yesterdayKey: Int): Int {
        var updatedStreak = 1
        context.lumaLoopDataStore.edit { prefs ->
            val lastDate = prefs[Keys.LAST_DAILY_DATE] ?: 0
            val currentStreak = prefs[Keys.DAILY_STREAK] ?: 0
            updatedStreak = when (lastDate) {
                todayKey -> currentStreak.coerceAtLeast(1)
                yesterdayKey -> currentStreak + 1
                else -> 1
            }
            prefs[Keys.DAILY_STREAK] = updatedStreak
            prefs[Keys.LAST_DAILY_DATE] = todayKey
        }
        return updatedStreak
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.lumaLoopDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.lumaLoopDataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun resetProgress() {
        context.lumaLoopDataStore.edit { prefs ->
            prefs[Keys.CONNECT_LEVEL] = 1
            prefs[Keys.BREAK_LEVEL] = 1
            prefs[Keys.ACTIVE_MODE] = GameMode.CONNECT.key
            prefs[Keys.UNLOCKED_SILHOUETTES] = emptySet()
            prefs[Keys.TOTAL_SOLVED] = 0
            prefs[Keys.DAILY_STREAK] = 0
            prefs[Keys.LAST_DAILY_DATE] = 0
        }
    }
}
