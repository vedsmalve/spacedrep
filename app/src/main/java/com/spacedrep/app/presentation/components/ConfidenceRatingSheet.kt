package com.spacedrep.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spacedrep.app.R
import com.spacedrep.app.core.algorithm.FsrsEngine
import com.spacedrep.app.core.algorithm.Rating
import com.spacedrep.app.core.theme.*
import com.spacedrep.app.domain.model.Topic
import com.spacedrep.app.presentation.localization.descriptionResId
import com.spacedrep.app.presentation.localization.formatDaysLabel
import com.spacedrep.app.presentation.localization.labelResId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfidenceRatingSheet(
    topic: Topic,
    targetRetention: Double,
    maxInterval: Int,
    fsrsEngine: FsrsEngine = FsrsEngine(),
    onRatingSelected: (Rating) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = 640.dp,
        contentWindowInsets = { WindowInsets(0) },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        ConfidenceRatingSheetContent(
            topic = topic,
            targetRetention = targetRetention,
            maxInterval = maxInterval,
            fsrsEngine = fsrsEngine,
            onRatingSelected = onRatingSelected,
            onDismiss = onDismiss
        )
    }
}

@Composable
fun ConfidenceRatingSheetContent(
    topic: Topic,
    targetRetention: Double,
    maxInterval: Int,
    fsrsEngine: FsrsEngine = FsrsEngine(),
    onRatingSelected: (Rating) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = rememberHapticTrigger()
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val useTwoColumnRatings = adaptive.windowWidthDp >= 520.dp && !adaptive.isExtremeFontScale

    val ratingsWithColors = listOf(
        Rating.AGAIN to RatingAgainColor,
        Rating.HARD to RatingHardColor,
        Rating.GOOD to RatingGoodColor,
        Rating.EASY to RatingEasyColor
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = adaptive.horizontalGutter, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.rating_sheet_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = topic.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (useTwoColumnRatings) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ratingsWithColors.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { (rating, color) ->
                            val previewDays = fsrsEngine.reviewTopic(
                                currentStability = topic.stability,
                                currentDifficulty = topic.difficulty,
                                lastReviewTime = topic.lastReview,
                                currentState = topic.state,
                                currentReviewCount = topic.reviewCount,
                                rating = rating,
                                targetRetention = targetRetention,
                                maxInterval = maxInterval
                            ).scheduledDays

                            RatingCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                rating = rating,
                                color = color,
                                previewDays = previewDays,
                                onClick = {
                                    haptic()
                                    onRatingSelected(rating)
                                }
                            )
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ratingsWithColors.forEach { (rating, color) ->
                    val previewDays = fsrsEngine.reviewTopic(
                        currentStability = topic.stability,
                        currentDifficulty = topic.difficulty,
                        lastReviewTime = topic.lastReview,
                        currentState = topic.state,
                        currentReviewCount = topic.reviewCount,
                        rating = rating,
                        targetRetention = targetRetention,
                        maxInterval = maxInterval
                    ).scheduledDays

                    RatingCard(
                        modifier = Modifier.fillMaxWidth(),
                        rating = rating,
                        color = color,
                        previewDays = previewDays,
                        onClick = {
                            haptic()
                            onRatingSelected(rating)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RatingCard(
    modifier: Modifier = Modifier,
    rating: Rating,
    color: Color,
    previewDays: Int,
    onClick: () -> Unit
) {
    val intervalText = formatDaysLabel(previewDays)

    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.5.dp, color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Center
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(rating.labelResId),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = color.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = intervalText,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = color
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(rating.descriptionResId),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
