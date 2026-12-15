package com.spacedrep.app.presentation.screens.help

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spacedrep.app.R
import com.spacedrep.app.core.theme.LocalSpacedRepAdaptiveInfo
import com.spacedrep.app.core.theme.LocalSpacedRepTokens
import com.spacedrep.app.core.theme.rememberHapticTrigger
import com.spacedrep.app.presentation.components.AdaptiveCenteredColumnBox
import com.spacedrep.app.presentation.components.adaptiveScaffoldContainer
import com.spacedrep.app.presentation.components.adaptiveScaffoldInsets
import com.spacedrep.app.presentation.components.adaptiveTopBarInsets

private data class HelpArticle(
    val id: String,
    val title: String,
    val body: String,
    val icon: ImageVector,
    val isTourSection: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpGuideScreen(
    onReplayTour: () -> Unit,
    onBack: () -> Unit
) {
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val haptic = rememberHapticTrigger()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var expandedIds by rememberSaveable { mutableStateOf(setOf("fsrs")) }

    val allArticles = listOf(
        HelpArticle(
            id = "fsrs",
            title = stringResource(R.string.help_sec1_title),
            body = stringResource(R.string.help_sec1_body),
            icon = Icons.Rounded.Functions
        ),
        HelpArticle(
            id = "projects",
            title = stringResource(R.string.help_sec2_title),
            body = stringResource(R.string.help_sec2_body),
            icon = Icons.Rounded.FolderCopy
        ),
        HelpArticle(
            id = "topics",
            title = stringResource(R.string.help_sec3_title),
            body = stringResource(R.string.help_sec3_body),
            icon = Icons.AutoMirrored.Rounded.MenuBook
        ),
        HelpArticle(
            id = "analytics",
            title = stringResource(R.string.help_sec4_title),
            body = stringResource(R.string.help_sec4_body),
            icon = Icons.Rounded.Insights
        ),
        HelpArticle(
            id = "widgets",
            title = stringResource(R.string.help_sec5_title),
            body = stringResource(R.string.help_sec5_body),
            icon = Icons.Rounded.Widgets
        ),
        HelpArticle(
            id = "backup",
            title = stringResource(R.string.help_sec6_title),
            body = stringResource(R.string.help_sec6_body),
            icon = Icons.Rounded.Security
        ),
        HelpArticle(
            id = "tour",
            title = stringResource(R.string.help_sec7_title),
            body = stringResource(R.string.help_sec7_body),
            icon = Icons.Rounded.Explore,
            isTourSection = true
        )
    )

    val filteredArticles = remember(searchQuery, allArticles) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) allArticles
        else allArticles.filter {
            it.title.lowercase().contains(q) || it.body.lowercase().contains(q)
        }
    }

    Scaffold(
        contentWindowInsets = adaptiveScaffoldInsets(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                windowInsets = adaptiveTopBarInsets(),
                title = {
                    Text(
                        text = stringResource(R.string.nav_help_guide),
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
    ) { innerPadding ->
        val bottomPad = innerPadding.calculateBottomPadding() + 24.dp
        Box(modifier = Modifier.adaptiveScaffoldContainer(innerPadding, applyBottomPadding = false)) {
            AdaptiveCenteredColumnBox {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("help_guide_list"),
                    contentPadding = PaddingValues(
                        start = adaptive.horizontalGutter,
                        end = adaptive.horizontalGutter,
                        top = 8.dp,
                        bottom = bottomPad
                    ),
                    verticalArrangement = Arrangement.spacedBy(tokens.itemSpacing)
                ) {
                    item(key = "subtitle_and_replay") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = stringResource(R.string.help_guide_subtitle),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )

                            // Replay Tour Hero Card
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(tokens.cardCornerRadius),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                            ) {
                                val stackReplayBtn = adaptive.isNarrowPhone || adaptive.isHighFontScale || adaptive.windowWidthDp < 440.dp
                                if (stackReplayBtn) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(tokens.cardPadding),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.help_replay_banner_title),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = stringResource(R.string.help_replay_banner_desc),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                        Button(
                                            onClick = {
                                                haptic()
                                                onReplayTour()
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 44.dp)
                                                .testTag("replay_tour_btn"),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.help_replay_tour_btn),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(tokens.cardPadding),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.help_replay_banner_title),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = stringResource(R.string.help_replay_banner_desc),
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                haptic()
                                                onReplayTour()
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .testTag("replay_tour_btn"),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.help_replay_tour_btn),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text(
                                        stringResource(R.string.help_search_hint),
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
                                    .testTag("help_search_field")
                            )
                        }
                    }

                    if (filteredArticles.isEmpty()) {
                        item(key = "empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.help_empty_results, searchQuery),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    } else {
                        items(filteredArticles, key = { it.id }) { article ->
                            val isExpanded = searchQuery.isNotBlank() || article.id in expandedIds
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(tokens.cardCornerRadius),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, tokens.palette.border),
                                shadowElevation = tokens.cardElevation
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                haptic()
                                                expandedIds = if (article.id in expandedIds) {
                                                    expandedIds - article.id
                                                } else {
                                                    expandedIds + article.id
                                                }
                                            }
                                            .padding(tokens.cardPadding),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = article.icon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = article.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = isExpanded,
                                        enter = expandVertically(),
                                        exit = shrinkVertically()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    start = tokens.cardPadding,
                                                    end = tokens.cardPadding,
                                                    bottom = tokens.cardPadding
                                                )
                                        ) {
                                            HorizontalDivider(color = tokens.palette.border)
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = article.body,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )
                                            if (article.isTourSection) {
                                                Spacer(modifier = Modifier.height(12.dp))
                                                OutlinedButton(
                                                    onClick = {
                                                        haptic()
                                                        onReplayTour()
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.heightIn(min = 44.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = stringResource(R.string.help_replay_tour_btn),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
