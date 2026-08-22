package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.model.ChecklistEntity
import com.example.data.local.model.ChecklistItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChecklistDao {

    @Query("SELECT * FROM checklists ORDER BY createdAt DESC")
    fun getAllChecklists(): Flow<List<ChecklistEntity>>

    @Query("SELECT * FROM checklists WHERE id = :id")
    fun getChecklistById(id: Long): Flow<ChecklistEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklist(checklist: ChecklistEntity): Long

    @Update
    suspend fun updateChecklist(checklist: ChecklistEntity)

    @Query("DELETE FROM checklists WHERE id = :id")
    suspend fun deleteChecklistById(id: Long)

    // Items
    @Query("SELECT * FROM checklist_items WHERE checklistId = :checklistId ORDER BY position ASC, id ASC")
    fun getItemsForChecklist(checklistId: Long): Flow<List<ChecklistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ChecklistItemEntity): Long

    @Update
    suspend fun updateItem(item: ChecklistItemEntity)

    @Query("DELETE FROM checklist_items WHERE id = :id")
    suspend fun deleteItemById(id: Long)

    @Query("UPDATE checklist_items SET isChecked = :isChecked WHERE id = :id")
    suspend fun setItemChecked(id: Long, isChecked: Boolean)

    @Query("UPDATE checklist_items SET isChecked = 0 WHERE checklistId = :checklistId")
    suspend fun resetAllItemsInChecklist(checklistId: Long)

    @Query("UPDATE checklist_items SET isChecked = 1 WHERE checklistId = :checklistId")
    suspend fun checkAllItemsInChecklist(checklistId: Long)

    @Query("DELETE FROM checklist_items WHERE checklistId = :checklistId AND isChecked = 1")
    suspend fun deleteCompletedItems(checklistId: Long)

    @Query("SELECT COUNT(*) FROM checklist_items WHERE checklistId = :checklistId")
    fun getItemCount(checklistId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM checklist_items WHERE checklistId = :checklistId AND isChecked = 1")
    fun getCheckedCount(checklistId: Long): Flow<Int>
}
