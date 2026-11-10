package com.spacedrep.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewLogDao {

    @Query("SELECT * FROM review_logs WHERE task_id = :taskId ORDER BY review_date DESC")
    fun getLogsForTopicFlow(taskId: String): Flow<List<ReviewLogEntity>>

    @Query("SELECT * FROM review_logs WHERE project = :project ORDER BY review_date DESC")
    fun getLogsForProjectFlow(project: String): Flow<List<ReviewLogEntity>>

    @Query("SELECT * FROM review_logs ORDER BY review_date DESC")
    fun getAllLogsFlow(): Flow<List<ReviewLogEntity>>

    @Query("SELECT COUNT(*) FROM review_logs")
    fun getTotalReviewsCountFlow(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ReviewLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<ReviewLogEntity>)

    @Query("SELECT * FROM review_logs")
    suspend fun getAllLogs(): List<ReviewLogEntity>

    @Query("DELETE FROM review_logs")
    suspend fun deleteAllLogs()
}
