package com.spacedrep.app.presentation.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.spacedrep.app.R
import com.spacedrep.app.core.theme.LocalSpacedRepAdaptiveInfo
import com.spacedrep.app.core.theme.LocalSpacedRepTokens
import com.spacedrep.app.core.theme.SpacedRepAdaptiveInfo

@Composable
fun rememberConsumeHorizontalOverscroll(): NestedScrollConnection = remember {
    object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset = Offset(x = available.x, y = 0f)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun adaptiveTopBarInsets(): WindowInsets =
    TopAppBarDefaults.windowInsets.union(
        WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    )

@Composable
fun adaptiveScaffoldInsets(): WindowInsets =
    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)

@Composable
fun PaddingValues.contentPaddingWithBottomSpace(
    extraBottom: Dp = 16.dp
): PaddingValues {
    val dir = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(dir),
        end = calculateEndPadding(dir),
        top = 8.dp,
        bottom = calculateBottomPadding() + extraBottom
    )
}

/**
 * Wraps the child of an edge-to-edge Scaffold so top and horizontal system insets are applied cleanly
 * while allowing scrollable lists inside to draw beneath translucent bottom bars.
 */
@Composable
fun Modifier.adaptiveScaffoldContainer(
    innerPadding: PaddingValues,
    applyBottomPadding: Boolean = false
): Modifier {
    val dir = LocalLayoutDirection.current
    return this
        .fillMaxSize()
        .padding(
            top = innerPadding.calculateTopPadding(),
            start = innerPadding.calculateStartPadding(dir),
            end = innerPadding.calculateEndPadding(dir),
            bottom = if (applyBottomPadding) innerPadding.calculateBottomPadding() else 0.dp
        )
}

/**
 * Centers content cleanly on large displays up to a balanced max width without stretching edge-to-edge across giant tablets.
 */
@Composable
fun AdaptiveCenteredColumnBox(
    modifier: Modifier = Modifier,
    maxWidth: Dp? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val resolvedMax = maxWidth ?: adaptive.maxSingleColumnWidth
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = resolvedMax)
                .fillMaxSize(),
            content = content
        )
    }
}

/**
 * Responsive Two-Pane split supporting both standard Expanded/Medium-Landscape layouts and
 * Foldable separating hinges (book posture / dual pane) without placing UI across a hinge fold.
 */
@Composable
fun AdaptiveTwoPane(
    modifier: Modifier = Modifier,
    adaptiveInfo: SpacedRepAdaptiveInfo = LocalSpacedRepAdaptiveInfo.current,
    firstWeight: Float = 0.44f,
    secondWeight: Float = 0.56f,
    firstPane: @Composable BoxScope.() -> Unit,
    secondPane: @Composable BoxScope.() -> Unit
) {
    val maxContainerWidth = adaptiveInfo.maxMultiPaneWidth
    val density = LocalDensity.current
    val dir = LocalLayoutDirection.current
    var paneLeftInRootDp by remember { mutableStateOf(0.dp) }
    var paneWidthDp by remember { mutableStateOf(adaptiveInfo.windowWidthDp) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val relX = (coords.positionInWindow().x - adaptiveInfo.rootOriginWindowPx.x).coerceAtLeast(0f)
                with(density) {
                    paneLeftInRootDp = relX.toDp()
                    paneWidthDp = coords.size.width.toDp()
                }
            },
        contentAlignment = Alignment.TopCenter
    ) {
        val localHingeStart = if (dir == LayoutDirection.Rtl) {
            (paneLeftInRootDp + paneWidthDp) - adaptiveInfo.hingeBoundsDp.right
        } else {
            adaptiveInfo.hingeBoundsDp.left - paneLeftInRootDp
        }
        val hingeGap = (adaptiveInfo.hingeBoundsDp.right - adaptiveInfo.hingeBoundsDp.left).coerceAtLeast(16.dp)
        val remainingAfterHinge = paneWidthDp - localHingeStart - hingeGap

        if (adaptiveInfo.isVerticalSeparatingHinge && localHingeStart >= 180.dp && remainingAfterHinge >= 180.dp) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .width(localHingeStart)
                        .fillMaxHeight()
                        .testTag("twopane_first"),
                    content = firstPane
                )
                Spacer(modifier = Modifier.width(hingeGap))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("twopane_second"),
                    content = secondPane
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .widthIn(max = maxContainerWidth)
                    .fillMaxSize()
                    .padding(horizontal = adaptiveInfo.horizontalGutter),
                horizontalArrangement = Arrangement.spacedBy(adaptiveInfo.paneGap)
            ) {
                Box(
                    modifier = Modifier
                        .weight(firstWeight)
                        .fillMaxHeight()
                        .testTag("twopane_first"),
                    content = firstPane
                )
                Box(
                    modifier = Modifier
                        .weight(secondWeight)
                        .fillMaxHeight()
                        .testTag("twopane_second"),
                    content = secondPane
                )
            }
        }
    }
}

