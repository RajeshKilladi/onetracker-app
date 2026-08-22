package com.example.ui.screens.tasks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.model.TaskEntity
import com.example.data.local.repository.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TasksViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TaskRepository

    init {
        val db = AppDatabase.getInstance(application)
        repository = TaskRepository(db.taskDao())
    }

    val activeTasks: StateFlow<List<TaskEntity>> =
        repository.activeTasks.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val completedTasks: StateFlow<List<TaskEntity>> =
        repository.completedTasks.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun createTask(
        title: String,
        notes: String = "",
        dueDateMillis: Long? = null,
        dueTimeString: String? = null
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.createTask(
                title = title,
                notes = notes,
                dueDateMillis = dueDateMillis,
                dueTimeString = dueTimeString
            )
        }
    }

    fun updateTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.updateTask(task)
        }
    }

    fun completeTask(taskId: Long) {
        viewModelScope.launch {
            repository.markTaskCompleted(taskId)
        }
    }

    fun reviveTask(taskId: Long) {
        viewModelScope.launch {
            repository.reviveTask(taskId)
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
        }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            repository.clearCompletedTasks()
        }
    }
}
