package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettings
import com.example.model.ScanCategory
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

interface AppPreferences {
    val onboardingCompleted: Flow<Boolean>
    val settings: Flow<AppSettings>
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun updateThemeMode(mode: ThemeMode)
    suspend fun setAutoSaveScans(enabled: Boolean)
    suspend fun setHighAccuracyMode(enabled: Boolean)
    suspend fun setDefaultCategory(category: ScanCategory?)
    suspend fun setPushNotifications(enabled: Boolean)
    suspend fun setWeeklyInsightSummary(enabled: Boolean)
    suspend fun clearCache()
}

private val Context.multiScanDataStore: DataStore<Preferences> by preferencesDataStore(name = "multiscan_prefs")

class PreferencesRepository(private val context: Context) : AppPreferences {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_SAVE_SCANS = booleanPreferencesKey("auto_save_scans")
        val HIGH_ACCURACY_MODE = booleanPreferencesKey("high_accuracy_mode")
        val DEFAULT_CATEGORY = stringPreferencesKey("default_category")
        val PUSH_NOTIFICATIONS = booleanPreferencesKey("push_notifications")
        val WEEKLY_INSIGHT_SUMMARY = booleanPreferencesKey("weekly_insight_summary")
        val CACHE_SIZE_MB = doublePreferencesKey("cache_size_mb")
        val ROOM_HISTORY_SEEDED = booleanPreferencesKey("room_history_seeded")
    }

    override val onboardingCompleted: Flow<Boolean> = context.multiScanDataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_COMPLETED] ?: false
    }

    override val settings: Flow<AppSettings> = context.multiScanDataStore.data.map { prefs ->
        val mode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.DARK
        val category = prefs[Keys.DEFAULT_CATEGORY]?.takeIf { it.isNotBlank() }?.let {
            runCatching { ScanCategory.valueOf(it) }.getOrNull()
        }
        AppSettings(
            themeMode = mode,
            autoSaveScans = prefs[Keys.AUTO_SAVE_SCANS] ?: true,
            highAccuracyMode = prefs[Keys.HIGH_ACCURACY_MODE] ?: true,
            defaultCategory = category,
            pushNotifications = prefs[Keys.PUSH_NOTIFICATIONS] ?: true,
            weeklyInsightSummary = prefs[Keys.WEEKLY_INSIGHT_SUMMARY] ?: true,
            cacheSizeMb = prefs[Keys.CACHE_SIZE_MB] ?: 12.4
        )
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.multiScanDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    override suspend fun updateThemeMode(mode: ThemeMode) {
        context.multiScanDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setAutoSaveScans(enabled: Boolean) {
        context.multiScanDataStore.edit { it[Keys.AUTO_SAVE_SCANS] = enabled }
    }

    override suspend fun setHighAccuracyMode(enabled: Boolean) {
        context.multiScanDataStore.edit { it[Keys.HIGH_ACCURACY_MODE] = enabled }
    }

    override suspend fun setDefaultCategory(category: ScanCategory?) {
        context.multiScanDataStore.edit { it[Keys.DEFAULT_CATEGORY] = category?.name.orEmpty() }
    }

    override suspend fun setPushNotifications(enabled: Boolean) {
        context.multiScanDataStore.edit { it[Keys.PUSH_NOTIFICATIONS] = enabled }
    }

    override suspend fun setWeeklyInsightSummary(enabled: Boolean) {
        context.multiScanDataStore.edit { it[Keys.WEEKLY_INSIGHT_SUMMARY] = enabled }
    }

    override suspend fun clearCache() {
        context.multiScanDataStore.edit { it[Keys.CACHE_SIZE_MB] = 0.0 }
    }

    suspend fun isRoomHistorySeeded(): Boolean {
        return context.multiScanDataStore.data.first()[Keys.ROOM_HISTORY_SEEDED] ?: false
    }

    suspend fun markRoomHistorySeeded(seeded: Boolean = true) {
        context.multiScanDataStore.edit { it[Keys.ROOM_HISTORY_SEEDED] = seeded }
    }
}
