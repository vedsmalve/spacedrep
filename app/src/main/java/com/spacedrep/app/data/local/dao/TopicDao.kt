package com.spacedrep.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.spacedrep.app.data.local.entity.TopicEntity
import kotlinx.coroutines.flow.Flow

data class CalendarDayCount(
    val dueDate: String,
    val count: Int
)

@Dao
interface TopicDao {

    @Query("SELECT * FROM tasks ORDER BY next_practice_date ASC")
    fun getAllTopicsFlow(): Flow<List<TopicEntity>>

    @Query("SELECT * FROM tasks ORDER BY next_practice_date ASC")
    suspend fun getAllTopicsList(): List<TopicEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTopicById(id: String): TopicEntity?

    @Query("SELECT * FROM tasks WHERE next_practice_date <= :endOfDayTimestamp ORDER BY next_practice_date ASC")
    fun getDueTopicsFlow(endOfDayTimestamp: Long): Flow<List<TopicEntity>>

    @Query("SELECT COUNT(*) FROM tasks WHERE next_practice_date <= :endOfDayTimestamp")
    suspend fun getDueCount(endOfDayTimestamp: Long): Int

    @Query("SELECT DISTINCT project FROM tasks WHERE project IS NOT NULL AND project != '' ORDER BY project ASC")
    fun getDistinctProjectsFlow(): Flow<List<String>>

    @Query("SELECT strftime('%Y-%m-%d', next_practice_date / 1000, 'unixepoch', 'localtime') as dueDate, COUNT(*) as count FROM tasks GROUP BY dueDate ORDER BY dueDate ASC")
    fun getCalendarDueCountsFlow(): Flow<List<CalendarDayCount>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTopic(topic: TopicEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTopics(topics: List<TopicEntity>)

    @Update
    suspend fun updateTopic(topic: TopicEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTopic(id: String)

    @Query("DELETE FROM tasks WHERE id IN (:ids)")
    suspend fun deleteTopics(ids: List<String>)

    @Query("UPDATE tasks SET project = :newProject, updated_at = :now WHERE id IN (:ids)")
    suspend fun batchMoveToProject(ids: List<String>, newProject: String?, now: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET project = :newProject, updated_at = :now WHERE project = :oldProject")
    suspend fun renameProject(oldProject: String, newProject: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET project = NULL, updated_at = :now WHERE project = :projectName")
    suspend fun dissociateProject(projectName: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM tasks WHERE project = :projectName")
    suspend fun deleteTopicsByProject(projectName: String)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTopics()
}
