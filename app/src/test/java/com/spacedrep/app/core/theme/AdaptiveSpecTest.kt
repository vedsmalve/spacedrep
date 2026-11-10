package com.spacedrep.app.core.theme

import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveSpecTest {

    @Test
    fun testWidthSizeClassBreakpointsCoverAllFiveTiers() {
        assertEquals(SpacedRepWidthClass.COMPACT, SpacedRepAdaptiveInfo.calculate(320.dp, 640.dp).widthClass)
        assertEquals(SpacedRepWidthClass.COMPACT, SpacedRepAdaptiveInfo.calculate(360.dp, 800.dp).widthClass)
        assertEquals(SpacedRepWidthClass.COMPACT, SpacedRepWidthClass.COMPACT.also {
            assertEquals(it, SpacedRepAdaptiveInfo.calculate(599.dp, 900.dp).widthClass)
        })

        assertEquals(SpacedRepWidthClass.MEDIUM, SpacedRepAdaptiveInfo.calculate(600.dp, 900.dp).widthClass)
        assertEquals(SpacedRepWidthClass.MEDIUM, SpacedRepAdaptiveInfo.calculate(839.dp, 900.dp).widthClass)

        assertEquals(SpacedRepWidthClass.EXPANDED, SpacedRepAdaptiveInfo.calculate(840.dp, 700.dp).widthClass)
        assertEquals(SpacedRepWidthClass.EXPANDED, SpacedRepAdaptiveInfo.calculate(1199.dp, 800.dp).widthClass)

        assertEquals(SpacedRepWidthClass.LARGE, SpacedRepAdaptiveInfo.calculate(1200.dp, 900.dp).widthClass)
        assertEquals(SpacedRepWidthClass.LARGE, SpacedRepAdaptiveInfo.calculate(1599.dp, 1000.dp).widthClass)

        assertEquals(SpacedRepWidthClass.EXTRA_LARGE, SpacedRepAdaptiveInfo.calculate(1600.dp, 1000.dp).widthClass)
        assertEquals(SpacedRepWidthClass.EXTRA_LARGE, SpacedRepAdaptiveInfo.calculate(1920.dp, 1080.dp).widthClass)
    }

    @Test
    fun testNavigationChromeAndHeightClassSelection() {
        val narrowPhone = SpacedRepAdaptiveInfo.calculate(320.dp, 640.dp)
        assertTrue(narrowPhone.isNarrowPhone)
        assertFalse(narrowPhone.useNavigationRail)
        assertFalse(narrowPhone.useTwoPane)
        assertEquals(SpacedRepHeightClass.MEDIUM, narrowPhone.heightClass)

        val standardPhonePortrait = SpacedRepAdaptiveInfo.calculate(360.dp, 800.dp)
        assertFalse(standardPhonePortrait.isNarrowPhone)
        assertFalse(standardPhonePortrait.useNavigationRail)
        assertFalse(standardPhonePortrait.useTwoPane)

        val compactPhoneLandscape = SpacedRepAdaptiveInfo.calculate(720.dp, 360.dp)
        assertTrue(compactPhoneLandscape.isCompactHeight)
        assertTrue(compactPhoneLandscape.isLandscapeCompact)
        assertTrue(compactPhoneLandscape.useNavigationRail)
        assertTrue(compactPhoneLandscape.useTwoPane)

        val expandedTablet = SpacedRepAdaptiveInfo.calculate(1024.dp, 768.dp)
        assertTrue(expandedTablet.useNavigationRail)
        assertTrue(expandedTablet.useTwoPane)
        assertEquals(SpacedRepHeightClass.MEDIUM, expandedTablet.heightClass)

        val largeDisplay = SpacedRepAdaptiveInfo.calculate(1280.dp, 960.dp)
        assertEquals(SpacedRepHeightClass.EXPANDED, largeDisplay.heightClass)
        assertTrue(largeDisplay.isLargeOrLarger)
        assertTrue(largeDisplay.useTwoPane)
    }

    @Test
    fun testFoldableBookAndTabletopPosturesAndHingeBounds() {
        val bookFold = FoldingFeatureInfo(
            isHalfOpened = true,
            isHorizontal = false,
            isSeparating = true,
            boundsDp = DpRect(left = 370.dp, top = 0.dp, right = 390.dp, bottom = 840.dp)
        )
        val bookInfo = SpacedRepAdaptiveInfo.calculate(760.dp, 840.dp, foldFeature = bookFold)
        assertEquals(FoldablePosture.BOOK, bookInfo.posture)
        assertTrue(bookInfo.isVerticalSeparatingHinge)
        assertTrue(bookInfo.useTwoPane)
        assertFalse(bookInfo.useTabletopSplit)
        assertEquals(370.dp, bookInfo.hingeStartDp)
        assertEquals(20.dp, bookInfo.hingeThicknessDp)

        val tabletopFold = FoldingFeatureInfo(
            isHalfOpened = true,
            isHorizontal = true,
            isSeparating = true,
            boundsDp = DpRect(left = 0.dp, top = 410.dp, right = 720.dp, bottom = 434.dp)
        )
        val tabletopInfo = SpacedRepAdaptiveInfo.calculate(720.dp, 840.dp, foldFeature = tabletopFold)
        assertEquals(FoldablePosture.TABLETOP, tabletopInfo.posture)
        assertTrue(tabletopInfo.isHorizontalSeparatingHinge)
        assertTrue(tabletopInfo.useTabletopSplit)
        assertEquals(410.dp, tabletopInfo.hingeStartDp)
        assertEquals(24.dp, tabletopInfo.hingeThicknessDp)
    }

    @Test
    fun testFontScaleCombinations() {
        val normal = SpacedRepAdaptiveInfo.calculate(360.dp, 800.dp, systemFontScale = 1.0f, appFontScaleMultiplier = 1.0f)
        assertFalse(normal.isHighFontScale)
        assertFalse(normal.isExtremeFontScale)

        val scale130 = SpacedRepAdaptiveInfo.calculate(360.dp, 800.dp, systemFontScale = 1.3f, appFontScaleMultiplier = 1.0f)
        assertTrue(scale130.isHighFontScale)
        assertFalse(scale130.isExtremeFontScale)

        val scale150PlusInApp = SpacedRepAdaptiveInfo.calculate(320.dp, 640.dp, systemFontScale = 1.3f, appFontScaleMultiplier = 1.24f)
        assertTrue(scale150PlusInApp.isHighFontScale)
        assertTrue(scale150PlusInApp.isExtremeFontScale)
        assertEquals(1.612f, scale150PlusInApp.effectiveFontScale, 0.001f)
    }
}
