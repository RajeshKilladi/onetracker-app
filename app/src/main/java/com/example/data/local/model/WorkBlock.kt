package com.example.data.local.model

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Status of a Work Block Session.
 */
enum class WorkBlockSessionStatus {
    IN_PROGRESS,
    PAUSED,
    COMPLETED,
    ABANDONED
}

/**
 * Type of interval within a Work Block cycle.
 */
enum class WorkBlockIntervalType {
    FOCUS,
    REST
}

/**
 * Room entity representing a Work Block Template.
 * A template defines how 150 total minutes are partitioned across exactly 5 cycles.
 * Sum of focus minutes across all 5 cycles must equal 120.
 * Sum of rest minutes across all 5 cycles must equal 30 (cycle 5 has 0 rest).
 */
@Entity(tableName = "work_block_templates")
data class WorkBlockTemplate(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Room entity representing one Cycle within a Work Block Template.
 * Every template contains exactly 5 cycles (cycleIndex from 1 to 5).
 */
@Entity(
    tableName = "template_cycles",
    foreignKeys = [
        ForeignKey(
            entity = WorkBlockTemplate::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["templateId"])
    ]
)
data class TemplateCycle(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val templateId: Long,
    val cycleIndex: Int, // 1 to 5
    val focusMinutes: Int,
    val restMinutes: Int
)

/**
 * Room entity representing an executed or in-progress Work Block Session.
 * Always 150 minutes total duration across 5 cycles.
 */
@Entity(
    tableName = "work_block_sessions",
    foreignKeys = [
        ForeignKey(
            entity = WorkBlockTemplate::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = JobEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedJobId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedTaskId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["templateId"]),
        Index(value = ["linkedJobId"]),
        Index(value = ["linkedTaskId"]),
        Index(value = ["status"])
    ]
)
data class WorkBlockSession(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val templateId: Long,
    val linkedJobId: Long? = null,
    val linkedTaskId: Long? = null,
    val status: String = WorkBlockSessionStatus.IN_PROGRESS.name,
    val currentCycleIndex: Int = 1, // 1 to 5
    val currentIntervalType: String = WorkBlockIntervalType.FOCUS.name,
    val remainingSecondsInInterval: Int,
    val awaitingAcknowledgment: Boolean = false,
    val startedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

/**
 * Data class representing a Work Block Template along with its 5 ordered cycles.
 */
data class TemplateWithCycles(
    @Embedded val template: WorkBlockTemplate,
    @Relation(
        parentColumn = "id",
        entityColumn = "templateId"
    )
    val cycles: List<TemplateCycle>
)

/**
 * Data class representing a Work Block Session with its linked template, job, and task.
 */
data class WorkBlockSessionWithRelations(
    @Embedded val session: WorkBlockSession,
    @Relation(
        parentColumn = "templateId",
        entityColumn = "id"
    )
    val template: WorkBlockTemplate?,
    @Relation(
        parentColumn = "linkedJobId",
        entityColumn = "id"
    )
    val linkedJob: JobEntity?,
    @Relation(
        parentColumn = "linkedTaskId",
        entityColumn = "id"
    )
    val linkedTask: TaskEntity?
)
