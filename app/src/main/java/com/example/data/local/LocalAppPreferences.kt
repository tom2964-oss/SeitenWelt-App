package com.example.data.local

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BrowserTab
import com.example.data.model.HistoryEntry
import com.example.data.model.LottoDateUtils
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Types
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.seitenWeltDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "seitenwelt_local_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

data class StoredAppSettings(
    val autoCheckLottoWins: Boolean = true,
    val selectedLottoYear: Int = LottoDateUtils.currentYear()
)

data class StoredBrowserSession(
    val tabs: List<BrowserTab> = emptyList(),
    val activeTabId: String = "",
    val history: List<HistoryEntry> = emptyList()
)

data class StoredGoogleAccount(
    val isSignedIn: Boolean = false,
    val email: String = "",
    val displayName: String = ""
) {
    val label: String
        get() = displayName.takeIf { it.isNotBlank() } ?: email
}

class LocalAppPreferences(private val context: Context) {

    private val tabListAdapter: JsonAdapter<List<BrowserTab>>? by lazy {
        try {
            val type = Types.newParameterizedType(List::class.java, BrowserTab::class.java)
            LocalJson.moshi.adapter(type)
        } catch (t: Throwable) {
            Log.w(TAG, "Tab-Adapter konnte nicht initialisiert werden", t)
            null
        }
    }

    private val historyListAdapter: JsonAdapter<List<HistoryEntry>>? by lazy {
        try {
            val type = Types.newParameterizedType(List::class.java, HistoryEntry::class.java)
            LocalJson.moshi.adapter(type)
        } catch (t: Throwable) {
            Log.w(TAG, "Verlaufs-Adapter konnte nicht initialisiert werden", t)
            null
        }
    }

    val settingsFlow: Flow<StoredAppSettings> = context.seitenWeltDataStore.data
        .catch { err ->
            if (err is CancellationException) throw err
            Log.w(TAG, "DataStore-Einstellungen konnten nicht gelesen werden, nutze Standardwerte", err)
            emit(emptyPreferences())
        }
        .map { prefs ->
            try {
                val currentYear = LottoDateUtils.currentYear()
                val storedYear = prefs[KEY_SELECTED_LOTTO_YEAR]
                val recordedBaselineYear = prefs[KEY_SELECTED_LOTTO_BASELINE_YEAR]
                // Automatically reset selected year to current year when a new calendar year begins
                val effectiveYear = if (storedYear != null && recordedBaselineYear == currentYear) {
                    storedYear.coerceIn(2020, 2100)
                } else {
                    currentYear
                }
                StoredAppSettings(
                    autoCheckLottoWins = prefs[KEY_AUTO_CHECK_LOTTO_WINS] ?: true,
                    selectedLottoYear = effectiveYear
                )
            } catch (t: Throwable) {
                Log.w(TAG, "Fehler beim Verarbeiten der App-Einstellungen", t)
                StoredAppSettings()
            }
        }

    val googleAccountFlow: Flow<StoredGoogleAccount> = context.seitenWeltDataStore.data
        .catch { err ->
            if (err is CancellationException) throw err
            Log.w(TAG, "Google-Kontodaten konnten nicht gelesen werden", err)
            emit(emptyPreferences())
        }
        .map { prefs ->
            try {
                val signedIn = prefs[KEY_GOOGLE_SIGNED_IN] ?: false
                val email = prefs[KEY_GOOGLE_EMAIL].orEmpty()
                val name = prefs[KEY_GOOGLE_DISPLAY_NAME].orEmpty()
                StoredGoogleAccount(
                    isSignedIn = signedIn,
                    email = email,
                    displayName = name
                )
            } catch (t: Throwable) {
                Log.w(TAG, "Fehler beim Verarbeiten der Google-Kontodaten", t)
                StoredGoogleAccount()
            }
        }

    suspend fun loadBrowserSessionOnce(): StoredBrowserSession {
        return try {
            val prefs = context.seitenWeltDataStore.data
                .catch { err ->
                    if (err is CancellationException) throw err
                    Log.w(TAG, "DataStore-Browser-Sitzung nicht lesbar", err)
                    emit(emptyPreferences())
                }
                .first()
            val tabs = decodeTabs(prefs[KEY_BROWSER_TABS_JSON].orEmpty())
            val activeId = prefs[KEY_ACTIVE_TAB_ID].orEmpty()
            val history = decodeHistory(prefs[KEY_SESSION_HISTORY_JSON].orEmpty())
            StoredBrowserSession(tabs = tabs, activeTabId = activeId, history = history)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Browser-Sitzung konnte nicht geladen werden", t)
            StoredBrowserSession()
        }
    }

