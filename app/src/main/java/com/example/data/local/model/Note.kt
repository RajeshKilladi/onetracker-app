package com.example.data.local.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room database entity representing a user note.
 *
 * Notes can be standalone (independent) or linked to either a single Job
 * OR a single Task (mutually exclusive). Foreign keys use SET_NULL on delete
 * so that deleting a Job or Task preserves the user's note as a standalone note.
 */
@Entity(
    tableName = "notes",
    foreignKeys = [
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
        Index(value = ["linkedJobId"]),
        Index(value = ["linkedTaskId"])
    ]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val content: String,
    val colorTag: Int? = null,
    val isPinned: Boolean = false,
    val linkedJobId: Long? = null,
    val linkedTaskId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
