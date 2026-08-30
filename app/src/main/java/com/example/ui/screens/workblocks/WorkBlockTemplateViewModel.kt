package com.example.ui.screens.workblocks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.model.TemplateWithCycles
import com.example.data.local.repository.CycleInput
import com.example.data.local.repository.TemplateValidationResult
import com.example.data.local.repository.WorkBlockRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for managing Work Block Templates and validating custom 5-cycle (120 focus / 30 rest) configurations.
 */
class WorkBlockTemplateViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WorkBlockRepository

    init {
        val db = AppDatabase.getInstance(application)
        repository = WorkBlockRepository(db.workBlockTemplateDao(), db.workBlockSessionDao())
    }

    val allTemplates: StateFlow<List<TemplateWithCycles>> =
        repository.allTemplates.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _validationResult = MutableStateFlow<TemplateValidationResult>(TemplateValidationResult.Valid)
    val validationResult: StateFlow<TemplateValidationResult> = _validationResult.asStateFlow()

    fun validateCustomTemplate(name: String, cycles: List<CycleInput>): TemplateValidationResult {
        val result = repository.validateTemplate(name, cycles)
        _validationResult.value = result
        return result
    }

    fun saveCustomTemplate(
        name: String,
        cycles: List<CycleInput>,
        onSuccess: (templateId: Long) -> Unit,
        onError: (message: String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.createCustomTemplate(name, cycles)
            result.onSuccess { id ->
                onSuccess(id)
            }.onFailure { ex ->
                onError(ex.message ?: "Failed to save template")
            }
        }
    }

    fun deleteTemplate(templateId: Long) {
        viewModelScope.launch {
            repository.deleteTemplate(templateId)
        }
    }
}
