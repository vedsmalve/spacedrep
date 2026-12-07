package com.spacedrep.app.service.update

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.updateDataStore: DataStore<Preferences> by preferencesDataStore(name = "spacedrep_update_prefs")

class UpdatePreferencesRepository(private val context: Context) {

    private object Keys {
        val AUTO_CHECK_ENABLED = booleanPreferencesKey("auto_check_enabled")
        val AUTO_DOWNLOAD_ENABLED = booleanPreferencesKey("auto_download_enabled")
        val WIFI_ONLY_DOWNLOAD = booleanPreferencesKey("wifi_only_download")
        val LAST_CHECK_TIMESTAMP = longPreferencesKey("last_check_timestamp")
        val CACHED_RELEASE_JSON = stringPreferencesKey("cached_release_json")
        val DISMISSED_VERSION_CODE = intPreferencesKey("dismissed_version_code")
    }

    val preferencesFlow: Flow<UpdatePreferences> = context.updateDataStore.data.map { prefs ->
        UpdatePreferences(
            autoCheckEnabled = prefs[Keys.AUTO_CHECK_ENABLED] ?: true,
            autoDownloadEnabled = prefs[Keys.AUTO_DOWNLOAD_ENABLED] ?: false,
            wifiOnlyDownload = prefs[Keys.WIFI_ONLY_DOWNLOAD] ?: true,
            lastCheckTimestamp = prefs[Keys.LAST_CHECK_TIMESTAMP] ?: 0L,
            cachedReleaseJson = prefs[Keys.CACHED_RELEASE_JSON],
            dismissedVersionCode = prefs[Keys.DISMISSED_VERSION_CODE] ?: 0
        )
    }

    suspend fun getPreferences(): UpdatePreferences = preferencesFlow.first()

    suspend fun setAutoCheckEnabled(enabled: Boolean) {
        context.updateDataStore.edit { it[Keys.AUTO_CHECK_ENABLED] = enabled }
    }

    suspend fun setAutoDownloadEnabled(enabled: Boolean) {
        context.updateDataStore.edit { it[Keys.AUTO_DOWNLOAD_ENABLED] = enabled }
    }

    suspend fun setWifiOnlyDownload(wifiOnly: Boolean) {
        context.updateDataStore.edit { it[Keys.WIFI_ONLY_DOWNLOAD] = wifiOnly }
    }

    suspend fun recordCheckResult(timestamp: Long, releaseJson: String?) {
        context.updateDataStore.edit { prefs ->
            prefs[Keys.LAST_CHECK_TIMESTAMP] = timestamp
            if (releaseJson != null) {
                prefs[Keys.CACHED_RELEASE_JSON] = releaseJson
            }
        }
    }

    suspend fun setDismissedVersionCode(versionCode: Int) {
        context.updateDataStore.edit { it[Keys.DISMISSED_VERSION_CODE] = versionCode }
    }
}
