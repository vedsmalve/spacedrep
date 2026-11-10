package com.spacedrep.app.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spacedrep.app.domain.model.AccentColorOption
import com.spacedrep.app.domain.model.AppearanceSettings
import com.spacedrep.app.domain.model.LayoutDensity
import com.spacedrep.app.domain.model.ThemePreset

@Immutable
data class SpacedRepPalette(
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color
)

@Immutable
data class SpacedRepDesignTokens(
    val isDark: Boolean,
    val preset: ThemePreset,
    val palette: SpacedRepPalette,
    val dueColor: Color,
    val overdueColor: Color,
    val upcomingColor: Color,
    val completedColor: Color,
    val selectedBackground: Color,
    val selectedBorder: Color,
    val heatmapColors: List<Color>, // Exactly 5 levels: 0..4
    val screenHorizontalPadding: Dp,
    val cardPadding: Dp,
    val sectionSpacing: Dp,
    val itemSpacing: Dp,
    val cardCornerRadius: Dp,
    val chipCornerRadius: Dp,
    val cardElevation: Dp,
    val reducedAnimations: Boolean,
    val animationDurationMs: Int,
    val hapticFeedbackEnabled: Boolean
)

val LocalSpacedRepTokens = staticCompositionLocalOf {
    buildDesignTokens(
        settings = AppearanceSettings(),
        isDark = false,
        dynamicScheme = null
    )
}

fun contrastOnColor(background: Color): Color {
    return if (background.luminance() > 0.45f) Color(0xFF09090B) else Color(0xFFFFFFFF)
}

