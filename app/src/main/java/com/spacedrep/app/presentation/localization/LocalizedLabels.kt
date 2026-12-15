package com.spacedrep.app.presentation.localization

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.spacedrep.app.R
import com.spacedrep.app.core.algorithm.MasteryLevel
import com.spacedrep.app.core.algorithm.Rating
import com.spacedrep.app.domain.analytics.AnalyticsTimeframe
import com.spacedrep.app.domain.model.AccentColorOption
import com.spacedrep.app.domain.model.FontSizeOption
import com.spacedrep.app.domain.model.LayoutDensity
import com.spacedrep.app.domain.model.NotificationCategory
import com.spacedrep.app.domain.model.NotificationImportanceLevel
import com.spacedrep.app.domain.model.NotificationSoundOption
import com.spacedrep.app.domain.model.ThemeMode
import com.spacedrep.app.domain.model.ThemePreset
import com.spacedrep.app.presentation.components.SortMode

@get:StringRes
val Rating.labelResId: Int
    get() = when (this) {
        Rating.AGAIN -> R.string.rating_again
        Rating.HARD -> R.string.rating_hard
        Rating.GOOD -> R.string.rating_good
        Rating.EASY -> R.string.rating_easy
    }

@get:StringRes
val Rating.descriptionResId: Int
    get() = when (this) {
        Rating.AGAIN -> R.string.rating_again_desc
        Rating.HARD -> R.string.rating_hard_desc
        Rating.GOOD -> R.string.rating_good_desc
        Rating.EASY -> R.string.rating_easy_desc
    }

@get:StringRes
val MasteryLevel.labelResId: Int
    get() = when (this) {
        MasteryLevel.UNSEEN -> R.string.mastery_unseen
        MasteryLevel.LEARNING -> R.string.mastery_learning
        MasteryLevel.DEVELOPING -> R.string.mastery_developing
        MasteryLevel.MASTERED -> R.string.mastery_mastered
    }

@get:StringRes
val AnalyticsTimeframe.labelResId: Int
    get() = when (this) {
        AnalyticsTimeframe.TODAY -> R.string.tf_today
        AnalyticsTimeframe.LAST_7_DAYS -> R.string.tf_7d
        AnalyticsTimeframe.LAST_30_DAYS -> R.string.tf_30d
        AnalyticsTimeframe.LAST_90_DAYS -> R.string.tf_90d
        AnalyticsTimeframe.LAST_6_MONTHS -> R.string.tf_6m
        AnalyticsTimeframe.LAST_12_MONTHS -> R.string.tf_1y
        AnalyticsTimeframe.ALL_TIME -> R.string.tf_all_time
    }

@get:StringRes
val SortMode.labelResId: Int
    get() = when (this) {
        SortMode.A_TO_Z -> R.string.sort_a_to_z
        SortMode.DUE_DATE -> R.string.sort_due_date
        SortMode.CREATED_DATE -> R.string.sort_created_date
    }

@get:StringRes
val ThemePreset.labelResId: Int
    get() = when (this) {
        ThemePreset.PRODUCTIVE -> R.string.preset_productive
        ThemePreset.MINIMAL -> R.string.preset_minimal
        ThemePreset.MATRIX -> R.string.preset_matrix
        ThemePreset.AMOLED -> R.string.preset_amoled
        ThemePreset.OCEAN -> R.string.preset_ocean
        ThemePreset.FOREST -> R.string.preset_forest
        ThemePreset.SUNSET -> R.string.preset_sunset
        ThemePreset.MATERIAL_YOU -> R.string.preset_material_you
    }

@get:StringRes
val ThemePreset.descriptionResId: Int
    get() = when (this) {
        ThemePreset.PRODUCTIVE -> R.string.preset_productive_desc
        ThemePreset.MINIMAL -> R.string.preset_minimal_desc
        ThemePreset.MATRIX -> R.string.preset_matrix_desc
        ThemePreset.AMOLED -> R.string.preset_amoled_desc
        ThemePreset.OCEAN -> R.string.preset_ocean_desc
        ThemePreset.FOREST -> R.string.preset_forest_desc
        ThemePreset.SUNSET -> R.string.preset_sunset_desc
        ThemePreset.MATERIAL_YOU -> R.string.preset_material_you_desc
    }

