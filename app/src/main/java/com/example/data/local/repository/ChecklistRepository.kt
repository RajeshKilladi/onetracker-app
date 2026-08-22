package com.example.data.local.repository

import com.example.data.local.dao.ChecklistDao
import com.example.data.local.model.ChecklistEntity
import com.example.data.local.model.ChecklistItemEntity
import com.example.data.local.model.ChecklistWithStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

class ChecklistRepository(private val checklistDao: ChecklistDao) {

    fun getAllChecklists(): Flow<List<ChecklistEntity>> =
        checklistDao.getAllChecklists()

    fun getAllChecklistsWithStats(): Flow<List<ChecklistWithStats>> {
        return checklistDao.getAllChecklists().map { checklists ->
            checklists
        }.flatMapLatest { checklists ->
            if (checklists.isEmpty()) {
                kotlinx.coroutines.flow.flowOf(emptyList())
            } else {
                val flowList = checklists.map { checklist ->
                    checklistDao.getItemsForChecklist(checklist.id).map { items ->
                        ChecklistWithStats(
                            checklist = checklist,
                            totalItems = items.size,
                            checkedItems = items.count { it.isChecked }
                        )
                    }
                }
                combine(flowList) { statsArray ->
                    statsArray.toList()
                }
            }
        }
    }

    fun getChecklistById(id: Long): Flow<ChecklistEntity?> =
        checklistDao.getChecklistById(id)

    fun getItemsForChecklist(checklistId: Long): Flow<List<ChecklistItemEntity>> =
        checklistDao.getItemsForChecklist(checklistId)

    suspend fun createChecklist(title: String, description: String, colorTag: Int = 0): Long {
        return checklistDao.insertChecklist(
            ChecklistEntity(
                title = title.trim(),
                description = description.trim(),
                colorTag = colorTag
            )
        )
    }

    suspend fun updateChecklist(checklist: ChecklistEntity) {
        checklistDao.updateChecklist(checklist)
    }

    suspend fun deleteChecklist(id: Long) {
        checklistDao.deleteChecklistById(id)
    }

    suspend fun addItem(checklistId: Long, text: String, position: Int = 0): Long {
        return checklistDao.insertItem(
            ChecklistItemEntity(
                checklistId = checklistId,
                text = text.trim(),
                isChecked = false,
                position = position
            )
        )
    }

    suspend fun updateItem(item: ChecklistItemEntity) {
        checklistDao.updateItem(item)
    }

    suspend fun setItemChecked(id: Long, isChecked: Boolean) {
        checklistDao.setItemChecked(id, isChecked)
    }

    suspend fun deleteItem(id: Long) {
        checklistDao.deleteItemById(id)
    }

    suspend fun resetAllItems(checklistId: Long) {
        checklistDao.resetAllItemsInChecklist(checklistId)
    }

    suspend fun checkAllItems(checklistId: Long) {
        checklistDao.checkAllItemsInChecklist(checklistId)
    }

    suspend fun deleteCompletedItems(checklistId: Long) {
        checklistDao.deleteCompletedItems(checklistId)
    }
}
