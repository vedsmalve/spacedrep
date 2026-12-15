package com.spacedrep.app.service.widget

import androidx.compose.runtime.Immutable
import com.spacedrep.app.domain.model.Topic
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Immutable
data class ProjectDueCount(
    val projectKey: String?,
    val displayName: String,
    val dueCount: Int,
    val overdueCount: Int
)

@Immutable
data class WidgetDueSummary(
    val dateIso: String,
    val totalDueCount: Int,
    val totalOverdueCount: Int,
    val projectCounts: List<ProjectDueCount>
)

/**
 * Pure aggregation engine for the Home Screen Due Reviews Widget.
 * Uses local calendar date boundaries consistently with HomeScreen and TopicRepositoryImpl.
 */
object WidgetDueCalculator {

    fun calculate(
        topics: List<Topic>,
        defaultProjectLabel: String = "General",
        zoneId: ZoneId = ZoneId.systemDefault(),
        todayLocal: LocalDate = LocalDate.now(zoneId)
    ): WidgetDueSummary {
        if (topics.isEmpty()) {
            return WidgetDueSummary(
                dateIso = todayLocal.toString(),
                totalDueCount = 0,
                totalOverdueCount = 0,
                projectCounts = emptyList()
            )
        }

        val grouped = linkedMapOf<String?, MutableList<Pair<Boolean, Topic>>>()
        var totalDue = 0
        var totalOverdue = 0

        for (topic in topics) {
            val dueLocal = Instant.ofEpochMilli(topic.nextPracticeDate).atZone(zoneId).toLocalDate()
            if (!dueLocal.isAfter(todayLocal)) {
                val isOverdue = dueLocal.isBefore(todayLocal)
                totalDue++
                if (isOverdue) totalOverdue++
                val normalizedKey = topic.project?.trim()?.ifEmpty { null }
                grouped.getOrPut(normalizedKey) { mutableListOf() }.add(isOverdue to topic)
            }
        }

        val items = grouped.entries.map { (projKey, entries) ->
            ProjectDueCount(
                projectKey = projKey,
                displayName = projKey ?: defaultProjectLabel,
                dueCount = entries.size,
                overdueCount = entries.count { it.first }
            )
        }.sortedWith(
            compareByDescending<ProjectDueCount> { it.dueCount }
                .thenBy { it.displayName.lowercase() }
        )

        return WidgetDueSummary(
            dateIso = todayLocal.toString(),
            totalDueCount = totalDue,
            totalOverdueCount = totalOverdue,
            projectCounts = items
        )
    }

    fun hasDateRolledOver(previousDateIso: String?, todayLocal: LocalDate = LocalDate.now()): Boolean {
        if (previousDateIso.isNullOrBlank()) return false
        return previousDateIso != todayLocal.toString()
    }
}
