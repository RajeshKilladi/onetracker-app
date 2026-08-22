package com.example.data.local.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class JobStatus(val displayName: String) {
    IN_PROGRESS("In Progress"),
    BLOCKED("Blocked"),
    ON_HOLD("On Hold"),
    COMPLETED("Completed");

    companion object {
        fun fromString(value: String): JobStatus {
            return entries.find { it.name.equals(value, ignoreCase = true) } ?: IN_PROGRESS
        }
    }
}

enum class JobPriority(val displayName: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    companion object {
        fun fromString(value: String): JobPriority {
            return entries.find { it.name.equals(value, ignoreCase = true) } ?: MEDIUM
        }
    }
}

@Entity(tableName = "jobs")
data class JobEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val companyOrTeam: String = "",
    val description: String = "",
    val status: String = JobStatus.IN_PROGRESS.name,
    val priority: String = JobPriority.MEDIUM.name,
    val startDateMillis: Long = System.currentTimeMillis(),
    val targetEndDateMillis: Long? = null,
    val completedDateMillis: Long? = null,
    val colorTag: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "job_logs",
    foreignKeys = [
        ForeignKey(
            entity = JobEntity::class,
            parentColumns = ["id"],
            childColumns = ["jobId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["jobId"])]
)
data class JobLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val jobId: Long,
    val dateMillis: Long = System.currentTimeMillis(),
    val dateString: String = "",
    val summary: String,
    val blockers: String = "",
    val nextSteps: String = "",
    val statusUpdate: String = "ON_TRACK",
    val createdAtMillis: Long = System.currentTimeMillis()
)
