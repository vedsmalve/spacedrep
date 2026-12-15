package com.spacedrep.app.service.widget

import com.spacedrep.app.domain.model.Topic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class WidgetDueCalculatorTest {

    private val zoneId = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 12, 10)

    private fun epochOn(date: LocalDate, hour: Int = 12): Long =
        date.atTime(hour, 0).atZone(zoneId).toInstant().toEpochMilli()

    @Test
    fun testEmptyTopicsProducesEmptyZeroSummary() {
        val summary = WidgetDueCalculator.calculate(emptyList(), zoneId = zoneId, todayLocal = today)
        assertEquals(today.toString(), summary.dateIso)
        assertEquals(0, summary.totalDueCount)
        assertEquals(0, summary.totalOverdueCount)
        assertTrue(summary.projectCounts.isEmpty())
    }

    @Test
    fun testGroupsDueAndOverdueCountsByProjectAndExcludesFutureAndZeroProjects() {
        val topics = listOf(
            Topic(id = "1", name = "Fundamental Rights", project = "Polity", nextPracticeDate = epochOn(today)),
            Topic(id = "2", name = "Parliament", project = "Polity", nextPracticeDate = epochOn(today.minusDays(2))),
            Topic(id = "3", name = "Photosynthesis", project = "Science", nextPracticeDate = epochOn(today)),
            // Future topic inside History -> History has 0 due today, must be omitted from widget rows
            Topic(id = "4", name = "Ashoka", project = "History", nextPracticeDate = epochOn(today.plusDays(1))),
            // Uncategorized / blank project -> falls back to "General"
            Topic(id = "5", name = "Quick Note", project = "  ", nextPracticeDate = epochOn(today.minusDays(1)))
        )

        val summary = WidgetDueCalculator.calculate(
            topics = topics,
            defaultProjectLabel = "General",
            zoneId = zoneId,
            todayLocal = today
        )

        assertEquals(4, summary.totalDueCount)
        assertEquals(2, summary.totalOverdueCount)
        assertEquals(3, summary.projectCounts.size)

        // Sorted descending by dueCount, then alphabetically
        assertEquals("Polity", summary.projectCounts[0].projectKey)
        assertEquals(2, summary.projectCounts[0].dueCount)
        assertEquals(1, summary.projectCounts[0].overdueCount)

        assertEquals(null, summary.projectCounts[1].projectKey)
        assertEquals("General", summary.projectCounts[1].displayName)
        assertEquals(1, summary.projectCounts[1].dueCount)

        assertEquals("Science", summary.projectCounts[2].projectKey)
        assertEquals(1, summary.projectCounts[2].dueCount)
    }

    @Test
    fun testDateRolloverDetectionDetectsMidnightChangeSafely() {
        assertFalse(WidgetDueCalculator.hasDateRolledOver(null, today))
        assertFalse(WidgetDueCalculator.hasDateRolledOver("", today))
        assertFalse(WidgetDueCalculator.hasDateRolledOver(today.toString(), today))
        assertTrue(WidgetDueCalculator.hasDateRolledOver(today.minusDays(1).toString(), today))
    }
}