fun resolvePresetPalette(
    preset: ThemePreset,
    isDark: Boolean,
    accentOverride: AccentColorOption,
    dynamicScheme: ColorScheme?
): SpacedRepPalette {
    val base = if (dynamicScheme != null) {
        SpacedRepPalette(
            primary = dynamicScheme.primary,
            onPrimary = dynamicScheme.onPrimary,
            secondary = dynamicScheme.secondary,
            background = dynamicScheme.background,
            surface = dynamicScheme.surface,
            surfaceVariant = dynamicScheme.surfaceVariant,
            border = dynamicScheme.outlineVariant,
            textPrimary = dynamicScheme.onBackground,
            textSecondary = dynamicScheme.onSurfaceVariant
        )
    } else {
        when (preset) {
            ThemePreset.MINIMAL -> if (isDark) {
                SpacedRepPalette(
                    primary = Color(0xFFE4E4E7),
                    onPrimary = Color(0xFF09090B),
                    secondary = Color(0xFFA1A1AA),
                    background = Color(0xFF09090B),
                    surface = Color(0xFF141417),
                    surfaceVariant = Color(0xFF222227),
                    border = Color(0xFF2E2E35),
                    textPrimary = Color(0xFFFAFAFA),
                    textSecondary = Color(0xFFA1A1AA)
                )
            } else {
                SpacedRepPalette(
                    primary = Color(0xFF18181B),
                    onPrimary = Color(0xFFFFFFFF),
                    secondary = Color(0xFF52525B),
                    background = Color(0xFFF7F7F8),
                    surface = Color(0xFFFFFFFF),
                    surfaceVariant = Color(0xFFEEEEF0),
                    border = Color(0xFFE4E4E7),
                    textPrimary = Color(0xFF09090B),
                    textSecondary = Color(0xFF52525B)
                )
            }

            ThemePreset.MATRIX -> if (isDark) {
                SpacedRepPalette(
                    primary = Color(0xFF00E676),
                    onPrimary = Color(0xFF04210F),
                    secondary = Color(0xFF10B981),
                    background = Color(0xFF050806),
                    surface = Color(0xFF0B120E),
                    surfaceVariant = Color(0xFF132219),
                    border = Color(0xFF1E3F2C),
                    textPrimary = Color(0xFFE6FAED),
                    textSecondary = Color(0xFF7FD9A8)
                )
            } else {
                SpacedRepPalette(
                    primary = Color(0xFF047857),
                    onPrimary = Color(0xFFFFFFFF),
                    secondary = Color(0xFF059669),
                    background = Color(0xFFF2FBF5),
                    surface = Color(0xFFFFFFFF),
                    surfaceVariant = Color(0xFFE1F5E8),
                    border = Color(0xFFB7E4C7),
                    textPrimary = Color(0xFF052E16),
                    textSecondary = Color(0xFF166534)
                )
            }

            ThemePreset.PRODUCTIVE, ThemePreset.MATERIAL_YOU -> if (isDark) {
                SpacedRepPalette(
                    primary = Color(0xFF6366F1),
                    onPrimary = Color(0xFFFFFFFF),
                    secondary = Color(0xFF38BDF8),
                    background = Color(0xFF090D16),
                    surface = Color(0xFF111827),
                    surfaceVariant = Color(0xFF1E293B),
                    border = Color(0xFF334155),
                    textPrimary = Color(0xFFF8FAFC),
                    textSecondary = Color(0xFF94A3B8)
                )
            } else {
                SpacedRepPalette(
                    primary = Color(0xFF4F46E5),
                    onPrimary = Color(0xFFFFFFFF),
                    secondary = Color(0xFF0EA5E9),
                    background = Color(0xFFF8FAFC),
                    surface = Color(0xFFFFFFFF),
                    surfaceVariant = Color(0xFFF1F5F9),
                    border = Color(0xFFE2E8F0),
                    textPrimary = Color(0xFF0F172A),
                    textSecondary = Color(0xFF64748B)
                )
            }

            ThemePreset.AMOLED -> if (isDark) {
                SpacedRepPalette(
                    primary = Color(0xFF60A5FA),
                    onPrimary = Color(0xFF03152E),
                    secondary = Color(0xFF38BDF8),
                    background = Color(0xFF000000),
                    surface = Color(0xFF08080A),
                    surfaceVariant = Color(0xFF141418),
                    border = Color(0xFF26262E),
                    textPrimary = Color(0xFFFAFAFA),
                    textSecondary = Color(0xFFA1A1AA)
                )
            } else {
                SpacedRepPalette(
                    primary = Color(0xFF2563EB),
                    onPrimary = Color(0xFFFFFFFF),
                    secondary = Color(0xFF0284C7),
                    background = Color(0xFFFFFFFF),
                    surface = Color(0xFFF8FAFC),
                    surfaceVariant = Color(0xFFF1F5F9),
                    border = Color(0xFFE2E8F0),
                    textPrimary = Color(0xFF020617),
                    textSecondary = Color(0xFF475569)
                )
            }

            ThemePreset.OCEAN -> if (isDark) {
                SpacedRepPalette(
                    primary = Color(0xFF38BDF8),
                    onPrimary = Color(0xFF032338),
                    secondary = Color(0xFF2DD4BF),
                    background = Color(0xFF06131F),
                    surface = Color(0xFF0C1E2E),
                    surfaceVariant = Color(0xFF142D42),
                    border = Color(0xFF1E4263),
                    textPrimary = Color(0xFFE0F2FE),
                    textSecondary = Color(0xFF7DD3FC)
                )
            } else {
                SpacedRepPalette(
                    primary = Color(0xFF0284C7),
                    onPrimary = Color(0xFFFFFFFF),
                    secondary = Color(0xFF0D9488),
                    background = Color(0xFFF0F9FF),
                    surface = Color(0xFFFFFFFF),
                    surfaceVariant = Color(0xFFE0F2FE),
                    border = Color(0xFFBAE6FD),
                    textPrimary = Color(0xFF082F49),
                    textSecondary = Color(0xFF0369A1)
                )
            }

            ThemePreset.FOREST -> if (isDark) {
                SpacedRepPalette(
                    primary = Color(0xFF34D399),
                    onPrimary = Color(0xFF042617),
                    secondary = Color(0xFF5EEAD4),
                    background = Color(0xFF09130E),
                    surface = Color(0xFF102017),
                    surfaceVariant = Color(0xFF1A3124),
                    border = Color(0xFF274A36),
                    textPrimary = Color(0xFFECFDF5),
                    textSecondary = Color(0xFF86EFAC)
                )
            } else {
                SpacedRepPalette(
                    primary = Color(0xFF15803D),
                    onPrimary = Color(0xFFFFFFFF),
                    secondary = Color(0xFF0D9488),
                    background = Color(0xFFF3F8F5),
                    surface = Color(0xFFFFFFFF),
                    surfaceVariant = Color(0xFFE5F0E9),
                    border = Color(0xFFC8E0D1),
                    textPrimary = Color(0xFF0E2918),
                    textSecondary = Color(0xFF3B634A)
                )
            }

            ThemePreset.SUNSET -> if (isDark) {
                SpacedRepPalette(
                    primary = Color(0xFFF59E0B),
                    onPrimary = Color(0xFF291304),
                    secondary = Color(0xFFFB7185),
                    background = Color(0xFF140B07),
                    surface = Color(0xFF21120C),
                    surfaceVariant = Color(0xFF321D14),
                    border = Color(0xFF4D2E20),
                    textPrimary = Color(0xFFFFFBEB),
                    textSecondary = Color(0xFFFDBA74)
                )
            } else {
                SpacedRepPalette(
                    primary = Color(0xFFD97706),
                    onPrimary = Color(0xFFFFFFFF),
                    secondary = Color(0xFFE11D48),
                    background = Color(0xFFFFFAF5),
                    surface = Color(0xFFFFFFFF),
                    surfaceVariant = Color(0xFFFEF3C7),
                    border = Color(0xFFFDE68A),
                    textPrimary = Color(0xFF291509),
                    textSecondary = Color(0xFF92400E)
                )
            }
        }
    }

    val overrideHex = if (isDark) accentOverride.darkHex else accentOverride.lightHex
    return if (overrideHex != null && dynamicScheme == null) {
        val customPrimary = Color(overrideHex)
        base.copy(
            primary = customPrimary,
            onPrimary = contrastOnColor(customPrimary)
        )
    } else {
        base
    }
}

