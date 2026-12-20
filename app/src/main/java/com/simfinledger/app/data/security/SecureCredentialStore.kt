package com.simfinledger.app.data.security

import android.content.Context
import android.content.SharedPreferences
import com.simfinledger.app.data.remote.SimpleFinUrlParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

data class SyncSettings(
    val isConnected: Boolean = false,
    val isDemoMode: Boolean = false,
    val connectedHost: String? = null,
    val lastSyncEpochMillis: Long? = null,
    val syncWindowDays: Int = DEFAULT_SYNC_WINDOW_DAYS,
    val includePending: Boolean = true,
    val dailyRefreshCount: Int = 0
) {
    companion object {
        const val DEFAULT_SYNC_WINDOW_DAYS = 30
        const val MAX_RECOMMENDED_DAILY_REFRESHES = 24
    }
}

class SecureCredentialStore(
    context: Context,
    private val cryptoManager: CryptoManager = CryptoManager()
) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<SyncSettings> = _settings.asStateFlow()

    fun getAccessUrl(): String? {
        val encrypted = prefs.getString(KEY_ENCRYPTED_ACCESS_URL, null) ?: return null
        return runCatching { cryptoManager.decrypt(encrypted) }.getOrNull()
    }

    fun saveAccessUrl(accessUrl: String) {
        val encrypted = cryptoManager.encrypt(accessUrl.trim())
        val host = SimpleFinUrlParser.parseAccessUrl(accessUrl, allowHttpForTesting = true)
            .getOrNull()?.displayHost
        prefs.edit()
            .putString(KEY_ENCRYPTED_ACCESS_URL, encrypted)
            .putString(KEY_CONNECTED_HOST, host)
            .putBoolean(KEY_IS_DEMO_MODE, false)
            .apply()
        _settings.value = loadSettings()
    }

    fun clearAccessUrlOnly() {
        prefs.edit()
            .remove(KEY_ENCRYPTED_ACCESS_URL)
            .remove(KEY_CONNECTED_HOST)
            .apply()
        _settings.value = loadSettings()
    }

    fun setDemoMode(enabled: Boolean) {
        val editor = prefs.edit().putBoolean(KEY_IS_DEMO_MODE, enabled)
        if (enabled) {
            editor.remove(KEY_ENCRYPTED_ACCESS_URL)
            editor.remove(KEY_CONNECTED_HOST)
        }
        editor.apply()
        _settings.value = loadSettings()
    }

    fun setSyncWindowDays(days: Int) {
        val clamped = days.coerceIn(1, 90)
        prefs.edit().putInt(KEY_SYNC_WINDOW_DAYS, clamped).apply()
        _settings.value = loadSettings()
    }

    fun setIncludePending(include: Boolean) {
        prefs.edit().putBoolean(KEY_INCLUDE_PENDING, include).apply()
        _settings.value = loadSettings()
    }

    fun recordRefreshNow(
        todayIsoDate: String = LocalDate.now().toString(),
        nowEpochMillis: Long = System.currentTimeMillis(),
        countAgainstQuota: Boolean = true
    ) {
        val editor = prefs.edit().putLong(KEY_LAST_SYNC_EPOCH_MILLIS, nowEpochMillis)
        if (countAgainstQuota) {
            val savedDate = prefs.getString(KEY_DAILY_REFRESH_DATE, null)
            val nextCount = if (savedDate == todayIsoDate) {
                prefs.getInt(KEY_DAILY_REFRESH_COUNT, 0) + 1
            } else {
                1
            }
            editor
                .putString(KEY_DAILY_REFRESH_DATE, todayIsoDate)
                .putInt(KEY_DAILY_REFRESH_COUNT, nextCount)
        }
        editor.apply()
        _settings.value = loadSettings()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        _settings.value = loadSettings()
    }

    private fun loadSettings(): SyncSettings {
        val hasAccessUrl = prefs.contains(KEY_ENCRYPTED_ACCESS_URL)
        val isDemo = prefs.getBoolean(KEY_IS_DEMO_MODE, false)
        val today = LocalDate.now().toString()
        val savedDate = prefs.getString(KEY_DAILY_REFRESH_DATE, null)
        val dailyCount = if (savedDate == today) prefs.getInt(KEY_DAILY_REFRESH_COUNT, 0) else 0
        val lastSync = if (prefs.contains(KEY_LAST_SYNC_EPOCH_MILLIS)) {
            prefs.getLong(KEY_LAST_SYNC_EPOCH_MILLIS, 0L).takeIf { it > 0L }
        } else {
            null
        }
        return SyncSettings(
            isConnected = hasAccessUrl || isDemo,
            isDemoMode = isDemo,
            connectedHost = prefs.getString(KEY_CONNECTED_HOST, null),
            lastSyncEpochMillis = lastSync,
            syncWindowDays = prefs.getInt(KEY_SYNC_WINDOW_DAYS, SyncSettings.DEFAULT_SYNC_WINDOW_DAYS)
                .coerceIn(1, 90),
            includePending = prefs.getBoolean(KEY_INCLUDE_PENDING, true),
            dailyRefreshCount = dailyCount
        )
    }

    companion object {
        private const val PREFS_NAME = "simfin_ledger_prefs"
        private const val KEY_ENCRYPTED_ACCESS_URL = "encrypted_access_url"
        private const val KEY_CONNECTED_HOST = "connected_host"
        private const val KEY_LAST_SYNC_EPOCH_MILLIS = "last_sync_epoch_millis"
        private const val KEY_SYNC_WINDOW_DAYS = "sync_window_days"
        private const val KEY_INCLUDE_PENDING = "include_pending"
        private const val KEY_IS_DEMO_MODE = "is_demo_mode"
        private const val KEY_DAILY_REFRESH_DATE = "daily_refresh_date"
        private const val KEY_DAILY_REFRESH_COUNT = "daily_refresh_count"
    }
}