@get:StringRes
val ThemeMode.labelResId: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.theme_mode_system
        ThemeMode.LIGHT -> R.string.theme_mode_light
        ThemeMode.DARK -> R.string.theme_mode_dark
    }

@get:StringRes
val AccentColorOption.labelResId: Int
    get() = when (this) {
        AccentColorOption.PRESET_DEFAULT -> R.string.accent_default
        AccentColorOption.INDIGO -> R.string.accent_indigo
        AccentColorOption.TEAL -> R.string.accent_teal
        AccentColorOption.EMERALD -> R.string.accent_emerald
        AccentColorOption.BLUE -> R.string.accent_azure
        AccentColorOption.AMBER -> R.string.accent_amber
        AccentColorOption.ROSE -> R.string.accent_rose
        AccentColorOption.VIOLET -> R.string.accent_violet
    }

@get:StringRes
val FontSizeOption.labelResId: Int
    get() = when (this) {
        FontSizeOption.SMALL -> R.string.font_small
        FontSizeOption.DEFAULT -> R.string.font_default
        FontSizeOption.LARGE -> R.string.font_large
        FontSizeOption.EXTRA_LARGE -> R.string.font_xl
    }

@get:StringRes
val LayoutDensity.labelResId: Int
    get() = when (this) {
        LayoutDensity.COMFORTABLE -> R.string.density_comfortable
        LayoutDensity.COMPACT -> R.string.density_compact
    }

@get:StringRes
val LayoutDensity.descriptionResId: Int
    get() = when (this) {
        LayoutDensity.COMFORTABLE -> R.string.density_comfortable_desc
        LayoutDensity.COMPACT -> R.string.density_compact_desc
    }

@get:StringRes
val NotificationCategory.labelResId: Int
    get() = when (this) {
        NotificationCategory.TOPIC -> R.string.notif_cat_topic
        NotificationCategory.GENERAL -> R.string.notif_cat_general
        NotificationCategory.DAILY_SUMMARY -> R.string.notif_cat_daily
    }

@get:StringRes
val NotificationCategory.descriptionResId: Int
    get() = when (this) {
        NotificationCategory.TOPIC -> R.string.notif_cat_topic_desc
        NotificationCategory.GENERAL -> R.string.notif_cat_general_desc
        NotificationCategory.DAILY_SUMMARY -> R.string.notif_cat_daily_desc
    }

@get:StringRes
val NotificationSoundOption.labelResId: Int
    get() = when (this) {
        NotificationSoundOption.DEFAULT -> R.string.sound_default
        NotificationSoundOption.SOFT_BELL -> R.string.sound_soft_bell
        NotificationSoundOption.GENTLE_CHIME -> R.string.sound_gentle_chime
        NotificationSoundOption.DIGITAL -> R.string.sound_digital
        NotificationSoundOption.SUBTLE -> R.string.sound_subtle
        NotificationSoundOption.SILENT -> R.string.sound_silent
    }

@get:StringRes
val NotificationImportanceLevel.labelResId: Int
    get() = when (this) {
        NotificationImportanceLevel.LOW -> R.string.imp_low
        NotificationImportanceLevel.DEFAULT -> R.string.imp_default
        NotificationImportanceLevel.HIGH -> R.string.imp_high
    }

@Composable
fun formatDaysLabel(days: Int): String = when (days) {
    1 -> stringResource(R.string.interval_1_day)
    else -> stringResource(R.string.interval_n_days_fmt, days)
}

fun Context.formatDaysLabelCompat(days: Int): String =
    if (days == 1) getString(R.string.interval_1_day) else getString(R.string.interval_n_days_fmt, days)