/**
 * Foldable Tabletop split: positions content above and below a horizontal separating hinge,
 * subtracting any top bar / system chrome offset above the pane so critical UI avoids straddling the fold.
 */
@Composable
fun AdaptiveTabletopSplit(
    modifier: Modifier = Modifier,
    adaptiveInfo: SpacedRepAdaptiveInfo = LocalSpacedRepAdaptiveInfo.current,
    topPane: @Composable BoxScope.() -> Unit,
    bottomPane: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    var paneTopInRootDp by remember { mutableStateOf(0.dp) }
    var paneHeightDp by remember { mutableStateOf(adaptiveInfo.windowHeightDp) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val relY = (coords.positionInWindow().y - adaptiveInfo.rootOriginWindowPx.y).coerceAtLeast(0f)
                with(density) {
                    paneTopInRootDp = relY.toDp()
                    paneHeightDp = coords.size.height.toDp()
                }
            }
    ) {
        val localHingeTop = adaptiveInfo.hingeBoundsDp.top - paneTopInRootDp
        val hingeGap = (adaptiveInfo.hingeBoundsDp.bottom - adaptiveInfo.hingeBoundsDp.top).coerceAtLeast(16.dp)
        val minPane = 120.dp
        val maxTop = (paneHeightDp - hingeGap - minPane).coerceAtLeast(minPane)
        val topHeight = localHingeTop.coerceIn(minPane, maxTop)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(topHeight)
                .testTag("tabletop_top_pane"),
            content = topPane
        )
        Spacer(modifier = Modifier.height(hingeGap))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("tabletop_bottom_pane"),
            content = bottomPane
        )
    }
}

/**
 * Height- and keyboard-aware TimePicker dialog. Automatically defaults to compact keyboard TimeInput
 * when vertical height is constrained (landscape phones, split-screen, or half-open tabletop)
 * while allowing manual toggle between analog dial and numeric input at all times.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveTimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    confirmLabel: String = stringResource(R.string.action_save),
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val tokens = LocalSpacedRepTokens.current
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false
    )
    var useCompactInput by rememberSaveable(adaptive.windowHeightDp < 520.dp) {
        mutableStateOf(adaptive.windowHeightDp < 520.dp)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                IconButton(
                    onClick = { useCompactInput = !useCompactInput },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (useCompactInput) Icons.Rounded.Schedule else Icons.Rounded.Keyboard,
                        contentDescription = if (useCompactInput) stringResource(R.string.cd_switch_clock_dial) else stringResource(R.string.cd_switch_text_input),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                if (useCompactInput) {
                    TimeInput(state = timePickerState)
                } else {
                    TimePicker(state = timePickerState)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(timePickerState.hour, timePickerState.minute) }) {
                Text(confirmLabel, fontWeight = FontWeight.Bold, color = tokens.palette.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
