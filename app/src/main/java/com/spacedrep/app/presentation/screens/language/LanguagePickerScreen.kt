package com.spacedrep.app.presentation.screens.language

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spacedrep.app.R
import com.spacedrep.app.core.localization.SupportedLanguage
import com.spacedrep.app.core.localization.SupportedLanguages
import com.spacedrep.app.core.theme.LocalSpacedRepAdaptiveInfo
import com.spacedrep.app.core.theme.LocalSpacedRepTokens
import com.spacedrep.app.core.theme.rememberHapticTrigger
import com.spacedrep.app.presentation.components.AdaptiveCenteredColumnBox
import com.spacedrep.app.presentation.components.SpacedRepLogoMark
import com.spacedrep.app.presentation.components.adaptiveScaffoldInsets
import com.spacedrep.app.presentation.components.adaptiveTopBarInsets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagePickerScreen(
    currentLanguageTag: String,
    isFirstLaunch: Boolean,
    onSelectLanguage: (String) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val haptic = rememberHapticTrigger()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var pendingTag by rememberSaveable(currentLanguageTag) {
        mutableStateOf(SupportedLanguages.normalizeTag(currentLanguageTag))
    }

    val filteredLanguages = remember(searchQuery) {
        SupportedLanguages.search(searchQuery)
    }
    val indianLanguages = remember(filteredLanguages) {
        filteredLanguages.filter { it.isIndianScheduled }
    }
    val intlLanguages = remember(filteredLanguages) {
        filteredLanguages.filter { !it.isIndianScheduled }
    }
    val selectedLanguage = remember(pendingTag) {
        SupportedLanguages.findByTag(pendingTag)
    }

    val gridColumns = when {
        adaptive.isExpandedOrLarger && !adaptive.isHighFontScale -> 2
        adaptive.isMediumOrLarger && !adaptive.isHighFontScale -> 2
        else -> 1
    }

    Scaffold(
        contentWindowInsets = adaptiveScaffoldInsets(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (!isFirstLaunch && onBack != null) {
                TopAppBar(
                    windowInsets = adaptiveTopBarInsets(),
                    title = {
                        Text(
                            text = stringResource(R.string.lang_picker_settings_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            haptic()
                            onBack()
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            }
        },
        bottomBar = {
            if (isFirstLaunch) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    border = BorderStroke(1.dp, tokens.palette.border)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = adaptive.horizontalGutter, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = {
                                haptic()
                                onSelectLanguage(pendingTag)
                            },
                            modifier = Modifier
                                .widthIn(max = adaptive.maxSingleColumnWidth)
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("confirm_language_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.lang_picker_confirm, selectedLanguage.nativeName),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        val dir = androidx.compose.ui.platform.LocalLayoutDirection.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = innerPadding.calculateTopPadding(),
                    start = innerPadding.calculateStartPadding(dir),
                    end = innerPadding.calculateEndPadding(dir),
                    bottom = if (isFirstLaunch) innerPadding.calculateBottomPadding() else 0.dp
                )
        ) {
            AdaptiveCenteredColumnBox(
                maxWidth = if (gridColumns > 1) adaptive.maxMultiPaneWidth else adaptive.maxSingleColumnWidth
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("language_picker_list"),
                    contentPadding = PaddingValues(
                        start = adaptive.horizontalGutter,
                        end = adaptive.horizontalGutter,
                        top = if (isFirstLaunch) 24.dp else 8.dp,
                        bottom = if (isFirstLaunch) 20.dp else innerPadding.calculateBottomPadding() + 24.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isFirstLaunch) {
                        item(span = { GridItemSpan(gridColumns) }, key = "first_launch_header") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))
                                    .padding(bottom = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                SpacedRepLogoMark(size = 56.dp, cornerRadius = 14.dp)
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = stringResource(R.string.lang_picker_first_title),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    maxLines = 2
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.lang_picker_first_subtitle),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.widthIn(max = 460.dp)
                                )
                            }
                        }
                    }

                    item(span = { GridItemSpan(gridColumns) }, key = "search_bar") {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    stringResource(R.string.lang_picker_search_hint),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            Icons.Rounded.Clear,
                                            contentDescription = stringResource(R.string.action_clear_search)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("language_search_field")
                        )
                    }

                    if (filteredLanguages.isEmpty()) {
                        item(span = { GridItemSpan(gridColumns) }, key = "empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.lang_picker_empty_results, searchQuery),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    } else {
                        if (intlLanguages.isNotEmpty()) {
                            item(span = { GridItemSpan(gridColumns) }, key = "header_intl") {
                                Text(
                                    text = stringResource(R.string.lang_picker_intl_section),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
                            items(intlLanguages, key = { "intl_${it.tag}" }) { lang ->
                                LanguageOptionRow(
                                    language = lang,
                                    isSelected = pendingTag.equals(lang.tag, ignoreCase = true),
                                    onClick = {
                                        haptic()
                                        pendingTag = lang.tag
                                        if (!isFirstLaunch) {
                                            onSelectLanguage(lang.tag)
                                        }
                                    }
                                )
                            }
                        }

                        if (indianLanguages.isNotEmpty()) {
                            item(span = { GridItemSpan(gridColumns) }, key = "header_indian") {
                                Text(
                                    text = stringResource(R.string.lang_picker_indian_section),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                                )
                            }
                            items(indianLanguages, key = { "in_${it.tag}" }) { lang ->
                                LanguageOptionRow(
                                    language = lang,
                                    isSelected = pendingTag.equals(lang.tag, ignoreCase = true),
                                    onClick = {
                                        haptic()
                                        pendingTag = lang.tag
                                        if (!isFirstLaunch) {
                                            onSelectLanguage(lang.tag)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageOptionRow(
    language: SupportedLanguage,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalSpacedRepTokens.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.cardCornerRadius))
            .clickable(onClick = onClick)
            .testTag("lang_item_${language.tag}"),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else tokens.palette.border
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${language.nativeName} — ${language.englishName}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        lineHeight = 22.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = language.tag,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    if (language.isRtl) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = stringResource(R.string.lang_picker_rtl_badge),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(R.string.lang_picker_selected_badge),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                RadioButton(selected = false, onClick = onClick)
            }
        }
    }
}
