package com.spacedrep.app.data.preferences

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.spacedrep.app.core.localization.SupportedLanguages
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.languageDataStore: DataStore<Preferences> by preferencesDataStore(name = "spacedrep_language")

data class LanguagePreferences(
    val selectedLanguageTag: String = "en",
    val hasCompletedLanguageSelection: Boolean = false
)

interface LanguageRepository {
    val preferencesFlow: Flow<LanguagePreferences>
    suspend fun getPreferences(): LanguagePreferences
    suspend fun selectLanguage(tag: String, applyToAppCompat: Boolean = true)
    suspend fun markLanguageSelectionCompletedIfExistingUser(isExistingUser: Boolean, fallbackTag: String = "en")
}

class LanguagePreferencesRepository(
    private val context: Context
) : LanguageRepository {

    private object Keys {
        val SELECTED_TAG = stringPreferencesKey("selected_language_tag")
        val HAS_COMPLETED_SELECTION = booleanPreferencesKey("has_completed_language_selection")
    }

    override val preferencesFlow: Flow<LanguagePreferences> = context.languageDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            val rawTag = prefs[Keys.SELECTED_TAG]
            LanguagePreferences(
                selectedLanguageTag = SupportedLanguages.normalizeTag(rawTag),
                hasCompletedLanguageSelection = prefs[Keys.HAS_COMPLETED_SELECTION] ?: false
            )
        }

    override suspend fun getPreferences(): LanguagePreferences = preferencesFlow.first()

    override suspend fun selectLanguage(tag: String, applyToAppCompat: Boolean) {
        val normalized = SupportedLanguages.normalizeTag(tag)
        context.languageDataStore.edit { prefs ->
            prefs[Keys.SELECTED_TAG] = normalized
            prefs[Keys.HAS_COMPLETED_SELECTION] = true
        }
        if (applyToAppCompat) {
            applyAppLocale(normalized)
        }
    }

    override suspend fun markLanguageSelectionCompletedIfExistingUser(
        isExistingUser: Boolean,
        fallbackTag: String
    ) {
        val current = context.languageDataStore.data.first()
        if (current[Keys.HAS_COMPLETED_SELECTION] != null) return
        if (!isExistingUser) return

        val appLocales = AppCompatDelegate.getApplicationLocales()
        val preservedTag = if (!appLocales.isEmpty) {
            SupportedLanguages.normalizeTag(appLocales.toLanguageTags().substringBefore(','))
        } else {
            SupportedLanguages.normalizeTag(fallbackTag)
        }

        context.languageDataStore.edit { prefs ->
            prefs[Keys.SELECTED_TAG] = preservedTag
            prefs[Keys.HAS_COMPLETED_SELECTION] = true
        }
    }

    companion object {
        fun applyAppLocale(tag: String) {
            val normalized = SupportedLanguages.normalizeTag(tag)
            val locales = LocaleListCompat.forLanguageTags(normalized)
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }
}
