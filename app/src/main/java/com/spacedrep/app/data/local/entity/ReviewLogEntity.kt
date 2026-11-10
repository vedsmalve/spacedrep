package com.spacedrep.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "review_logs",
    foreignKeys = [
        ForeignKey(
            entity = TopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["task_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("task_id"),
        Index("review_date"),
        Index("project")
    ]
)
data class ReviewLogEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "task_id")
    val taskId: String,
    @ColumnInfo(name = "project")
    val project: String? = null,
    val rating: Int, // 1: Again, 2: Hard, 3: Good, 4: Easy
    val stability: Double = 0.0,
    val difficulty: Double = 0.0,
    @ColumnInfo(name = "scheduled_days")
    val scheduledDays: Int = 0,
    @ColumnInfo(name = "elapsed_days")
    val elapsedDays: Int = 0,
    @ColumnInfo(name = "previous_state")
    val previousState: Int = 0, // 0: Unseen, 1: Learning, 2: Review, 3: Relearning
    @ColumnInfo(name = "new_state")
    val newState: Int = 0,
    @ColumnInfo(name = "session_id")
    val sessionId: String? = null,
    @ColumnInfo(name = "review_date")
    val reviewDate: Long = System.currentTimeMillis()
)
