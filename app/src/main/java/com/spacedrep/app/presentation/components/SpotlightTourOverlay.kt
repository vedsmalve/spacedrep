package com.spacedrep.app.presentation.components

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.spacedrep.app.R
import com.spacedrep.app.core.theme.*
import com.spacedrep.app.presentation.localization.labelResId
import com.spacedrep.app.core.algorithm.Rating
import kotlin.math.roundToInt

enum class TourStep(
    val stepIndex: Int,
    val targetKey: String,
    val requiredPagerPage: Int,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int
) {
    HOME_DASHBOARD(
        stepIndex = 0,
        targetKey = "tour_home_dashboard",
        requiredPagerPage = 0,
        titleRes = R.string.tour_step_1_title,
        descriptionRes = R.string.tour_step_1_desc
    ),
    CREATE_PROJECT(
        stepIndex = 1,
        targetKey = "tour_create_project",
        requiredPagerPage = 1,
        titleRes = R.string.tour_step_2_title,
        descriptionRes = R.string.tour_step_2_desc
    ),
    ADD_TOPIC(
        stepIndex = 2,
        targetKey = "tour_add_topic",
        requiredPagerPage = 1,
        titleRes = R.string.tour_step_3_title,
        descriptionRes = R.string.tour_step_3_desc
    ),
    RATE_REVIEW(
        stepIndex = 3,
        targetKey = "tour_rate_review",
        requiredPagerPage = 0,
        titleRes = R.string.tour_step_4_title,
        descriptionRes = R.string.tour_step_4_desc
    ),
    ANALYTICS(
        stepIndex = 4,
        targetKey = "tour_analytics",
        requiredPagerPage = 2,
        titleRes = R.string.tour_step_5_title,
        descriptionRes = R.string.tour_step_5_desc
    ),
    SETTINGS(
        stepIndex = 5,
        targetKey = "tour_settings",
        requiredPagerPage = 3,
        titleRes = R.string.tour_step_6_title,
        descriptionRes = R.string.tour_step_6_desc
    )
}

@Stable
class TourTargetRegistry {
    var rootOriginWindowPx by mutableStateOf(Offset.Zero)
    private val targets = mutableStateMapOf<String, Rect>()

    fun updateTarget(key: String, windowBounds: Rect) {
        if (windowBounds.width <= 0f || windowBounds.height <= 0f) return
        val prev = targets[key]
        if (prev == null ||
            kotlin.math.abs(prev.left - windowBounds.left) > 2f ||
            kotlin.math.abs(prev.top - windowBounds.top) > 2f ||
            kotlin.math.abs(prev.right - windowBounds.right) > 2f ||
            kotlin.math.abs(prev.bottom - windowBounds.bottom) > 2f
        ) {
            targets[key] = windowBounds
        }
    }

    fun getRelativeRect(key: String): Rect? {
        val raw = targets[key] ?: return null
        return raw.translate(-rootOriginWindowPx.x, -rootOriginWindowPx.y)
    }
}

val LocalTourRegistry = staticCompositionLocalOf<TourTargetRegistry?> { null }

