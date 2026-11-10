package com.spacedrep.app.core.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo

enum class SpacedRepWidthClass {
    COMPACT,      // < 600dp
    MEDIUM,       // 600dp - 839dp
    EXPANDED,     // 840dp - 1199dp
    LARGE,        // 1200dp - 1599dp
    EXTRA_LARGE   // >= 1600dp
}

enum class SpacedRepHeightClass {
    COMPACT,      // < 480dp
    MEDIUM,       // 480dp - 899dp
    EXPANDED      // >= 900dp
}

enum class FoldablePosture {
    FLAT,
    TABLETOP,     // HALF_OPENED + HORIZONTAL hinge
    BOOK          // HALF_OPENED + VERTICAL hinge
}

@Immutable
data class SpacedRepAdaptiveInfo(
    val windowWidthDp: Dp = 360.dp,
    val windowHeightDp: Dp = 800.dp,
    val widthClass: SpacedRepWidthClass = SpacedRepWidthClass.COMPACT,
    val heightClass: SpacedRepHeightClass = SpacedRepHeightClass.MEDIUM,
    val posture: FoldablePosture = FoldablePosture.FLAT,
    val hasFoldFeature: Boolean = false,
    val isSeparatingHinge: Boolean = false,
    val isVerticalHinge: Boolean = false,
    val isHorizontalHinge: Boolean = false,
    val hingeStartDp: Dp = 0.dp,
    val hingeThicknessDp: Dp = 0.dp,
    val hingeBoundsDp: DpRect = DpRect(0.dp, 0.dp, 0.dp, 0.dp),
    val rootOriginWindowPx: Offset = Offset.Zero,
    val systemFontScale: Float = 1.0f,
    val appFontScaleMultiplier: Float = 1.0f,
    val m3WindowSizeClass: WindowSizeClass? = null
) {
    val isNarrowPhone: Boolean get() = windowWidthDp < 360.dp
    val isCompactWidth: Boolean get() = widthClass == SpacedRepWidthClass.COMPACT
    val isMediumOrLarger: Boolean get() = widthClass.ordinal >= SpacedRepWidthClass.MEDIUM.ordinal
    val isExpandedOrLarger: Boolean get() = widthClass.ordinal >= SpacedRepWidthClass.EXPANDED.ordinal
    val isLargeOrLarger: Boolean get() = widthClass.ordinal >= SpacedRepWidthClass.LARGE.ordinal
    val isExtraLarge: Boolean get() = widthClass == SpacedRepWidthClass.EXTRA_LARGE

    val isCompactHeight: Boolean get() = heightClass == SpacedRepHeightClass.COMPACT
    val isLandscape: Boolean get() = windowWidthDp > windowHeightDp
    val isLandscapeCompact: Boolean get() = isLandscape && isCompactHeight

    val effectiveFontScale: Float get() = systemFontScale * appFontScaleMultiplier
    val isHighFontScale: Boolean get() = effectiveFontScale >= 1.30f
    val isExtremeFontScale: Boolean get() = effectiveFontScale >= 1.50f

    val useNavigationRail: Boolean
        get() = isMediumOrLarger || isLandscapeCompact

    val useTwoPane: Boolean
        get() = (isVerticalSeparatingHinge && windowWidthDp >= 520.dp && windowHeightDp >= 320.dp) ||
            (isExpandedOrLarger && windowHeightDp >= 320.dp) ||
            (isLandscape && windowWidthDp >= 680.dp && windowHeightDp >= 340.dp)

    val useTabletopSplit: Boolean
        get() = posture == FoldablePosture.TABLETOP && isHorizontalSeparatingHinge && windowHeightDp >= 480.dp

    val isVerticalSeparatingHinge: Boolean
        get() = hasFoldFeature && isSeparatingHinge && isVerticalHinge && hingeThicknessDp >= 0.dp

    val isHorizontalSeparatingHinge: Boolean
        get() = hasFoldFeature && isSeparatingHinge && isHorizontalHinge && hingeThicknessDp >= 0.dp

    val maxSingleColumnWidth: Dp
        get() = when (widthClass) {
            SpacedRepWidthClass.COMPACT -> windowWidthDp
            SpacedRepWidthClass.MEDIUM -> 720.dp
            SpacedRepWidthClass.EXPANDED -> 840.dp
            SpacedRepWidthClass.LARGE -> 920.dp
            SpacedRepWidthClass.EXTRA_LARGE -> 980.dp
        }

    val maxMultiPaneWidth: Dp
        get() = when (widthClass) {
            SpacedRepWidthClass.COMPACT -> windowWidthDp
            SpacedRepWidthClass.MEDIUM -> 820.dp
            SpacedRepWidthClass.EXPANDED -> 1140.dp
            SpacedRepWidthClass.LARGE -> 1360.dp
            SpacedRepWidthClass.EXTRA_LARGE -> 1520.dp
        }

    val horizontalGutter: Dp
        get() = when (widthClass) {
            SpacedRepWidthClass.COMPACT -> if (isNarrowPhone) 12.dp else 16.dp
            SpacedRepWidthClass.MEDIUM -> 20.dp
            SpacedRepWidthClass.EXPANDED -> 24.dp
            SpacedRepWidthClass.LARGE, SpacedRepWidthClass.EXTRA_LARGE -> 28.dp
        }

    val paneGap: Dp
        get() = when (widthClass) {
            SpacedRepWidthClass.COMPACT -> 12.dp
            SpacedRepWidthClass.MEDIUM -> 16.dp
            SpacedRepWidthClass.EXPANDED -> 20.dp
            SpacedRepWidthClass.LARGE, SpacedRepWidthClass.EXTRA_LARGE -> 24.dp
        }

    companion object {
        fun calculate(
            widthDp: Dp,
            heightDp: Dp,
            systemFontScale: Float = 1.0f,
            appFontScaleMultiplier: Float = 1.0f,
            foldFeature: FoldingFeatureInfo? = null,
            m3WindowSizeClass: WindowSizeClass? = null,
            rootOriginWindowPx: Offset = Offset.Zero
        ): SpacedRepAdaptiveInfo {
            val widthClass = when {
                widthDp < 600.dp -> SpacedRepWidthClass.COMPACT
                widthDp < 840.dp -> SpacedRepWidthClass.MEDIUM
                widthDp < 1200.dp -> SpacedRepWidthClass.EXPANDED
                widthDp < 1600.dp -> SpacedRepWidthClass.LARGE
                else -> SpacedRepWidthClass.EXTRA_LARGE
            }
            val heightClass = when {
                heightDp < 480.dp -> SpacedRepHeightClass.COMPACT
                heightDp < 900.dp -> SpacedRepHeightClass.MEDIUM
                else -> SpacedRepHeightClass.EXPANDED
            }

            val posture = when {
                foldFeature == null -> FoldablePosture.FLAT
                foldFeature.isHalfOpened && foldFeature.isHorizontal -> FoldablePosture.TABLETOP
                foldFeature.isHalfOpened && !foldFeature.isHorizontal -> FoldablePosture.BOOK
                else -> FoldablePosture.FLAT
            }

            val hingeStart = when {
                foldFeature == null -> 0.dp
                foldFeature.isHorizontal -> foldFeature.boundsDp.top
                else -> foldFeature.boundsDp.left
            }.coerceAtLeast(0.dp)

            val hingeThickness = when {
                foldFeature == null -> 0.dp
                foldFeature.isHorizontal -> foldFeature.boundsDp.bottom - foldFeature.boundsDp.top
                else -> foldFeature.boundsDp.right - foldFeature.boundsDp.left
            }.coerceAtLeast(0.dp)

            return SpacedRepAdaptiveInfo(
                windowWidthDp = widthDp,
                windowHeightDp = heightDp,
                widthClass = widthClass,
                heightClass = heightClass,
                posture = posture,
                hasFoldFeature = foldFeature != null,
                isSeparatingHinge = foldFeature?.isSeparating == true,
                isVerticalHinge = foldFeature?.let { !it.isHorizontal } == true,
                isHorizontalHinge = foldFeature?.isHorizontal == true,
                hingeStartDp = hingeStart,
                hingeThicknessDp = hingeThickness,
                hingeBoundsDp = foldFeature?.boundsDp ?: DpRect(0.dp, 0.dp, 0.dp, 0.dp),
                rootOriginWindowPx = rootOriginWindowPx,
                systemFontScale = systemFontScale,
                appFontScaleMultiplier = appFontScaleMultiplier,
                m3WindowSizeClass = m3WindowSizeClass
            )
        }
    }
}

