package com.spacedrep.app.presentation.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spacedrep.app.R
import com.spacedrep.app.core.theme.LocalSpacedRepAdaptiveInfo
import com.spacedrep.app.core.theme.LocalSpacedRepTokens
import com.spacedrep.app.presentation.components.AdaptiveCenteredColumnBox
import kotlinx.coroutines.launch

data class OnboardingSlide(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val isExamplesSlide: Boolean = false
)

@Composable
fun OnboardingScreen(
    onFinish: (presetTopic: Pair<String, String>?) -> Unit
) {
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val tokens = LocalSpacedRepTokens.current

    val slides = listOf(
        OnboardingSlide(
            title = stringResource(R.string.ob_slide1_title),
            description = stringResource(R.string.ob_slide1_desc),
            icon = Icons.Rounded.School
        ),
        OnboardingSlide(
            title = stringResource(R.string.ob_slide2_title),
            description = stringResource(R.string.ob_slide2_desc),
            icon = Icons.AutoMirrored.Rounded.TrendingDown
        ),
        OnboardingSlide(
            title = stringResource(R.string.ob_slide3_title),
            description = stringResource(R.string.ob_slide3_desc),
            icon = Icons.Rounded.AutoAwesome
        ),
        OnboardingSlide(
            title = stringResource(R.string.ob_slide4_title),
            description = stringResource(R.string.ob_slide4_desc),
            icon = Icons.Rounded.RocketLaunch,
            isExamplesSlide = true
        )
    )

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val useHorizontalSlideLayout = adaptive.isLandscapeCompact || adaptive.useTwoPane

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        AdaptiveCenteredColumnBox(
            maxWidth = adaptive.maxMultiPaneWidth,
            modifier = Modifier.padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = adaptive.horizontalGutter, vertical = if (adaptive.isCompactHeight) 8.dp else 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { page ->
                    val slide = slides[page]
                    if (useHorizontalSlideLayout) {
                        OnboardingHorizontalSlide(
                            slide = slide,
                            isCompactHeight = adaptive.isCompactHeight,
                            onSelectPreset = { onFinish(it) }
                        )
                    } else {
                        OnboardingVerticalSlide(
                            slide = slide,
                            cardCornerRadius = tokens.cardCornerRadius,
                            onSelectPreset = { onFinish(it) }
                        )
                    }
                }

                // Pager indicator & action bar anchored cleanly above nav insets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = if (adaptive.isCompactHeight) 6.dp else 12.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(slides.size) { index ->
                        val isSelected = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .padding(4.dp)
                                .size(if (isSelected) 10.dp else 8.dp)
                                .background(
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    shape = CircleShape
                                )
                        )
                    }
                }

                Button(
                    onClick = {
                        if (pagerState.currentPage == slides.size - 1) {
                            onFinish(null)
                        } else {
                            scope.launch {
                                if (tokens.reducedAnimations) {
                                    pagerState.scrollToPage(pagerState.currentPage + 1)
                                } else {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 20.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (pagerState.currentPage == slides.size - 1) stringResource(R.string.action_get_started) else stringResource(R.string.action_next),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingVerticalSlide(
    slide: OnboardingSlide,
    cardCornerRadius: androidx.compose.ui.unit.Dp,
    onSelectPreset: (Pair<String, String>) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            modifier = Modifier.size(92.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = slide.icon,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = slide.title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = slide.description,
            style = MaterialTheme.typography.bodyMedium.copy(
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .padding(horizontal = 8.dp)
        )

        if (slide.isExamplesSlide) {
            Spacer(modifier = Modifier.height(18.dp))
            OnboardingExamplesList(
                cardCornerRadius = cardCornerRadius,
                onSelectPreset = onSelectPreset
            )
        }
    }
}

@Composable
private fun OnboardingHorizontalSlide(
    slide: OnboardingSlide,
    isCompactHeight: Boolean,
    onSelectPreset: (Pair<String, String>) -> Unit
) {
    val tokens = LocalSpacedRepTokens.current
    Row(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(if (slide.isExamplesSlide) 0.45f else 1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val circleSize = if (isCompactHeight) 72.dp else 96.dp
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                modifier = Modifier.size(circleSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = slide.icon,
                        contentDescription = null,
                        modifier = Modifier.size(if (isCompactHeight) 38.dp else 50.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = slide.title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = slide.description,
                style = MaterialTheme.typography.bodyMedium.copy(
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.widthIn(max = 480.dp)
            )
        }

        if (slide.isExamplesSlide) {
            Column(
                modifier = Modifier.weight(0.55f),
                verticalArrangement = Arrangement.Center
            ) {
                OnboardingExamplesList(
                    cardCornerRadius = tokens.cardCornerRadius,
                    onSelectPreset = onSelectPreset
                )
            }
        }
    }
}

@Composable
private fun OnboardingExamplesList(
    cardCornerRadius: androidx.compose.ui.unit.Dp,
    onSelectPreset: (Pair<String, String>) -> Unit
) {
    val presets = listOf(
        Pair(stringResource(R.string.ob_ex1_topic), stringResource(R.string.ob_ex1_project)),
        Pair(stringResource(R.string.ob_ex2_topic), stringResource(R.string.ob_ex2_project)),
        Pair(stringResource(R.string.ob_ex3_topic), stringResource(R.string.ob_ex3_project)),
        Pair(stringResource(R.string.ob_ex4_topic), stringResource(R.string.ob_ex4_project))
    )

    Column(
        modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.ob_examples_label),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        Spacer(modifier = Modifier.height(6.dp))

        presets.forEach { preset ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(cardCornerRadius.coerceAtMost(12.dp)))
                    .clickable { onSelectPreset(preset) },
                shape = RoundedCornerShape(cardCornerRadius.coerceAtMost(12.dp)),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = preset.first,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = preset.second,
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}
