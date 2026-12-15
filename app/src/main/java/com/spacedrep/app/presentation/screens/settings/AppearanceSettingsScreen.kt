package com.spacedrep.app.presentation.screens.settings

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spacedrep.app.R
import com.spacedrep.app.core.theme.*
import com.spacedrep.app.domain.model.*
import com.spacedrep.app.presentation.TasksViewModel
import com.spacedrep.app.presentation.components.*
import com.spacedrep.app.presentation.localization.labelResId
import com.spacedrep.app.presentation.localization.descriptionResId

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettingsScreen(
    viewModel: TasksViewModel,
    onBack: () -> Unit
) {
    val appearance by viewModel.appearanceSettings.collectAsState()
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val haptic = rememberHapticTrigger()
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }

    @Composable
    fun PreviewAndBrightnessSection() {
        SettingsGroupHeader(title = stringResource(R.string.appearance_live_preview))
        ThemeLivePreviewCard(appearance = appearance, tokens = tokens)

        Spacer(modifier = Modifier.height(tokens.sectionSpacing))

        SettingsGroupHeader(title = stringResource(R.string.appearance_brightness_mode))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.palette.border),
            shadowElevation = tokens.cardElevation
        ) {
            val useWrappedMode = adaptive.isNarrowPhone && adaptive.isExtremeFontScale
            if (useWrappedMode) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(tokens.cardPadding),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.theme_mode_system),
                        ThemeMode.LIGHT to stringResource(R.string.theme_mode_light),
                        ThemeMode.DARK to stringResource(R.string.theme_mode_dark)
                    ).forEach { (mode, label) ->
                        ThemeOptionChip(
                            label = label,
                            selected = appearance.themeMode == mode,
                            onClick = {
                                haptic()
                                viewModel.updateThemeMode(mode)
                            },
                            modifier = Modifier.defaultMinSize(minWidth = 88.dp).heightIn(min = 48.dp)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(tokens.cardPadding),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.theme_mode_system),
                        ThemeMode.LIGHT to stringResource(R.string.theme_mode_light),
                        ThemeMode.DARK to stringResource(R.string.theme_mode_dark)
                    ).forEach { (mode, label) ->
                        ThemeOptionChip(
                            label = label,
                            selected = appearance.themeMode == mode,
                            onClick = {
                                haptic()
                                viewModel.updateThemeMode(mode)
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun PresetsColorsTypographySection() {
        SettingsGroupHeader(title = stringResource(R.string.appearance_theme_presets))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val presetColumns = when {
                maxWidth < 360.dp && adaptive.isHighFontScale -> 1
                maxWidth >= 680.dp && !adaptive.isHighFontScale -> 3
                else -> 2
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemePreset.entries.chunked(presetColumns).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            val isSelected = appearance.themePreset == preset
                            val previewPalette = remember(preset, tokens.isDark) {
                                resolvePresetPalette(preset, tokens.isDark, AccentColorOption.PRESET_DEFAULT, null)
                            }
                            val presetName = stringResource(preset.labelResId)
                            val presetA11y = if (isSelected) {
                                stringResource(R.string.appearance_preset_a11y_selected_fmt, presetName)
                            } else {
                                stringResource(R.string.appearance_preset_a11y_fmt, presetName)
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(tokens.cardCornerRadius))
                                    .clickable {
                                        haptic()
                                        viewModel.updateThemePreset(preset)
                                    }
                                    .semantics {
                                        contentDescription = presetA11y
                                    },
                                shape = RoundedCornerShape(tokens.cardCornerRadius),
                                color = if (isSelected) tokens.selectedBackground else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    if (isSelected) 2.dp else 1.dp,
                                    if (isSelected) tokens.selectedBorder else tokens.palette.border
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(previewPalette.background)
                                                    .border(1.dp, previewPalette.border, CircleShape)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(previewPalette.primary)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(previewPalette.secondary)
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = stringResource(R.string.appearance_selected),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = presetName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (preset == ThemePreset.MATERIAL_YOU && Build.VERSION.SDK_INT < Build.VERSION_CODES.S)
                                            stringResource(R.string.appearance_dynamic_fallback)
                                        else stringResource(preset.descriptionResId),
                                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        repeat(presetColumns - rowPresets.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(tokens.sectionSpacing))

        SettingsGroupHeader(title = stringResource(R.string.appearance_color_accents))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.palette.border),
            shadowElevation = tokens.cardElevation
        ) {
            Column(modifier = Modifier.padding(tokens.cardPadding)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.appearance_dynamic_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                                stringResource(R.string.appearance_dynamic_on_sub)
                            else
                                stringResource(R.string.appearance_dynamic_off_sub),
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = appearance.dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                        enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                        onCheckedChange = {
                            haptic()
                            viewModel.updateDynamicColor(it)
                        }
                    )
                }

                if (!appearance.dynamicColorEnabled) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = tokens.palette.border)
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = stringResource(R.string.appearance_accent_override),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AccentColorOption.entries.forEach { option ->
                            val selected = appearance.accentOption == option
                            val swatchColor = if (option == AccentColorOption.PRESET_DEFAULT) {
                                resolvePresetPalette(appearance.themePreset, tokens.isDark, AccentColorOption.PRESET_DEFAULT, null).primary
                            } else {
                                Color(if (tokens.isDark) option.darkHex!! else option.lightHex!!)
                            }
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptic()
                                        viewModel.updateAccentOption(option)
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) swatchColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (selected) BorderStroke(1.5.dp, swatchColor) else null
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(option.labelResId),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(tokens.sectionSpacing))

        SettingsGroupHeader(title = stringResource(R.string.appearance_typo_section))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.palette.border),
            shadowElevation = tokens.cardElevation
        ) {
            Column(modifier = Modifier.padding(tokens.cardPadding)) {
                Text(
                    text = stringResource(R.string.appearance_font_size),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FontSizeOption.entries.forEach { fontOpt ->
                        val selected = appearance.fontSizeOption == fontOpt
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 72.dp)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptic()
                                    viewModel.updateFontSizeOption(fontOpt)
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = if (fontOpt == FontSizeOption.EXTRA_LARGE) stringResource(R.string.font_xl_short) else stringResource(fontOpt.labelResId),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = tokens.palette.border)
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.appearance_layout_density),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LayoutDensity.entries.forEach { density ->
                        val selected = appearance.layoutDensity == density
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 110.dp)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptic()
                                    viewModel.updateLayoutDensity(density)
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                Text(
                                    text = stringResource(density.labelResId),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = tokens.palette.border)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.appearance_reduced_anim),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = stringResource(R.string.appearance_reduced_anim_sub),
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = appearance.reducedAnimations,
                        onCheckedChange = {
                            haptic()
                            viewModel.updateReducedAnimations(it)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.appearance_haptic),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = stringResource(R.string.appearance_haptic_sub),
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = appearance.hapticFeedbackEnabled,
                        onCheckedChange = {
                            viewModel.updateHapticFeedback(it)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(tokens.sectionSpacing))

        OutlinedButton(
            onClick = { showResetConfirm = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, tokens.palette.border)
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.appearance_restore_default), fontWeight = FontWeight.SemiBold)
        }
    }

    Scaffold(
        contentWindowInsets = adaptiveScaffoldInsets(),
        topBar = {
            TopAppBar(
                windowInsets = adaptiveTopBarInsets(),
                title = { Text(stringResource(R.string.appearance_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        val bottomPad = innerPadding.calculateBottomPadding() + 24.dp
        Box(modifier = Modifier.adaptiveScaffoldContainer(innerPadding, applyBottomPadding = false)) {
            when {
                adaptive.useTabletopSplit -> {
                    AdaptiveTabletopSplit(
                        adaptiveInfo = adaptive,
                        topPane = {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = adaptive.horizontalGutter, vertical = 10.dp)
                            ) {
                                PreviewAndBrightnessSection()
                            }
                        },
                        bottomPane = {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(
                                        start = adaptive.horizontalGutter,
                                        end = adaptive.horizontalGutter,
                                        top = 10.dp,
                                        bottom = bottomPad
                                    )
                            ) {
                                PresetsColorsTypographySection()
                            }
                        }
                    )
                }

                adaptive.useTwoPane -> {
                    AdaptiveTwoPane(
                        adaptiveInfo = adaptive,
                        firstWeight = 0.42f,
                        secondWeight = 0.58f,
                        firstPane = {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(
                                        start = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                        end = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                        top = 10.dp,
                                        bottom = bottomPad
                                    )
                            ) {
                                PreviewAndBrightnessSection()
                            }
                        },
                        secondPane = {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(
                                        start = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                        end = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                        top = 10.dp,
                                        bottom = bottomPad
                                    )
                            ) {
                                PresetsColorsTypographySection()
                            }
                        }
                    )
                }

                else -> {
                    AdaptiveCenteredColumnBox {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = adaptive.horizontalGutter,
                                    end = adaptive.horizontalGutter,
                                    top = 10.dp,
                                    bottom = bottomPad
                                )
                        ) {
                            PreviewAndBrightnessSection()
                            Spacer(modifier = Modifier.height(tokens.sectionSpacing))
                            PresetsColorsTypographySection()
                        }
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.dialog_restore_appearance_title)) },
            text = { Text(stringResource(R.string.dialog_restore_appearance_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    viewModel.restoreDefaultAppearance()
                }) {
                    Text(stringResource(R.string.action_restore), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeLivePreviewCard(
    appearance: AppearanceSettings,
    tokens: SpacedRepDesignTokens
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, tokens.palette.border),
        shadowElevation = tokens.cardElevation
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.appearance_preview_title_fmt, stringResource(appearance.themePreset.labelResId)),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    tokens.heatmapColors.forEach { levelColor ->
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(levelColor)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, tokens.palette.border)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.appearance_preview_sample_topic),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = tokens.completedColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = stringResource(R.string.mastery_mastered),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = tokens.completedColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Text(
                                text = stringResource(R.string.appearance_preview_due_today),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = tokens.dueColor,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = stringResource(R.string.appearance_preview_review_btn),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}
