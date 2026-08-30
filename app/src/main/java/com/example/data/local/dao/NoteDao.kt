package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.model.NoteEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for reactive queries and operations on [NoteEntity].
 */
@Dao
interface NoteDao {

    /**
     * Returns all notes, prioritized with pinned notes first, then ordered by last updated date descending.
     */
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAt DESC")
    fun getAllNotes(): Flow<List<NoteEntity>>

    /**
     * Returns all notes linked to a specific Job ID.
     */
    @Query("SELECT * FROM notes WHERE linkedJobId = :jobId ORDER BY isPinned DESC, updatedAt DESC")
    fun getNotesForJob(jobId: Long): Flow<List<NoteEntity>>

    /**
     * Returns all notes linked to a specific Task ID.
     */
    @Query("SELECT * FROM notes WHERE linkedTaskId = :taskId ORDER BY isPinned DESC, updatedAt DESC")
    fun getNotesForTask(taskId: Long): Flow<List<NoteEntity>>

    /**
     * Returns standalone notes (not linked to any Job or Task).
     */
    @Query("SELECT * FROM notes WHERE linkedJobId IS NULL AND linkedTaskId IS NULL ORDER BY isPinned DESC, updatedAt DESC")
    fun getStandaloneNotes(): Flow<List<NoteEntity>>

    /**
     * Searches notes by matching either title or content against the query.
     */
    @Query("SELECT * FROM notes WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' ORDER BY isPinned DESC, updatedAt DESC")
    fun searchNotes(query: String): Flow<List<NoteEntity>>

    /**
     * Observes a single note by its ID.
     */
    @Query("SELECT * FROM notes WHERE id = :id")
    fun getNoteById(id: Long): Flow<NoteEntity?>

    /**
     * Fetches a single note once by its ID.
     */
    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNoteByIdOnce(id: Long): NoteEntity?

    /**
     * Inserts a new note into the database.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    /**
     * Updates an existing note in the database.
     */
    @Update
    suspend fun updateNote(note: NoteEntity)

    /**
     * Deletes a note by its ID.
     */
    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)

    /**
     * Toggles the pin status of a note and updates its updatedAt timestamp.
     */
    @Query("UPDATE notes SET isPinned = :isPinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun togglePin(id: Long, isPinned: Boolean, updatedAt: Long = System.currentTimeMillis())
}
