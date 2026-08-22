package com.example.ui.screens.checklists

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.model.ChecklistEntity
import com.example.data.local.model.ChecklistItemEntity
import com.example.data.local.model.ChecklistWithStats
import com.example.data.local.repository.ChecklistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChecklistsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ChecklistRepository

    init {
        val db = AppDatabase.getInstance(application)
        repository = ChecklistRepository(db.checklistDao())
    }

    val checklistsWithStats: StateFlow<List<ChecklistWithStats>> =
        repository.getAllChecklistsWithStats().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _selectedChecklistId = MutableStateFlow<Long?>(null)
    val selectedChecklistId: StateFlow<Long?> = _selectedChecklistId.asStateFlow()

    private val _currentChecklist = MutableStateFlow<ChecklistEntity?>(null)
    val currentChecklist: StateFlow<ChecklistEntity?> = _currentChecklist.asStateFlow()

    private val _currentItems = MutableStateFlow<List<ChecklistItemEntity>>(emptyList())
    val currentItems: StateFlow<List<ChecklistItemEntity>> = _currentItems.asStateFlow()

    fun selectChecklist(checklistId: Long?) {
        _selectedChecklistId.value = checklistId
        if (checklistId != null) {
            viewModelScope.launch {
                repository.getChecklistById(checklistId).collect {
                    _currentChecklist.value = it
                }
            }
            viewModelScope.launch {
                repository.getItemsForChecklist(checklistId).collect {
                    _currentItems.value = it
                }
            }
        } else {
            _currentChecklist.value = null
            _currentItems.value = emptyList()
        }
    }

    fun createChecklist(title: String, description: String, colorTag: Int) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.createChecklist(title, description, colorTag)
        }
    }

    fun updateChecklist(checklist: ChecklistEntity) {
        viewModelScope.launch {
            repository.updateChecklist(checklist)
        }
    }

    fun deleteChecklist(checklistId: Long) {
        viewModelScope.launch {
            repository.deleteChecklist(checklistId)
            if (_selectedChecklistId.value == checklistId) {
                selectChecklist(null)
            }
        }
    }

    fun addItem(checklistId: Long, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val position = _currentItems.value.size
            repository.addItem(checklistId, text, position)
        }
    }

    fun updateItem(item: ChecklistItemEntity) {
        viewModelScope.launch {
            repository.updateItem(item)
        }
    }

    fun toggleItemChecked(itemId: Long, currentChecked: Boolean) {
        viewModelScope.launch {
            repository.setItemChecked(itemId, !currentChecked)
        }
    }

    fun deleteItem(itemId: Long) {
        viewModelScope.launch {
            repository.deleteItem(itemId)
        }
    }

    fun resetAllItems(checklistId: Long) {
        viewModelScope.launch {
            repository.resetAllItems(checklistId)
        }
    }

    fun checkAllItems(checklistId: Long) {
        viewModelScope.launch {
            repository.checkAllItems(checklistId)
        }
    }

    fun deleteCompletedItems(checklistId: Long) {
        viewModelScope.launch {
            repository.deleteCompletedItems(checklistId)
        }
    }
}
