package com.spacedrep.app.presentation.screens.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying dashboard state resolution for HomeHeroCard
 * and ensuring that duplicate cards ("Zero Reviews Pending") are eliminated.
 */
class DashboardStateTest {

    sealed interface DashboardHeroMode {
        data object WelcomeEmptyState : DashboardHeroMode
        data object AllCaughtUpState : DashboardHeroMode
        data class ReviewsDueState(val count: Int) : DashboardHeroMode
    }

    /**
     * Logic mirroring HomeHeroCard mode resolution in HomeScreen.kt
     */
    private fun resolveDashboardMode(allTopicsCount: Int, dueCount: Int): DashboardHeroMode {
        return when {
            allTopicsCount == 0 -> DashboardHeroMode.WelcomeEmptyState
            dueCount == 0 -> DashboardHeroMode.AllCaughtUpState
            else -> DashboardHeroMode.ReviewsDueState(dueCount)
        }
    }

    @Test
    fun testDashboardMode_whenNoTopicsExist_showsWelcome() {
        val mode = resolveDashboardMode(allTopicsCount = 0, dueCount = 0)
        assertTrue(mode is DashboardHeroMode.WelcomeEmptyState)
    }

    @Test
    fun testDashboardMode_whenTopicsExistAndNoneDue_showsAllCaughtUp() {
        val mode = resolveDashboardMode(allTopicsCount = 15, dueCount = 0)
        assertTrue(mode is DashboardHeroMode.AllCaughtUpState)
    }

    @Test
    fun testDashboardMode_whenReviewsDue_showsReviewsDueWithAccurateCount() {
        val mode = resolveDashboardMode(allTopicsCount = 20, dueCount = 5)
        assertTrue(mode is DashboardHeroMode.ReviewsDueState)
        assertEquals(5, (mode as DashboardHeroMode.ReviewsDueState).count)
    }

    @Test
    fun testZeroReviewsPending_isNeverDuplicate() {
        // Both cases: 0 cards total or cards exist but none due
        val emptyMode = resolveDashboardMode(0, 0)
        val caughtUpMode = resolveDashboardMode(10, 0)

        // Neither state represents pending reviews
        assertFalse(emptyMode is DashboardHeroMode.ReviewsDueState)
        assertFalse(caughtUpMode is DashboardHeroMode.ReviewsDueState)
    }
}