@Immutable
data class FoldingFeatureInfo(
    val isHalfOpened: Boolean,
    val isHorizontal: Boolean,
    val isSeparating: Boolean,
    val boundsDp: DpRect
)

val LocalSpacedRepAdaptiveInfo = compositionLocalOf { SpacedRepAdaptiveInfo() }

@Composable
fun ProvideSpacedRepAdaptiveInfo(
    appFontScaleMultiplier: Float = 1.0f,
    forcedFoldingFeature: FoldingFeatureInfo? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val density = LocalDensity.current

    // Collect Jetpack Material 3 Adaptive info (window size class & posture)
    val m3AdaptiveInfo: WindowAdaptiveInfo? = runCatching {
        currentWindowAdaptiveInfo()
    }.getOrNull()

    // Collect Jetpack WindowManager WindowLayoutInfo for live foldable state changes
    var layoutInfo by remember(activity) { mutableStateOf<WindowLayoutInfo?>(null) }
    LaunchedEffect(activity) {
        if (activity != null) {
            runCatching {
                WindowInfoTracker.getOrCreate(activity)
                    .windowLayoutInfo(activity)
                    .collect { layoutInfo = it }
            }
        }
    }

    var rootWindowOffsetX by remember { mutableFloatStateOf(0f) }
    var rootWindowOffsetY by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInWindow()
                rootWindowOffsetX = pos.x
                rootWindowOffsetY = pos.y
            }
    ) {
        val rawFold = layoutInfo?.displayFeatures?.filterIsInstance<FoldingFeature>()?.firstOrNull()
        val computedFold = forcedFoldingFeature ?: rawFold?.let { fold ->
            val boundsDp = with(density) {
                DpRect(
                    left = (fold.bounds.left - rootWindowOffsetX).coerceAtLeast(0f).toDp(),
                    top = (fold.bounds.top - rootWindowOffsetY).coerceAtLeast(0f).toDp(),
                    right = (fold.bounds.right - rootWindowOffsetX).coerceAtLeast(0f).toDp(),
                    bottom = (fold.bounds.bottom - rootWindowOffsetY).coerceAtLeast(0f).toDp()
                )
            }
            FoldingFeatureInfo(
                isHalfOpened = fold.state == FoldingFeature.State.HALF_OPENED,
                isHorizontal = fold.orientation == FoldingFeature.Orientation.HORIZONTAL,
                isSeparating = fold.isSeparating,
                boundsDp = boundsDp
            )
        }

        val rootOriginPx = Offset(rootWindowOffsetX, rootWindowOffsetY)
        val adaptiveInfo = remember(
            maxWidth,
            maxHeight,
            density.fontScale,
            appFontScaleMultiplier,
            computedFold,
            m3AdaptiveInfo,
            rootOriginPx
        ) {
            SpacedRepAdaptiveInfo.calculate(
                widthDp = maxWidth,
                heightDp = maxHeight,
                systemFontScale = density.fontScale,
                appFontScaleMultiplier = appFontScaleMultiplier,
                foldFeature = computedFold,
                m3WindowSizeClass = m3AdaptiveInfo?.windowSizeClass,
                rootOriginWindowPx = rootOriginPx
            )
        }

        CompositionLocalProvider(LocalSpacedRepAdaptiveInfo provides adaptiveInfo) {
            Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
