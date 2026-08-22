package com.example.data.local.repository

import com.example.data.local.dao.TaskDao
import com.example.data.local.model.TaskEntity
import kotlinx.coroutines.flow.Flow

class TaskRepository(private val taskDao: TaskDao) {

    val activeTasks: Flow<List<TaskEntity>> = taskDao.getActiveTasks()
    val completedTasks: Flow<List<TaskEntity>> = taskDao.getCompletedTasks()

    suspend fun getTaskById(id: Long): TaskEntity? = taskDao.getTaskById(id)

    suspend fun createTask(
        title: String,
        notes: String = "",
        dueDateMillis: Long? = null,
        dueTimeString: String? = null
    ): Long {
        return taskDao.insertTask(
            TaskEntity(
                title = title.trim(),
                notes = notes.trim(),
                dueDateMillis = dueDateMillis,
                dueTimeString = dueTimeString,
                isCompleted = false
            )
        )
    }

    suspend fun updateTask(task: TaskEntity) {
        taskDao.updateTask(task)
    }

    suspend fun markTaskCompleted(id: Long) {
        taskDao.markTaskCompleted(id)
    }

    suspend fun reviveTask(id: Long) {
        taskDao.reviveTask(id)
    }

    suspend fun deleteTask(id: Long) {
        taskDao.deleteTaskById(id)
    }

    suspend fun clearCompletedTasks() {
        taskDao.clearAllCompletedTasks()
    }
}