fun buildDesignTokens(
    settings: AppearanceSettings,
    isDark: Boolean,
    dynamicScheme: ColorScheme? = null
): SpacedRepDesignTokens {
    val palette = resolvePresetPalette(
        preset = settings.themePreset,
        isDark = isDark,
        accentOverride = settings.accentOption,
        dynamicScheme = dynamicScheme
    )

    val emptyCell = if (isDark) palette.surfaceVariant else palette.border.copy(alpha = 0.85f)
    val heatmapLevels = if (isDark) {
        listOf(
            emptyCell,
            palette.primary.copy(alpha = 0.28f),
            palette.primary.copy(alpha = 0.50f),
            palette.primary.copy(alpha = 0.74f),
            palette.primary
        )
    } else {
        listOf(
            emptyCell,
            lerp(Color.White, palette.primary, 0.25f),
            lerp(Color.White, palette.primary, 0.48f),
            lerp(Color.White, palette.primary, 0.72f),
            palette.primary
        )
    }

    val isCompact = settings.layoutDensity == LayoutDensity.COMPACT

    return SpacedRepDesignTokens(
        isDark = isDark,
        preset = settings.themePreset,
        palette = palette,
        dueColor = if (isDark) StatusDueTodayDark else StatusDueTodayLight,
        overdueColor = if (isDark) StatusOverdueDark else StatusOverdueLight,
        upcomingColor = if (isDark) StatusUpcomingDark else StatusUpcomingLight,
        completedColor = if (isDark) StatusCompletedDark else StatusCompletedLight,
        selectedBackground = palette.primary.copy(alpha = if (isDark) 0.20f else 0.10f),
        selectedBorder = palette.primary,
        heatmapColors = heatmapLevels,
        screenHorizontalPadding = if (isCompact) 12.dp else 16.dp,
        cardPadding = if (isCompact) 11.dp else 16.dp,
        sectionSpacing = if (isCompact) 12.dp else 16.dp,
        itemSpacing = if (isCompact) 7.dp else 10.dp,
        cardCornerRadius = if (isCompact) 12.dp else 16.dp,
        chipCornerRadius = 10.dp,
        cardElevation = if (settings.themePreset == ThemePreset.AMOLED || settings.themePreset == ThemePreset.MINIMAL) 0.dp else 1.dp,
        reducedAnimations = settings.reducedAnimations,
        animationDurationMs = if (settings.reducedAnimations) 0 else 240,
        hapticFeedbackEnabled = settings.hapticFeedbackEnabled
    )
}

fun buildMaterialColorScheme(palette: SpacedRepPalette, isDark: Boolean): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primary.copy(alpha = 0.22f),
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.secondary,
            onSecondary = contrastOnColor(palette.secondary),
            secondaryContainer = palette.secondary.copy(alpha = 0.20f),
            onSecondaryContainer = palette.textPrimary,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            outlineVariant = palette.border.copy(alpha = 0.7f),
            error = StatusOverdueDark
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primary.copy(alpha = 0.12f),
            onPrimaryContainer = palette.primary,
            secondary = palette.secondary,
            onSecondary = contrastOnColor(palette.secondary),
            secondaryContainer = palette.secondary.copy(alpha = 0.12f),
            onSecondaryContainer = palette.secondary,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            outlineVariant = palette.border.copy(alpha = 0.7f),
            error = StatusOverdueLight
        )
    }
}
