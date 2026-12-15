package com.spacedrep.app.presentation.screens.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spacedrep.app.R
import com.spacedrep.app.core.algorithm.Rating
import com.spacedrep.app.core.theme.*
import com.spacedrep.app.domain.analytics.*
import com.spacedrep.app.presentation.localization.labelResId
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 1. Challenging Topics Radar (Leeches / High-Lapse Topics)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChallengingTopicsCard(
    items: List<ChallengingTopicItem>,
    onReviewTopic: (String) -> Unit,
    onEditTopic: (String) -> Unit
) {
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("analytics_card_challenging"),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Radar,
                    contentDescription = null,
                    tint = RatingAgainColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.analytics_challenging_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = stringResource(R.string.analytics_challenging_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (items.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.completedColor.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.analytics_challenging_empty),
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = tokens.completedColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEach { item ->
                        val lastRating = Rating.fromValue(item.lastRatingValue ?: Rating.AGAIN.value)
                        val lastRatingLabel = stringResource(lastRating.labelResId)
                        val projName = item.projectName ?: stringResource(R.string.project_none)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.topicName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = RatingAgainColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "×${item.lapseCount}",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = RatingAgainColor,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(
                                        R.string.analytics_challenging_meta_fmt,
                                        projName,
                                        item.lapseCount,
                                        lastRatingLabel,
                                        item.difficulty
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = { onReviewTopic(item.topicId) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.heightIn(min = 36.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.analytics_action_review_now),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    if (!adaptive.isNarrowPhone || !adaptive.isExtremeFontScale) {
                                        OutlinedButton(
                                            onClick = { onEditTopic(item.topicId) },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.heightIn(min = 36.dp),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(R.string.analytics_action_edit_topic),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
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

/**
 * 2. Interval Distribution & Average Memory Horizon (Canvas bar histogram + Median stat)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntervalDistributionCard(data: IntervalDistributionData) {
    val tokens = LocalSpacedRepTokens.current
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("analytics_card_intervals"),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Text(
                text = stringResource(R.string.analytics_intervals_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = stringResource(R.string.analytics_intervals_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (data.activeTopicCount == 0) {
                Text(
                    text = stringResource(R.string.analytics_intervals_empty),
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = barColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = stringResource(R.string.analytics_intervals_median_fmt, data.medianIntervalDays.roundToInt()),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = barColor
                            )
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = stringResource(R.string.analytics_intervals_avg_fmt, data.averageIntervalDays),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val maxCount = (data.buckets.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)

                // Values row above Canvas bars
                Row(modifier = Modifier.fillMaxWidth()) {
                    data.buckets.forEach { b ->
                        Text(
                            text = "${b.count}",
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (b.count > 0) FontWeight.Bold else FontWeight.Normal,
                                color = if (b.count > 0) barColor else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                ) {
                    val slotWidth = size.width / data.buckets.size.coerceAtLeast(1)
                    val barW = (slotWidth * 0.52f).coerceIn(12.dp.toPx(), 44.dp.toPx())
                    data.buckets.forEachIndexed { idx, bucket ->
                        val centerX = slotWidth * idx + slotWidth / 2f
                        val left = centerX - barW / 2f
                        drawRoundRect(
                            color = trackColor.copy(alpha = 0.5f),
                            topLeft = Offset(left, 0f),
                            size = Size(barW, size.height),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        if (bucket.count > 0) {
                            val ratio = (bucket.count.toFloat() / maxCount).coerceIn(0.10f, 1f)
                            val h = size.height * ratio
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(left, size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    data.buckets.forEach { b ->
                        val label = when (b.bucket) {
                            IntervalHorizonBucket.ONE_TO_THREE -> stringResource(R.string.analytics_bucket_1_3)
                            IntervalHorizonBucket.FOUR_TO_SEVEN -> stringResource(R.string.analytics_bucket_4_7)
                            IntervalHorizonBucket.EIGHT_TO_TWENTY_ONE -> stringResource(R.string.analytics_bucket_8_21)
                            IntervalHorizonBucket.TWENTY_TWO_TO_FIFTY_NINE -> stringResource(R.string.analytics_bucket_22_59)
                            IntervalHorizonBucket.SIXTY_PLUS -> stringResource(R.string.analytics_bucket_60_plus)
                        }
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * 3. Empirical Forgetting Curve (Short / Medium / Long / Mature)
 */
@Composable
fun ForgettingCurveCard(data: ForgettingCurveData) {
    val tokens = LocalSpacedRepTokens.current
    val curveColor = MaterialTheme.colorScheme.secondary
    val gridColor = tokens.palette.border
    val lowSampleColor = RatingHardColor
    val surfaceColor = MaterialTheme.colorScheme.surface

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("analytics_card_forgetting_curve"),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        border = BorderStroke(1.dp, gridColor)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.analytics_forgetting_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = stringResource(R.string.analytics_forgetting_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = stringResource(R.string.analytics_badge_recorded),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (data.totalEvaluatedReviews == 0) {
                Text(
                    text = stringResource(R.string.analytics_forgetting_empty),
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                ) {
                    val slotW = size.width / data.points.size.coerceAtLeast(1)
                    val vPad = 14.dp.toPx()
                    val chartH = (size.height - vPad * 2f).coerceAtLeast(1f)

                    // Horizontal reference lines (0%, 50%, 100%)
                    listOf(0f, 0.5f, 1f).forEach { frac ->
                        val y = vPad + chartH * (1f - frac)
                        drawLine(
                            color = gridColor.copy(alpha = 0.55f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Plot segments ONLY between consecutive buckets that have actual sample data
                    val coords = data.points.mapIndexed { idx, pt ->
                        val pct = pt.recallPercent
                        if (pct != null) {
                            val x = slotW * idx + slotW / 2f
                            val y = vPad + chartH * (1f - (pct.toFloat() / 100f).coerceIn(0f, 1f))
                            Offset(x, y) to pt
                        } else null
                    }

                    for (i in 0 until coords.lastIndex) {
                        val a = coords[i]
                        val b = coords[i + 1]
                        if (a != null && b != null) {
                            val bothSufficient = a.second.hasSufficientSamples && b.second.hasSufficientSamples
                            drawLine(
                                color = if (bothSufficient) curveColor else curveColor.copy(alpha = 0.45f),
                                start = a.first,
                                end = b.first,
                                strokeWidth = 2.6.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = if (bothSufficient) null else PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                            )
                        }
                    }

                    coords.forEach { entry ->
                        if (entry != null) {
                            val (pos, pt) = entry
                            if (pt.hasSufficientSamples) {
                                drawCircle(color = curveColor, radius = 5.5.dp.toPx(), center = pos)
                            } else {
                                drawCircle(color = surfaceColor, radius = 5.5.dp.toPx(), center = pos)
                                drawCircle(
                                    color = lowSampleColor,
                                    radius = 5.5.dp.toPx(),
                                    center = pos,
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    data.points.forEach { pt ->
                        val groupLabel = when (pt.group) {
                            ForgettingIntervalGroup.SHORT -> stringResource(R.string.analytics_forgetting_short)
                            ForgettingIntervalGroup.MEDIUM -> stringResource(R.string.analytics_forgetting_medium)
                            ForgettingIntervalGroup.LONG -> stringResource(R.string.analytics_forgetting_long)
                            ForgettingIntervalGroup.MATURE -> stringResource(R.string.analytics_forgetting_mature)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = groupLabel,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (pt.recallPercent != null) {
                                    stringResource(
                                        R.string.analytics_forgetting_samples_fmt,
                                        pt.recallPercent.roundToInt(),
                                        pt.totalSamples
                                    )
                                } else {
                                    stringResource(R.string.analytics_forgetting_no_data)
                                },
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        pt.recallPercent == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                        !pt.hasSufficientSamples -> lowSampleColor
                                        else -> curveColor
                                    }
                                )
                            )
                        }
                    }
                }

                if (data.points.any { it.totalSamples in 1 until ExpandedAnalyticsCalculator.MIN_FORGETTING_SAMPLES }) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "* ${stringResource(R.string.analytics_forgetting_insufficient)}",
                        style = MaterialTheme.typography.labelSmall.copy(color = lowSampleColor)
                    )
                }
            }
        }
    }
}

/**
 * 4. Time-of-Day Recall Performance
 */
@Composable
fun TimeOfDayPerformanceCard(data: TimeOfDayPerformanceData) {
    val tokens = LocalSpacedRepTokens.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("analytics_card_time_of_day"),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Text(
                text = stringResource(R.string.analytics_tod_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = stringResource(R.string.analytics_tod_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (data.totalReviewsAnalyzed == 0) {
                Text(
                    text = stringResource(R.string.analytics_tod_empty),
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    data.windows.forEach { w ->
                        val isBest = w.window == data.bestWindow && w.totalReviews > 0
                        val windowLabel = when (w.window) {
                            StudyTimeWindow.MORNING -> stringResource(R.string.analytics_tod_morning)
                            StudyTimeWindow.AFTERNOON -> stringResource(R.string.analytics_tod_afternoon)
                            StudyTimeWindow.EVENING -> stringResource(R.string.analytics_tod_evening)
                            StudyTimeWindow.NIGHT -> stringResource(R.string.analytics_tod_night)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isBest) RatingEasyColor.copy(alpha = 0.08f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                )
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = windowLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isBest) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = RatingEasyColor.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.analytics_tod_best_badge),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = RatingEasyColor,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (w.totalReviews > 0) "${w.recallPercent.roundToInt()}%" else "—",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isBest) RatingEasyColor else MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { if (w.totalReviews > 0) (w.recallPercent.toFloat() / 100f).coerceIn(0f, 1f) else 0f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (isBest) RatingEasyColor else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.analytics_tod_reviews_fmt, w.totalReviews),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 5. Overdue Debt & Backlog Aging
 */
@Composable
fun OverdueBacklogCard(data: OverdueBacklogData) {
    val tokens = LocalSpacedRepTokens.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("analytics_card_overdue_debt"),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.HourglassTop,
                    contentDescription = null,
                    tint = if (data.totalOverdue > 0) tokens.overdueColor else tokens.completedColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.analytics_debt_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = stringResource(R.string.analytics_debt_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (data.totalOverdue == 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.completedColor.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(R.string.analytics_debt_zero_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = tokens.completedColor
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.analytics_debt_zero_desc),
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.overdueColor.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, tokens.overdueColor.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(R.string.analytics_debt_total_fmt, data.totalOverdue),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = tokens.overdueColor
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(
                                R.string.analytics_debt_catchup_fmt,
                                data.suggestedCatchUpDays,
                                data.extraReviewsPerDay
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val maxBucket = data.totalOverdue.coerceAtLeast(1)
                    data.buckets.forEach { b ->
                        val label = when (b.group) {
                            BacklogAgeGroup.ONE_TO_THREE -> stringResource(R.string.analytics_debt_1_3)
                            BacklogAgeGroup.FOUR_TO_SEVEN -> stringResource(R.string.analytics_debt_4_7)
                            BacklogAgeGroup.EIGHT_TO_FOURTEEN -> stringResource(R.string.analytics_debt_8_14)
                            BacklogAgeGroup.FIFTEEN_PLUS -> stringResource(R.string.analytics_debt_15_plus)
                        }
                        val barTint = when (b.group) {
                            BacklogAgeGroup.ONE_TO_THREE -> RatingHardColor
                            BacklogAgeGroup.FOUR_TO_SEVEN -> tokens.overdueColor
                            BacklogAgeGroup.EIGHT_TO_FOURTEEN -> RatingAgainColor
                            BacklogAgeGroup.FIFTEEN_PLUS -> MaterialTheme.colorScheme.error
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1.3f)
                            )
                            LinearProgressIndicator(
                                progress = { (b.count.toFloat() / maxBucket).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = barTint,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${b.count}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.widthIn(min = 24.dp),
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 6. Intake vs. Graduation Velocity (Last 30 Days)
 */
@Composable
fun IntakeVsGraduationCard(data: IntakeVsGraduationData) {
    val tokens = LocalSpacedRepTokens.current
    val intakeColor = MaterialTheme.colorScheme.primary
    val gradColor = tokens.completedColor

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("analytics_card_intake_graduation"),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Text(
                text = stringResource(R.string.analytics_velocity_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = stringResource(R.string.analytics_velocity_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (!data.hasSufficientHistory) {
                Text(
                    text = stringResource(R.string.analytics_velocity_empty),
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                val maxVal = maxOf(data.newTopics30d, data.graduatedTopics30d, 1)
                VelocityBarRow(
                    label = stringResource(R.string.analytics_velocity_new_label),
                    value = data.newTopics30d,
                    maxValue = maxVal,
                    color = intakeColor
                )
                Spacer(modifier = Modifier.height(10.dp))
                VelocityBarRow(
                    label = stringResource(R.string.analytics_velocity_grad_label),
                    value = data.graduatedTopics30d,
                    maxValue = maxVal,
                    color = gradColor
                )

                if (data.ratioWarning) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RatingHardColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, RatingHardColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = RatingHardColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.analytics_velocity_warning),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VelocityBarRow(
    label: String,
    value: Int,
    maxValue: Int,
    color: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$value",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = color
                )
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
        ) {
            drawRoundRect(
                color = color.copy(alpha = 0.14f),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            if (value > 0) {
                val w = (size.width * (value.toFloat() / maxValue)).coerceAtLeast(12.dp.toPx())
                drawRoundRect(
                    color = color,
                    topLeft = Offset.Zero,
                    size = Size(w, size.height),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
    }
}

/**
 * 7. Study Session Depth (> 30m break starts new session)
 */
@Composable
fun StudySessionDepthCard(data: StudySessionDepthData) {
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("analytics_card_session_depth"),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.analytics_session_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = stringResource(R.string.analytics_session_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (data.totalSessions == 0 && data.sessionsThisWeek == 0) {
                Text(
                    text = stringResource(R.string.analytics_session_empty),
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                val stats = listOf(
                    Triple(
                        stringResource(R.string.analytics_session_avg),
                        String.format(Locale.getDefault(), "%.1f", data.averageReviewsPerSession),
                        MaterialTheme.colorScheme.primary
                    ),
                    Triple(
                        stringResource(R.string.analytics_session_longest),
                        "${data.longestSessionReviews}",
                        RatingEasyColor
                    ),
                    Triple(
                        stringResource(R.string.analytics_session_week),
                        "${data.sessionsThisWeek}",
                        MaterialTheme.colorScheme.secondary
                    )
                )
                if (adaptive.isNarrowPhone && adaptive.isExtremeFontScale) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        stats.forEach { (title, valStr, tint) ->
                            SessionMetricPill(title, valStr, tint, Modifier.fillMaxWidth())
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        stats.forEach { (title, valStr, tint) ->
                            SessionMetricPill(title, valStr, tint, Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionMetricPill(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.08f)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = tint
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
