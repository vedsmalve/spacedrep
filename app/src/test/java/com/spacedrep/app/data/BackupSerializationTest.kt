package com.spacedrep.app.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class BackupSerializationTest {

    @Test
    fun testBackupJsonStructureAndParsing() {
        val taskId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        // Create backup JSON
        val root = JSONObject().apply {
            put("version", 1)
            put("exportedAt", now)
            put("app", "SpacedRep")

            val tasksArray = JSONArray().apply {
                put(
                    JSONObject().apply {
                        put("id", taskId)
                        put("name", "Dijkstra's Algorithm")
                        put("project", "Computer Science")
                        put("notes", "Priority queue implementation")
                        put("stability", 3.26)
                        put("difficulty", 4.88)
                        put("elapsedDays", 0)
                        put("scheduledDays", 3)
                        put("state", 2)
                        put("reviewCount", 1)
                        put("lastReview", now)
                        put("nextPracticeDate", now + 86400000L * 3)
                        put("createdAt", now)
                        put("updatedAt", now)
                    }
                )
            }
            put("tasks", tasksArray)

            val logsArray = JSONArray().apply {
                put(
                    JSONObject().apply {
                        put("id", UUID.randomUUID().toString())
                        put("taskId", taskId)
                        put("rating", 3)
                        put("stability", 3.26)
                        put("difficulty", 4.88)
                        put("scheduledDays", 3)
                        put("reviewDate", now)
                    }
                )
            }
            put("reviewLogs", logsArray)
        }

        val jsonString = root.toString(2)
        assertTrue(jsonString.contains("Dijkstra's Algorithm"))
        assertTrue(jsonString.contains("Computer Science"))

        // Parse and assert
        val parsed = JSONObject(jsonString)
        assertEquals(1, parsed.getInt("version"))
        assertEquals("SpacedRep", parsed.getString("app"))

        val parsedTasks = parsed.getJSONArray("tasks")
        assertEquals(1, parsedTasks.length())
        val taskObj = parsedTasks.getJSONObject(0)
        assertEquals(taskId, taskObj.getString("id"))
        assertEquals("Dijkstra's Algorithm", taskObj.getString("name"))
        assertEquals("Computer Science", taskObj.getString("project"))
        assertEquals(3.26, taskObj.getDouble("stability"), 0.001)

        val parsedLogs = parsed.getJSONArray("reviewLogs")
        assertEquals(1, parsedLogs.length())
        val logObj = parsedLogs.getJSONObject(0)
        assertEquals(3, logObj.getInt("rating"))
    }
}
