package com.spacedrep.app.domain.model

enum class ThemePreset(
    val displayName: String,
    val description: String
) {
    PRODUCTIVE("Productive", "Calm indigo & sky tones for deep study"),
    MINIMAL("Minimal", "Clean neutral monochrome surfaces"),
    MATRIX("Matrix", "Dark surfaces with crisp digital-green accents"),
    AMOLED("AMOLED", "True-black backgrounds for OLED displays"),
    OCEAN("Ocean", "Deep coastal blue and turquoise"),
    FOREST("Forest", "Muted natural greens and calm surfaces"),
    SUNSET("Sunset", "Warm amber, sunset orange, and muted rose"),
    MATERIAL_YOU("Material You", "Adaptive Android system wallpaper palette");

    companion object {
        fun fromName(value: String?): ThemePreset = entries.find { it.name == value } ?: PRODUCTIVE
    }
}

enum class AccentColorOption(
    val displayName: String,
    val lightHex: Long?,
    val darkHex: Long?
) {
    PRESET_DEFAULT("Preset Default", null, null),
    INDIGO("Indigo", 0xFF4F46E5, 0xFF818CF8),
    TEAL("Teal", 0xFF0D9488, 0xFF2DD4BF),
    EMERALD("Emerald", 0xFF059669, 0xFF34D399),
    BLUE("Azure", 0xFF0284C7, 0xFF38BDF8),
    AMBER("Amber", 0xFFD97706, 0xFFFBBF24),
    ROSE("Rose", 0xFFE11D48, 0xFFFB7185),
    VIOLET("Violet", 0xFF7C3AED, 0xFFA78BFA);

    companion object {
        fun fromName(value: String?): AccentColorOption = entries.find { it.name == value } ?: PRESET_DEFAULT
    }
}

enum class FontSizeOption(val label: String, val multiplier: Float) {
    SMALL("Small", 0.90f),
    DEFAULT("Default", 1.00f),
    LARGE("Large", 1.12f),
    EXTRA_LARGE("Extra Large", 1.24f);

    companion object {
        fun fromName(value: String?): FontSizeOption = entries.find { it.name == value } ?: DEFAULT
    }
}

enum class LayoutDensity(val label: String, val description: String) {
    COMFORTABLE("Comfortable", "Generous spacing for relaxed scanning"),
    COMPACT("Compact", "Higher information density per screen");

    companion object {
        fun fromName(value: String?): LayoutDensity = entries.find { it.name == value } ?: COMFORTABLE
    }
}

data class AppearanceSettings(
    val themePreset: ThemePreset = ThemePreset.PRODUCTIVE,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentOption: AccentColorOption = AccentColorOption.PRESET_DEFAULT,
    val dynamicColorEnabled: Boolean = false,
    val fontSizeOption: FontSizeOption = FontSizeOption.DEFAULT,
    val layoutDensity: LayoutDensity = LayoutDensity.COMFORTABLE,
    val reducedAnimations: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true
)