    suspend fun saveBrowserTabs(tabs: List<BrowserTab>, activeTabId: String) {
        try {
            val sanitized = tabs.map {
                it.copy(progress = 0, isLoading = false, errorMessage = null, loadNonce = 0L)
            }
            val json = tabListAdapter?.toJson(sanitized) ?: return
            context.seitenWeltDataStore.edit { prefs ->
                prefs[KEY_BROWSER_TABS_JSON] = json
                prefs[KEY_ACTIVE_TAB_ID] = activeTabId
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Browser-Tabs konnten nicht gespeichert werden", t)
        }
    }

    suspend fun saveSessionHistory(history: List<HistoryEntry>) {
        try {
            val json = historyListAdapter?.toJson(history.take(20)) ?: return
            context.seitenWeltDataStore.edit { prefs ->
                prefs[KEY_SESSION_HISTORY_JSON] = json
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Verlauf konnte nicht gespeichert werden", t)
        }
    }

    suspend fun setAutoCheckLottoWins(enabled: Boolean) {
        try {
            context.seitenWeltDataStore.edit { prefs ->
                prefs[KEY_AUTO_CHECK_LOTTO_WINS] = enabled
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Auto-Check-Einstellung konnte nicht gespeichert werden", t)
        }
    }

    suspend fun setSelectedLottoYear(year: Int) {
        val safeYear = year.coerceIn(2020, 2100)
        try {
            context.seitenWeltDataStore.edit { prefs ->
                prefs[KEY_SELECTED_LOTTO_YEAR] = safeYear
                prefs[KEY_SELECTED_LOTTO_BASELINE_YEAR] = LottoDateUtils.currentYear()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Ausgewähltes Lotto-Jahr konnte nicht gespeichert werden", t)
        }
    }

    suspend fun saveGoogleAccount(email: String, displayName: String) {
        try {
            context.seitenWeltDataStore.edit { prefs ->
                prefs[KEY_GOOGLE_SIGNED_IN] = true
                prefs[KEY_GOOGLE_EMAIL] = email.trim()
                prefs[KEY_GOOGLE_DISPLAY_NAME] = displayName.trim()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Google-Konto konnte nicht gespeichert werden", t)
        }
    }

    suspend fun clearGoogleAccount() {
        try {
            context.seitenWeltDataStore.edit { prefs ->
                prefs[KEY_GOOGLE_SIGNED_IN] = false
                prefs.remove(KEY_GOOGLE_EMAIL)
                prefs.remove(KEY_GOOGLE_DISPLAY_NAME)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Google-Konto konnte nicht entfernt werden", t)
        }
    }

    private fun decodeTabs(raw: String): List<BrowserTab> = try {
        if (raw.isBlank()) emptyList() else tabListAdapter?.fromJson(raw).orEmpty()
    } catch (_: Throwable) {
        emptyList()
    }

    private fun decodeHistory(raw: String): List<HistoryEntry> = try {
        if (raw.isBlank()) emptyList() else historyListAdapter?.fromJson(raw).orEmpty()
    } catch (_: Throwable) {
        emptyList()
    }

    companion object {
        private const val TAG = "LocalAppPrefs"
        private val KEY_BROWSER_TABS_JSON = stringPreferencesKey("browser_tabs_json")
        private val KEY_ACTIVE_TAB_ID = stringPreferencesKey("active_tab_id")
        private val KEY_SESSION_HISTORY_JSON = stringPreferencesKey("session_history_json")
        private val KEY_AUTO_CHECK_LOTTO_WINS = booleanPreferencesKey("auto_check_lotto_wins")
        private val KEY_SELECTED_LOTTO_YEAR = intPreferencesKey("selected_lotto_year")
        private val KEY_SELECTED_LOTTO_BASELINE_YEAR = intPreferencesKey("selected_lotto_baseline_year")
        private val KEY_GOOGLE_SIGNED_IN = booleanPreferencesKey("google_signed_in")
        private val KEY_GOOGLE_EMAIL = stringPreferencesKey("google_email")
        private val KEY_GOOGLE_DISPLAY_NAME = stringPreferencesKey("google_display_name")
    }
}
