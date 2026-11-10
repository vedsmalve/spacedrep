package com.spacedrep.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.spacedrep.app.domain.model.AccentColorOption
import com.spacedrep.app.domain.model.AppearanceSettings
import com.spacedrep.app.domain.model.FontSizeOption
import com.spacedrep.app.domain.model.LayoutDensity
import com.spacedrep.app.domain.model.ThemeMode
import com.spacedrep.app.domain.model.ThemePreset
import com.spacedrep.app.domain.repository.AppearanceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appearanceDataStore: DataStore<Preferences> by preferencesDataStore(name = "spacedrep_appearance")

class AppearancePreferencesRepository(private val context: Context) : AppearanceRepository {

    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_OPTION = stringPreferencesKey("accent_option")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val FONT_SIZE = stringPreferencesKey("font_size")
        val LAYOUT_DENSITY = stringPreferencesKey("layout_density")
        val REDUCED_ANIMATIONS = booleanPreferencesKey("reduced_animations")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
    }

    override val appearanceFlow: Flow<AppearanceSettings> = context.appearanceDataStore.data.map { prefs ->
        AppearanceSettings(
            themePreset = ThemePreset.fromName(prefs[Keys.THEME_PRESET]),
            themeMode = ThemeMode.fromString(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name),
            accentOption = AccentColorOption.fromName(prefs[Keys.ACCENT_OPTION]),
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: false,
            fontSizeOption = FontSizeOption.fromName(prefs[Keys.FONT_SIZE]),
            layoutDensity = LayoutDensity.fromName(prefs[Keys.LAYOUT_DENSITY]),
            reducedAnimations = prefs[Keys.REDUCED_ANIMATIONS] ?: false,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true
        )
    }

    override suspend fun updatePreset(preset: ThemePreset) {
        context.appearanceDataStore.edit { prefs ->
            prefs[Keys.THEME_PRESET] = preset.name
            if (preset == ThemePreset.MATERIAL_YOU) {
                prefs[Keys.DYNAMIC_COLOR] = true
            }
        }
    }

    override suspend fun updateThemeMode(mode: ThemeMode) {
        context.appearanceDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun updateAccent(accent: AccentColorOption) {
        context.appearanceDataStore.edit { it[Keys.ACCENT_OPTION] = accent.name }
    }

    override suspend fun updateDynamicColor(enabled: Boolean) {
        context.appearanceDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR] = enabled
            if (enabled) {
                prefs[Keys.THEME_PRESET] = ThemePreset.MATERIAL_YOU.name
            } else if (prefs[Keys.THEME_PRESET] == ThemePreset.MATERIAL_YOU.name) {
                prefs[Keys.THEME_PRESET] = ThemePreset.PRODUCTIVE.name
            }
        }
    }

    override suspend fun updateFontSize(option: FontSizeOption) {
        context.appearanceDataStore.edit { it[Keys.FONT_SIZE] = option.name }
    }

    override suspend fun updateLayoutDensity(density: LayoutDensity) {
        context.appearanceDataStore.edit { it[Keys.LAYOUT_DENSITY] = density.name }
    }

    override suspend fun updateReducedAnimations(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.REDUCED_ANIMATIONS] = enabled }
    }

    override suspend fun updateHapticFeedback(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    override suspend fun restoreDefaults() {
        context.appearanceDataStore.edit { it.clear() }
    }
}
