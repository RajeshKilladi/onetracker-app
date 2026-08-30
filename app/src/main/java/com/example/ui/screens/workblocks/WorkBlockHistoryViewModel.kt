package com.example.ui.screens.workblocks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.model.WorkBlockSessionWithRelations
import com.example.data.local.repository.WorkBlockRepository
import com.example.data.local.repository.WorkBlockStats
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * UI State for Work Block History screen.
 */
data class WorkBlockHistoryUiState(
    val activeSession: WorkBlockSessionWithRelations? = null,
    val history: List<WorkBlockSessionWithRelations> = emptyList(),
    val stats: WorkBlockStats = WorkBlockStats(),
    val isLoading: Boolean = false
)

/**
 * ViewModel for Work Block History screen.
 */
class WorkBlockHistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WorkBlockRepository

    init {
        val db = AppDatabase.getInstance(application)
        repository = WorkBlockRepository(db.workBlockTemplateDao(), db.workBlockSessionDao())
    }

    val activeSession: StateFlow<WorkBlockSessionWithRelations?> =
        repository.activeSessionWithRelations.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val stats: StateFlow<WorkBlockStats> =
        repository.stats.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = WorkBlockStats()
        )

    val uiState: StateFlow<WorkBlockHistoryUiState> =
        combine(
            repository.activeSessionWithRelations,
            repository.sessionHistory,
            repository.stats
        ) { active, historyList, currentStats ->
            WorkBlockHistoryUiState(
                activeSession = active,
                history = historyList,
                stats = currentStats,
                isLoading = false
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = WorkBlockHistoryUiState(isLoading = true)
        )

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
        }
    }
}