@Composable
fun Modifier.tourTarget(step: TourStep): Modifier {
    val registry = LocalTourRegistry.current ?: return this
    return this.onGloballyPositioned { coords ->
        if (coords.isAttached) {
            registry.updateTarget(step.targetKey, coords.boundsInWindow())
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpotlightTourOverlay(
    stepIndex: Int,
    registry: TourTargetRegistry,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    val steps = TourStep.entries
    val step = steps[stepIndex.coerceIn(0, steps.lastIndex)]
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val density = LocalDensity.current

    val rawTargetRect = registry.getRelativeRect(step.targetKey)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("spotlight_tour_overlay")
    ) {
        val rootWidthPx = with(density) { maxWidth.toPx() }
        val rootHeightPx = with(density) { maxHeight.toPx() }
        val safeTopPx = with(density) {
            WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding().toPx()
        }
        val safeBottomPx = with(density) {
            WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding().toPx()
        }
        val safeStartPx = with(density) { 14.dp.toPx() }
        val cutoutPaddingPx = with(density) { 8.dp.toPx() }

        val targetRect = remember(rawTargetRect, rootWidthPx, rootHeightPx) {
            if (rawTargetRect != null) {
                Rect(
                    left = (rawTargetRect.left - cutoutPaddingPx).coerceIn(4f, rootWidthPx - 24f),
                    top = (rawTargetRect.top - cutoutPaddingPx).coerceIn(4f, rootHeightPx - 24f),
                    right = (rawTargetRect.right + cutoutPaddingPx).coerceIn(24f, rootWidthPx - 4f),
                    bottom = (rawTargetRect.bottom + cutoutPaddingPx).coerceIn(24f, rootHeightPx - 4f)
                )
            } else {
                // Graceful fallback rect centered nicely when a target hasn't measured yet
                Rect(
                    left = rootWidthPx * 0.15f,
                    top = rootHeightPx * 0.22f,
                    right = rootWidthPx * 0.85f,
                    bottom = rootHeightPx * 0.42f
                )
            }
        }

        val animatedRect by animateRectAsState(
            targetValue = targetRect,
            animationSpec = tween(durationMillis = if (tokens.reducedAnimations) 0 else 280),
            label = "tourSpotlight"
        )

        val ringColor = MaterialTheme.colorScheme.primary
        val highlightAccent = Color(0xFF38BDF8)

        // Intercept clicks outside tooltip so underlying buttons aren't triggered inadvertently
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            ) {
                drawRect(color = Color.Black.copy(alpha = 0.72f))
                val cornerPx = 18.dp.toPx()
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(animatedRect.left, animatedRect.top),
                    size = Size(animatedRect.width, animatedRect.height),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear
                )
                drawRoundRect(
                    color = highlightAccent,
                    topLeft = Offset(animatedRect.left, animatedRect.top),
                    size = Size(animatedRect.width, animatedRect.height),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }

        // Compute tooltip card placement above or below the spotlight cleanly within safe bounds
        val spaceAbove = (animatedRect.top - safeTopPx - 12f).coerceAtLeast(0f)
        val spaceBelow = (rootHeightPx - safeBottomPx - animatedRect.bottom - 12f).coerceAtLeast(0f)
        val placeBelow = spaceBelow >= 210f || spaceBelow >= spaceAbove

        val maxCardWidth = minOf(380.dp, maxWidth - 28.dp)
        val maxCardWidthPx = with(density) { maxCardWidth.toPx() }
        val desiredLeftPx = (animatedRect.center.x - maxCardWidthPx / 2f)
            .coerceIn(safeStartPx, (rootWidthPx - maxCardWidthPx - safeStartPx).coerceAtLeast(safeStartPx))

        val approxCardHeightPx = with(density) { 230.dp.toPx() }
        val gapPx = with(density) { 14.dp.toPx() }
        val desiredTopPx = if (placeBelow) {
            (animatedRect.bottom + gapPx).coerceIn(
                safeTopPx + 8f,
                (rootHeightPx - safeBottomPx - approxCardHeightPx).coerceAtLeast(safeTopPx + 8f)
            )
        } else {
            (animatedRect.top - gapPx - approxCardHeightPx).coerceIn(
                safeTopPx + 8f,
                (rootHeightPx - safeBottomPx - approxCardHeightPx).coerceAtLeast(safeTopPx + 8f)
            )
        }

        val maxTooltipScrollHeight = (maxHeight * 0.48f).coerceIn(180.dp, 360.dp)

        Surface(
            modifier = Modifier
                .width(maxCardWidth)
                .offset { IntOffset(desiredLeftPx.roundToInt(), desiredTopPx.roundToInt()) }
                .testTag("tour_tooltip_card"),
            shape = RoundedCornerShape(tokens.cardCornerRadius + 4.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, ringColor.copy(alpha = 0.45f)),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = maxTooltipScrollHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ringColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = stringResource(R.string.tour_step_counter, stepIndex + 1, steps.size),
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("tour_step_badge"),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = ringColor
                            )
                        )
                    }

                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("tour_skip_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.action_skip_tour),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(step.titleRes),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(step.descriptionRes),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )

                if (step == TourStep.RATE_REVIEW) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Rating.AGAIN to RatingAgainColor,
                            Rating.HARD to RatingHardColor,
                            Rating.GOOD to RatingGoodColor,
                            Rating.EASY to RatingEasyColor
                        ).forEach { (r, col) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(col.copy(alpha = 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = stringResource(r.labelResId),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = col,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        steps.forEachIndexed { idx, _ ->
                            Box(
                                modifier = Modifier
                                    .size(if (idx == stepIndex) 16.dp else 6.dp, 6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        if (idx == stepIndex) ringColor else ringColor.copy(alpha = 0.25f)
                                    )
                            )
                        }
                    }

                    Button(
                        onClick = onNext,
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("tour_next_btn"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (stepIndex >= steps.lastIndex) {
                                stringResource(R.string.action_finish)
                            } else {
                                stringResource(R.string.action_next)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
