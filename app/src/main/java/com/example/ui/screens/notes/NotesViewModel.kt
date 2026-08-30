package com.example.ui.screens.notes

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.model.JobEntity
import com.example.data.local.model.NoteEntity
import com.example.data.local.model.TaskEntity
import com.example.data.local.repository.JobRepository
import com.example.data.local.repository.NoteRepository
import com.example.data.local.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Filter modes for the Notes list screen.
 */
enum class NoteFilter(val displayName: String) {
    ALL("All"),
    STANDALONE("Standalone"),
    LINKED_JOB("Linked to Job"),
    LINKED_TASK("Linked to Task")
}

/**
 * Sort options for the Notes list screen.
 */
enum class NoteSortOption(val displayName: String, val shortLabel: String) {
    UPDATED("Last updated date", "Updated"),
    CREATED("Creation date", "Created"),
    PINNED("Pinned first", "Pinned")
}

/**
 * Data holder combining a [NoteEntity] with its resolved linked [JobEntity] or [TaskEntity].
 */
data class NoteWithLink(
    val note: NoteEntity,
    val linkedJob: JobEntity? = null,
    val linkedTask: TaskEntity? = null
)

/**
 * ViewModel for Notes screen, managing reactive queries, filter/sort/search state,
 * and link resolution with Jobs and Tasks.
 */
class NotesViewModel(application: Application) : AndroidViewModel(application) {

    private val noteRepository: NoteRepository
    private val jobRepository: JobRepository
    private val taskRepository: TaskRepository

    init {
        val db = AppDatabase.getInstance(application)
        noteRepository = NoteRepository(db.noteDao())
        jobRepository = JobRepository(db.jobDao())
        taskRepository = TaskRepository(db.taskDao())
    }

    val allNotes: StateFlow<List<NoteEntity>> =
        noteRepository.allNotes.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allJobs: StateFlow<List<JobEntity>> =
        jobRepository.allJobs.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val activeTasks: StateFlow<List<TaskEntity>> =
        taskRepository.activeTasks.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val completedTasks: StateFlow<List<TaskEntity>> =
        taskRepository.completedTasks.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val filterOption = MutableStateFlow(NoteFilter.ALL)
    val sortOption = MutableStateFlow(NoteSortOption.UPDATED)
    val searchQuery = MutableStateFlow("")

    private val rawNotesWithLinks: Flow<List<NoteWithLink>> =
        combine(
            allNotes,
            allJobs,
            activeTasks,
            completedTasks
        ) { notes, jobs, activeTasksList, completedTasksList ->
            val jobsMap = jobs.associateBy { it.id }
            val allTasksMap = (activeTasksList + completedTasksList).associateBy { it.id }

            notes.map { note ->
                NoteWithLink(
                    note = note,
                    linkedJob = note.linkedJobId?.let { jobsMap[it] },
                    linkedTask = note.linkedTaskId?.let { allTasksMap[it] }
                )
            }
        }

    val notesWithLinks: StateFlow<List<NoteWithLink>> =
        combine(
            rawNotesWithLinks,
            filterOption,
            sortOption,
            searchQuery
        ) { resolvedList, filter, sort, query ->
            // Apply filter
            val filtered = resolvedList.filter { item ->
                val matchesFilter = when (filter) {
                    NoteFilter.ALL -> true
                    NoteFilter.STANDALONE -> item.note.linkedJobId == null && item.note.linkedTaskId == null
                    NoteFilter.LINKED_JOB -> item.note.linkedJobId != null
                    NoteFilter.LINKED_TASK -> item.note.linkedTaskId != null
                }

                val matchesSearch = if (query.isBlank()) {
                    true
                } else {
                    item.note.title.contains(query, ignoreCase = true) ||
                    item.note.content.contains(query, ignoreCase = true) ||
                    (item.linkedJob?.title?.contains(query, ignoreCase = true) == true) ||
                    (item.linkedTask?.title?.contains(query, ignoreCase = true) == true)
                }

                matchesFilter && matchesSearch
            }

            // Apply sort
            when (sort) {
                NoteSortOption.UPDATED -> filtered.sortedWith(
                    compareByDescending<NoteWithLink> { it.note.isPinned }
                        .thenByDescending { it.note.updatedAt }
                )
                NoteSortOption.CREATED -> filtered.sortedWith(
                    compareByDescending<NoteWithLink> { it.note.isPinned }
                        .thenByDescending { it.note.createdAt }
                )
                NoteSortOption.PINNED -> filtered.sortedWith(
                    compareByDescending<NoteWithLink> { it.note.isPinned }
                        .thenByDescending { it.note.updatedAt }
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun setFilter(filter: NoteFilter) {
        filterOption.value = filter
    }

    fun setSortOption(sort: NoteSortOption) {
        sortOption.value = sort
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun getNotesForJob(jobId: Long): Flow<List<NoteEntity>> =
        noteRepository.getNotesForJob(jobId)

    fun getNotesForTask(taskId: Long): Flow<List<NoteEntity>> =
        noteRepository.getNotesForTask(taskId)

    fun createNote(
        title: String,
        content: String,
        colorTag: Int? = null,
        isPinned: Boolean = false,
        linkedJobId: Long? = null,
        linkedTaskId: Long? = null
    ) {
        if (title.isBlank() && content.isBlank()) return
        // Strict mutual exclusivity
        val effectiveTaskId = if (linkedJobId != null) null else linkedTaskId

        viewModelScope.launch {
            noteRepository.createNote(
                title = title,
                content = content,
                colorTag = colorTag,
                isPinned = isPinned,
                linkedJobId = linkedJobId,
                linkedTaskId = effectiveTaskId
            )
        }
    }

    fun updateNote(note: NoteEntity) {
        val effectiveTaskId = if (note.linkedJobId != null) null else note.linkedTaskId
        viewModelScope.launch {
            noteRepository.updateNote(note.copy(linkedTaskId = effectiveTaskId))
        }
    }

    fun togglePin(noteId: Long, isPinned: Boolean) {
        viewModelScope.launch {
            noteRepository.togglePin(noteId, isPinned)
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            noteRepository.deleteNote(noteId)
        }
    }
}
