package com.example.data.local.repository

import com.example.data.local.dao.NoteDao
import com.example.data.local.model.NoteEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repository layer managing Notes data access from [NoteDao].
 */
class NoteRepository(private val noteDao: NoteDao) {

    val allNotes: Flow<List<NoteEntity>> = noteDao.getAllNotes()
    val standaloneNotes: Flow<List<NoteEntity>> = noteDao.getStandaloneNotes()

    fun getNotesForJob(jobId: Long): Flow<List<NoteEntity>> = noteDao.getNotesForJob(jobId)

    fun getNotesForTask(taskId: Long): Flow<List<NoteEntity>> = noteDao.getNotesForTask(taskId)

    fun searchNotes(query: String): Flow<List<NoteEntity>> = noteDao.searchNotes(query)

    fun getNoteById(id: Long): Flow<NoteEntity?> = noteDao.getNoteById(id)

    suspend fun getNoteByIdOnce(id: Long): NoteEntity? = noteDao.getNoteByIdOnce(id)

    /**
     * Inserts a new note. Enforces that a note is either linked to a Job OR a Task, never both.
     */
    suspend fun createNote(
        title: String,
        content: String,
        colorTag: Int? = null,
        isPinned: Boolean = false,
        linkedJobId: Long? = null,
        linkedTaskId: Long? = null
    ): Long {
        // Enforce mutual exclusivity
        val effectiveTaskId = if (linkedJobId != null) null else linkedTaskId

        val now = System.currentTimeMillis()
        val note = NoteEntity(
            title = title.trim(),
            content = content.trim(),
            colorTag = colorTag,
            isPinned = isPinned,
            linkedJobId = linkedJobId,
            linkedTaskId = effectiveTaskId,
            createdAt = now,
            updatedAt = now
        )
        return noteDao.insertNote(note)
    }

    /**
     * Updates an existing note, updating the updatedAt timestamp and enforcing link mutual exclusivity.
     */
    suspend fun updateNote(note: NoteEntity) {
        val effectiveTaskId = if (note.linkedJobId != null) null else note.linkedTaskId
        val updated = note.copy(
            title = note.title.trim(),
            content = note.content.trim(),
            linkedTaskId = effectiveTaskId,
            updatedAt = System.currentTimeMillis()
        )
        noteDao.updateNote(updated)
    }

    /**
     * Toggles pin status for a note.
     */
    suspend fun togglePin(id: Long, isPinned: Boolean) {
        noteDao.togglePin(id = id, isPinned = isPinned, updatedAt = System.currentTimeMillis())
    }

    /**
     * Deletes a note by its ID.
     */
    suspend fun deleteNote(id: Long) {
        noteDao.deleteNoteById(id)
    }
}
