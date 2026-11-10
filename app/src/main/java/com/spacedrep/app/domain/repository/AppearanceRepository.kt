package com.spacedrep.app.domain.repository

import com.spacedrep.app.domain.model.AccentColorOption
import com.spacedrep.app.domain.model.AppearanceSettings
import com.spacedrep.app.domain.model.FontSizeOption
import com.spacedrep.app.domain.model.LayoutDensity
import com.spacedrep.app.domain.model.ThemeMode
import com.spacedrep.app.domain.model.ThemePreset
import kotlinx.coroutines.flow.Flow

interface AppearanceRepository {
    val appearanceFlow: Flow<AppearanceSettings>
    suspend fun updatePreset(preset: ThemePreset)
    suspend fun updateThemeMode(mode: ThemeMode)
    suspend fun updateAccent(accent: AccentColorOption)
    suspend fun updateDynamicColor(enabled: Boolean)
    suspend fun updateFontSize(option: FontSizeOption)
    suspend fun updateLayoutDensity(density: LayoutDensity)
    suspend fun updateReducedAnimations(enabled: Boolean)
    suspend fun updateHapticFeedback(enabled: Boolean)
    suspend fun restoreDefaults()
}
